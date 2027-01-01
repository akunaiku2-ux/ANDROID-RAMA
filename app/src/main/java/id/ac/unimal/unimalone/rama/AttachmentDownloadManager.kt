/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.rama

/**
 * Ngurus unduhan lampiran RAMA pakai tracking progres byte real-time, dukungan batal/retry, dan validasi konten biar gak kesimpen halaman HTML login.
 */

import android.content.Context
import id.ac.unimal.unimalone.core.AppConstants
import id.ac.unimal.unimalone.core.AppError
import id.ac.unimal.unimalone.core.AppResult
import id.ac.unimal.unimalone.core.Clock
import id.ac.unimal.unimalone.core.SystemClock
import id.ac.unimal.unimalone.database.DiagnosticLogger
import id.ac.unimal.unimalone.database.DownloadedFileEntity
import id.ac.unimal.unimalone.database.UnimalDatabase
import id.ac.unimal.unimalone.domain.AccessRights
import id.ac.unimal.unimalone.domain.RamaAttachment
import id.ac.unimal.unimalone.network.HttpClientFactory
import id.ac.unimal.unimalone.network.SecurityPolicyException
import id.ac.unimal.unimalone.security.UrlSecurityValidator
import id.ac.unimal.unimalone.security.UrlValidationResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import javax.net.ssl.SSLException

data class DownloadProgress(
    val url: String,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val percent: Int?
)

