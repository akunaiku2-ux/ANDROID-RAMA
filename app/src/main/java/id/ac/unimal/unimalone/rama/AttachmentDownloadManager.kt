package id.ac.unimal.unimalone.rama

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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

class AttachmentDownloadManager(
    private val context: Context,
    private val database: UnimalDatabase,
    private val httpFactory: HttpClientFactory,
    private val diagnosticLogger: DiagnosticLogger,
    private val clock: Clock = SystemClock()
) {
    private val downloadsDir: File
        get() = File(context.filesDir, "downloads").apply { mkdirs() }

    suspend fun downloadSingleAttachment(
        oaiIdentifier: String,
        attachment: RamaAttachment,
        allowRestrictedWithSession: Boolean = false,
        maxBytes: Long = AppConstants.MAX_ATTACHMENT_BYTES
    ): AppResult<File> = withContext(Dispatchers.IO) {
        if (attachment.accessRights != AccessRights.PUBLIC && !allowRestrictedWithSession) {
            return@withContext AppResult.Failure(
                AppError.AttachmentRestricted("Lampiran ini terkunci. Masuk ke akun RAMA untuk membukanya.")
            )
        }

        val validation = UrlSecurityValidator.validateUrl(
            attachment.url,
            allowedHosts = setOf(AppConstants.RAMA_HOST)
        )
        if (validation is UrlValidationResult.Blocked) {
            return@withContext AppResult.Failure(AppError.HostNotAllowed(attachment.url))
        }

        val existing = database.storageDao().getDownloadedFileByUrl(attachment.url)
        if (existing != null) {
            val file = File(existing.localPath)
            if (file.exists() && UrlSecurityValidator.isSafeChildPath(downloadsDir.path, file.path)) {
                return@withContext AppResult.Success(file)
            }
        }

        val safeName = UrlSecurityValidator.sanitizeFileName(
            attachment.fileName,
            fallback = "rama_document.${attachment.extension.ifBlank { "pdf" }}"
        )
        val finalFile = File(downloadsDir, "${System.currentTimeMillis()}_$safeName")
        val tempFile = File(downloadsDir, "${finalFile.name}.part")

        if (!UrlSecurityValidator.isSafeChildPath(downloadsDir.path, finalFile.path)) {
            return@withContext AppResult.Failure(AppError.RecordValidationFailure("Nama file tidak aman."))
        }

        return@withContext try {
            val req = Request.Builder().url(attachment.url).get().build()
            httpFactory.client.newCall(req).execute().use { response ->
                if (response.code == 401 || response.code == 403) {
                    return@withContext AppResult.Failure(
                        AppError.AttachmentRestricted("Sesi RAMA diperlukan atau telah berakhir. Silakan masuk ulang.")
                    )
                }
                if (!response.isSuccessful) {
                    return@withContext AppResult.Failure(AppError.HttpFailure(response.code))
                }
                val body = response.body ?: return@withContext AppResult.Failure(AppError.AttachmentUnavailable())
                val contentType = response.header("Content-Type").orEmpty().lowercase()
                val extLower = attachment.extension.lowercase()
                if (contentType.contains("text/html") && (extLower == "pdf" || extLower == "docx")) {
                    return@withContext AppResult.Failure(
                        AppError.AttachmentRestricted("Sesi RAMA diperlukan atau telah berakhir. Silakan masuk ulang.")
                    )
                }
                if (body.contentLength() > maxBytes) {
                    return@withContext AppResult.Failure(AppError.ResponseTooLarge(maxBytes))
                }

                val digest = MessageDigest.getInstance("SHA-256")
                var total = 0L
                val buffer = ByteArray(16 * 1024)
                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            total += read
                            if (total > maxBytes) {
                                tempFile.delete()
                                return@withContext AppResult.Failure(AppError.ResponseTooLarge(maxBytes))
                            }
                            digest.update(buffer, 0, read)
                            output.write(buffer, 0, read)
                        }
                    }
                }

                // Basic file signature check for PDF and DOCX (ZIP magic bytes)
                val magicValid = verifyFileSignature(tempFile, attachment.extension)
                if (!magicValid) {
                    tempFile.delete()
                    if (attachment.accessRights != AccessRights.PUBLIC) {
                        return@withContext AppResult.Failure(
                            AppError.AttachmentRestricted("Sesi RAMA diperlukan atau telah berakhir. Silakan masuk ulang.")
                        )
                    }
                    return@withContext AppResult.Failure(AppError.InvalidContentType(attachment.extension))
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
                AppResult.Success(finalFile)
            }
        } catch (e: SecurityPolicyException) {
            tempFile.delete()
            AppResult.Failure(e.appError)
        } catch (_: Exception) {
            tempFile.delete()
            AppResult.Failure(AppError.AttachmentUnavailable())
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
        freed
    }

    fun calculateDownloadsBytes(): Long {
        return downloadsDir.listFiles()?.sumOf { it.length() } ?: 0L
    }

    private fun verifyFileSignature(file: File, extension: String): Boolean {
        if (!file.exists() || file.length() < 4) return false
        val header = ByteArray(4)
        file.inputStream().use { it.read(header) }
        return when (extension.lowercase()) {
            "pdf" -> header[0] == 0x25.toByte() && header[1] == 0x50.toByte() && header[2] == 0x44.toByte() && header[3] == 0x46.toByte() // %PDF
            "docx" -> header[0] == 0x50.toByte() && header[1] == 0x4B.toByte() && header[2] == 0x03.toByte() && header[3] == 0x04.toByte() // PK..
            else -> true
        }
    }
}