class AttachmentDownloadManager(
    private val context: Context,
    private val database: UnimalDatabase,
    private val httpFactory: HttpClientFactory,
    private val diagnosticLogger: DiagnosticLogger,
    private val clock: Clock = SystemClock()
) {
    private val activeCalls = ConcurrentHashMap<String, Call>()
    private val cancelledUrls = ConcurrentHashMap.newKeySet<String>()

    private val _activeDownloads = MutableStateFlow<Map<String, DownloadProgress>>(emptyMap())
    val activeDownloads: StateFlow<Map<String, DownloadProgress>> = _activeDownloads.asStateFlow()

    private val _lastErrors = MutableStateFlow<Map<String, AppError>>(emptyMap())
    val lastErrors: StateFlow<Map<String, AppError>> = _lastErrors.asStateFlow()

    private val downloadsDir: File
        get() = File(context.filesDir, "downloads").apply { mkdirs() }

    fun cancelDownload(url: String) {
        cancelledUrls.add(url)
        activeCalls[url]?.cancel()
        _activeDownloads.update { it - url }
    }

    fun clearError(url: String) {
        _lastErrors.update { it - url }
    }

    suspend fun downloadSingleAttachment(
        oaiIdentifier: String,
        attachment: RamaAttachment,
        allowRestrictedWithSession: Boolean = false,
        maxBytes: Long = AppConstants.MAX_ATTACHMENT_BYTES,
        onReauthenticate: (suspend () -> Boolean)? = null
    ): AppResult<File> = withContext(Dispatchers.IO) {
        cancelledUrls.remove(attachment.url)
        clearError(attachment.url)

        if (attachment.accessRights != AccessRights.PUBLIC && !allowRestrictedWithSession && onReauthenticate == null) {
            val err = AppError.AttachmentRestricted(
                "Lampiran berstatus terbatas/embargo. Masuk ke akun RAMA di menu Akun untuk membuka akses."
            )
            _lastErrors.update { it + (attachment.url to err) }
            return@withContext AppResult.Failure(err)
        }

        val validation = UrlSecurityValidator.validateUrl(
            attachment.url,
            allowedHosts = setOf(AppConstants.RAMA_HOST)
        )
        if (validation is UrlValidationResult.Blocked) {
            val err = AppError.HostNotAllowed(attachment.url)
            _lastErrors.update { it + (attachment.url to err) }
            return@withContext AppResult.Failure(err)
        }

        val existing = database.storageDao().getDownloadedFileByUrl(attachment.url)
        if (existing != null) {
            val file = File(existing.localPath)
            if (file.exists() && UrlSecurityValidator.isSafeChildPath(downloadsDir.path, file.path)) {
                if (verifyFileSignature(file, attachment.extension)) {
                    return@withContext AppResult.Success(file)
                } else {
                    file.delete()
                    database.ramaDao().updateAttachmentLocalPath(attachment.url, null, null)
                }
            }
        }

        val safeName = UrlSecurityValidator.sanitizeFileName(
            attachment.fileName,
            fallback = "rama_document.${attachment.extension.ifBlank { "pdf" }}"
        )

        var activeSession = allowRestrictedWithSession
        var attemptedReauth = false

        if (attachment.accessRights != AccessRights.PUBLIC && !activeSession && onReauthenticate != null) {
            attemptedReauth = true
            activeSession = onReauthenticate()
            if (!activeSession) {
                val err = AppError.AttachmentRestricted(
                    "Akun RAMA ditolak atau sesi gagal dibuat (401/403). Periksa username/password di menu Akun."
                )
                _lastErrors.update { it + (attachment.url to err) }
                return@withContext AppResult.Failure(err)
            }
        }

        _activeDownloads.update {
            it + (attachment.url to DownloadProgress(attachment.url, 0L, -1L, null))
        }

        try {
            while (true) {
                currentCoroutineContext().ensureActive()
                if (cancelledUrls.contains(attachment.url)) {
                    val err = AppError.OperationCancelled("Unduhan dibatalkan.")
                    _lastErrors.update { it + (attachment.url to err) }
                    return@withContext AppResult.Failure(err)
                }

                val finalFile = File(downloadsDir, "${System.currentTimeMillis()}_$safeName")
                val tempFile = File(downloadsDir, "${finalFile.name}.part")
                if (!UrlSecurityValidator.isSafeChildPath(downloadsDir.path, finalFile.path)) {
                    val err = AppError.RecordValidationFailure("Nama file tidak aman.")
                    _lastErrors.update { it + (attachment.url to err) }
                    return@withContext AppResult.Failure(err)
                }

                val attemptResult = executeDownloadAttempt(
                    oaiIdentifier = oaiIdentifier,
                    attachment = attachment,
                    safeName = safeName,
                    finalFile = finalFile,
                    tempFile = tempFile,
                    maxBytes = maxBytes
                )

                when (attemptResult) {
                    is AttemptOutcome.Success -> {
                        clearError(attachment.url)
                        return@withContext AppResult.Success(attemptResult.file)
                    }
                    is AttemptOutcome.NeedsAuth -> {
                        if (!attemptedReauth && onReauthenticate != null && attemptResult.reason != AuthFailureReason.EMBARGO_OR_ADMIN) {
                            attemptedReauth = true
                            val reauthed = onReauthenticate()
                            if (reauthed) {
                                activeSession = true
                                continue
                            }
                            val err = AppError.AttachmentRestricted(
                                "Autentikasi ulang akun RAMA ditolak (401/403). Periksa username/password di menu Akun."
                            )
                            _lastErrors.update { it + (attachment.url to err) }
                            return@withContext AppResult.Failure(err)
                        }
                        val err = AppError.AttachmentRestricted(
                            classifyAuthErrorMessage(attemptResult.reason, attemptResult.statusCode, activeSession)
                        )
                        _lastErrors.update { it + (attachment.url to err) }
                        return@withContext AppResult.Failure(err)
                    }
                    is AttemptOutcome.Error -> {
                        _lastErrors.update { it + (attachment.url to attemptResult.error) }
                        return@withContext AppResult.Failure(attemptResult.error)
                    }
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } finally {
            activeCalls.remove(attachment.url)
            cancelledUrls.remove(attachment.url)
            _activeDownloads.update { it - attachment.url }
        }
        @Suppress("UNREACHABLE_CODE")
        return@withContext AppResult.Failure(AppError.AttachmentUnavailable())
    }

    internal enum class AuthFailureReason {
        REJECTED_HTTP,
        EMBARGO_OR_ADMIN,
        UNEXPECTED_LOGIN_REDIRECT
    }

    private sealed interface AttemptOutcome {
        data class Success(val file: File) : AttemptOutcome
        data class NeedsAuth(val reason: AuthFailureReason, val statusCode: Int? = null) : AttemptOutcome
        data class Error(val error: AppError) : AttemptOutcome
    }

    private suspend fun executeDownloadAttempt(
        oaiIdentifier: String,
        attachment: RamaAttachment,
        safeName: String,
        finalFile: File,
        tempFile: File,
        maxBytes: Long
    ): AttemptOutcome {
        val req = Request.Builder()
            .url(attachment.url)
            .header("Referer", AppConstants.RAMA_BASE_URL)
            .header(
                "Accept",
                "application/pdf,application/vnd.openxmlformats-officedocument.wordprocessingml.document,application/msword,image/jpeg,image/png,application/octet-stream,*/*;q=0.8"
            )
            .get()
            .build()

        val call = httpFactory.client.newCall(req)
        activeCalls[attachment.url] = call

        return try {
            call.execute().use { response ->
                val finalUrl = response.request.url.toString().lowercase()
                val contentType = response.header("Content-Type").orEmpty().lowercase()
                val extLower = attachment.extension.lowercase()

                if (finalUrl.contains("/cgi/users/login")) {
                    return AttemptOutcome.NeedsAuth(AuthFailureReason.UNEXPECTED_LOGIN_REDIRECT, response.code)
                }
                if (response.code == 401 || response.code == 403) {
                    val snippet = runCatching {
                        response.peekBody(4096).string().lowercase()
                    }.getOrDefault("")
                    val isEmbargo = snippet.contains("embargo") ||
                        snippet.contains("staff only") ||
                        snippet.contains("admin") ||
                        snippet.contains("not publicly accessible")
                    return AttemptOutcome.NeedsAuth(
                        reason = if (isEmbargo) AuthFailureReason.EMBARGO_OR_ADMIN else AuthFailureReason.REJECTED_HTTP,
                        statusCode = response.code
                    )
                }
                if (!response.isSuccessful) {
                    return AttemptOutcome.Error(AppError.HttpFailure(response.code))
                }

                val body = response.body ?: return AttemptOutcome.Error(AppError.AttachmentUnavailable())
                val contentLength = body.contentLength()
                if (contentLength > maxBytes) {
                    return AttemptOutcome.Error(AppError.ResponseTooLarge(maxBytes))
                }
                if (contentType.contains("text/html") && extLower in setOf("pdf", "docx", "doc", "jpg", "jpeg", "png")) {
                    val snippet = runCatching { response.peekBody(4096).string().lowercase() }.getOrDefault("")
                    val reason = when {
                        snippet.contains("embargo") || snippet.contains("administrator") || snippet.contains("staff only") ->
                            AuthFailureReason.EMBARGO_OR_ADMIN
                        else -> AuthFailureReason.UNEXPECTED_LOGIN_REDIRECT
                    }
                    return AttemptOutcome.NeedsAuth(reason, response.code)
                }

                val digest = MessageDigest.getInstance("SHA-256")
                var total = 0L
                var lastEmitBytes = 0L
                var lastEmitMs = System.currentTimeMillis()
                val buffer = ByteArray(16 * 1024)

                _activeDownloads.update {
                    it + (attachment.url to DownloadProgress(
                        url = attachment.url,
                        downloadedBytes = 0L,
                        totalBytes = contentLength,
                        percent = if (contentLength > 0L) 0 else null
                    ))
                }

                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            if (cancelledUrls.contains(attachment.url) || call.isCanceled()) {
                                tempFile.delete()
                                return AttemptOutcome.Error(AppError.OperationCancelled("Unduhan dibatalkan."))
                            }
                            val read = input.read(buffer)
                            if (read == -1) break
                            total += read
                            if (total > maxBytes) {
                                tempFile.delete()
                                return AttemptOutcome.Error(AppError.ResponseTooLarge(maxBytes))
                            }
                            digest.update(buffer, 0, read)
                            output.write(buffer, 0, read)

                            val nowMs = System.currentTimeMillis()
                            if (total - lastEmitBytes >= 32 * 1024L || nowMs - lastEmitMs >= 120L) {
                                lastEmitBytes = total
                                lastEmitMs = nowMs
                                val pct = if (contentLength > 0L) {
                                    ((total * 100L) / contentLength).toInt().coerceIn(0, 100)
                                } else null
                                _activeDownloads.update {
                                    it + (attachment.url to DownloadProgress(attachment.url, total, contentLength, pct))
                                }
                            }
                        }
                    }
                }

                val magicValid = verifyFileSignature(tempFile, attachment.extension)
                if (!magicValid) {
                    val snippet = readSnippet(tempFile).lowercase()
                    val looksHtml = looksLikeHtmlSnippet(snippet)
                    tempFile.delete()
                    return if (looksHtml) {
                        val reason = if (snippet.contains("embargo") || snippet.contains("staff only") || snippet.contains("admin")) {
                            AuthFailureReason.EMBARGO_OR_ADMIN
                        } else {
                            AuthFailureReason.UNEXPECTED_LOGIN_REDIRECT
                        }
                        AttemptOutcome.NeedsAuth(reason, response.code)
                    } else if (attachment.accessRights != AccessRights.PUBLIC) {
                        AttemptOutcome.NeedsAuth(AuthFailureReason.EMBARGO_OR_ADMIN, response.code)
                    } else {
                        AttemptOutcome.Error(AppError.InvalidContentType(attachment.extension))
                    }
                }

                if (!tempFile.renameTo(finalFile)) {
                    tempFile.copyTo(finalFile, overwrite = true)
                    tempFile.delete()
                }

                val sha256Hex = digest.digest().joinToString("") { "%02x".format(it) }
                val now = clock.nowUtcIso()
                database.storageDao().upsertDownloadedFile(
                    DownloadedFileEntity(
                        url = attachment.url,
                        oaiIdentifier = oaiIdentifier,
                        fileName = safeName,
                        localPath = finalFile.absolutePath,
                        sizeBytes = total,
                        sha256 = sha256Hex,
                        downloadedAtUtc = now,
                        lastAccessedAtUtc = now
                    )
                )
                database.ramaDao().updateAttachmentLocalPath(attachment.url, finalFile.absolutePath, total)
                diagnosticLogger.log("INFO", "DOWNLOAD", "Saved attachment size=$total ext=${attachment.extension}")
                AttemptOutcome.Success(finalFile)
            }
        } catch (ce: CancellationException) {
            tempFile.delete()
            call.cancel()
            throw ce
        } catch (e: SecurityPolicyException) {
            tempFile.delete()
            AttemptOutcome.Error(e.appError)
        } catch (_: SSLException) {
            tempFile.delete()
            AttemptOutcome.Error(AppError.TlsFailure("Koneksi SSL/TLS ke server RAMA gagal. Periksa jaringan/sertifikat."))
        } catch (_: SocketTimeoutException) {
            tempFile.delete()
            AttemptOutcome.Error(AppError.ConnectionTimeout("Waktu unduh habis (timeout). Periksa koneksi lalu coba lagi."))
        } catch (_: UnknownHostException) {
            tempFile.delete()
            AttemptOutcome.Error(AppError.NetworkUnavailable("Tidak dapat menjangkau rama.unimal.ac.id. Periksa koneksi internet."))
        } catch (_: IOException) {
            tempFile.delete()
            if (cancelledUrls.contains(attachment.url) || call.isCanceled()) {
                AttemptOutcome.Error(AppError.OperationCancelled("Unduhan dibatalkan."))
            } else {
                AttemptOutcome.Error(AppError.NetworkUnavailable("Koneksi terputus saat mengunduh lampiran. Silakan coba lagi."))
            }
        } catch (_: Exception) {
            tempFile.delete()
            AttemptOutcome.Error(AppError.AttachmentUnavailable("Lampiran gagal diunduh dari server RAMA."))
        } finally {
            activeCalls.remove(attachment.url)
        }
    }

    suspend fun clearAllDownloads(): Long = withContext(Dispatchers.IO) {
        val dir = downloadsDir
        var freed = 0L
        dir.listFiles()?.forEach { file ->
            freed += file.length()
            file.delete()
        }
        database.storageDao().clearAllDownloadedFiles()
        database.ramaDao().clearAllAttachmentLocalPaths()
        _lastErrors.value = emptyMap()
        freed
    }

    /**
     * A-06.4: bersihkan unduhan yatim - baris yang record induknya sudah terhapus/
     * tombstone beserta file fisiknya. Dipanggil sekali saat startup (AppContainer)
     * dan setelah sinkronisasi menghapus record. Mengembalikan jumlah yang dibersihkan.
     */
    suspend fun cleanupOrphanedDownloads(): Int = withContext(Dispatchers.IO) {
        val orphans = database.storageDao().getOrphanedDownloadedFiles()
        orphans.forEach { row ->
            runCatching { File(row.localPath).delete() }
            database.storageDao().deleteDownloadedFile(row.id)
        }
        orphans.size
    }

    fun calculateDownloadsBytes(): Long {
        return downloadsDir.listFiles()?.sumOf { it.length() } ?: 0L
    }

    private fun readSnippet(file: File): String {
        if (!file.exists() || file.length() < 5) return ""
        val bytes = ByteArray(minOf(1024L, file.length()).toInt())
        file.inputStream().use { it.read(bytes) }
        return String(bytes, Charsets.UTF_8)
    }

    internal companion object {
        fun classifyAuthErrorMessage(
            reason: AuthFailureReason,
            statusCode: Int?,
            hasActiveSession: Boolean
        ): String = when (reason) {
            AuthFailureReason.EMBARGO_OR_ADMIN ->
                "Dokumen berstatus embargo atau khusus admin/staf di server RAMA${statusCode?.let { " (HTTP $it)" } ?: ""}."
            AuthFailureReason.UNEXPECTED_LOGIN_REDIRECT ->
                if (hasActiveSession) {
                    "Server RAMA mengalihkan ke halaman login HTML tak terduga. Sesi mungkin ditolak; silakan masuk ulang di menu Akun."
                } else {
                    "Server RAMA mengalihkan lampiran ke halaman login HTML. Masuk ke akun RAMA terlebih dahulu lalu coba lagi."
                }
            AuthFailureReason.REJECTED_HTTP ->
                "Akses akun ditolak server RAMA (HTTP ${statusCode ?: 403}). Periksa kembali username/password di menu Akun."
        }

        fun looksLikeHtmlSnippet(lowerSnippet: String): Boolean {
            val trimmed = lowerSnippet.trimStart()
            return trimmed.startsWith("<!doctype") || trimmed.startsWith("<html") || trimmed.contains("<form")
        }

        fun verifyFileSignature(file: File, extension: String): Boolean {
            if (!file.exists() || file.length() < 4) return false
            val header = ByteArray(8)
            val count = file.inputStream().use { it.read(header) }
            if (count < 4) return false
            return when (extension.lowercase()) {
                "pdf" -> header[0] == 0x25.toByte() && header[1] == 0x50.toByte() && header[2] == 0x44.toByte() && header[3] == 0x46.toByte() // %PDF
                "docx" -> header[0] == 0x50.toByte() && header[1] == 0x4B.toByte() && header[2] == 0x03.toByte() && header[3] == 0x04.toByte() // PK..
                "doc" -> header[0] == 0xD0.toByte() && header[1] == 0xCF.toByte() && header[2] == 0x11.toByte() && header[3] == 0xE0.toByte() // OLE2
                "jpg", "jpeg" -> header[0] == 0xFF.toByte() && header[1] == 0xD8.toByte() && header[2] == 0xFF.toByte()
                "png" -> count >= 4 && header[0] == 0x89.toByte() && header[1] == 0x50.toByte() && header[2] == 0x4E.toByte() && header[3] == 0x47.toByte()
                else -> true
            }
        }
    }
}
