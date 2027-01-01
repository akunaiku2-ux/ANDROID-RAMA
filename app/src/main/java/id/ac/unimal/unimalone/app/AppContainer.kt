/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.app

/**
 * Wadah DI manual buat semua repository, HttpClient, vault, dan launcher intent eksternal supaya objek berat cuma dibikin sekali seumur hidup app.
 */

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.content.FileProvider
import id.ac.unimal.unimalone.academic.AcademicRepository
import id.ac.unimal.unimalone.ai.AiHistoryRepository
import id.ac.unimal.unimalone.ai.ResearchAiService
import id.ac.unimal.unimalone.database.DiagnosticLogger
import id.ac.unimal.unimalone.database.UnimalDatabase
import id.ac.unimal.unimalone.network.HttpClientFactory
import id.ac.unimal.unimalone.portal.PortalSelectorEngine
import id.ac.unimal.unimalone.rama.AttachmentDownloadManager
import id.ac.unimal.unimalone.rama.RamaAuthManager
import id.ac.unimal.unimalone.rama.RamaRepository
import id.ac.unimal.unimalone.security.SecureCredentialStore
import id.ac.unimal.unimalone.security.UrlSecurityValidator
import id.ac.unimal.unimalone.security.UrlValidationResult
import id.ac.unimal.unimalone.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File

class AppContainer(val context: Context) {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var allowPortalHttpCache: Boolean = false

    val settingsRepository = SettingsRepository(context)
    val database = UnimalDatabase.build(context)
    val diagnosticLogger = DiagnosticLogger(database.storageDao())
    val credentialStore = SecureCredentialStore(context)

    val httpClientFactory = HttpClientFactory(
        allowPortalHttpProvider = { allowPortalHttpCache },
        onDiagnosticLog = { sev, sub, msg -> diagnosticLogger.log(sev, sub, msg) },
        httpCacheDir = File(context.cacheDir, "http_cache")
    )

    val ramaAuthManager = RamaAuthManager(credentialStore, httpClientFactory, diagnosticLogger)
    val ramaRepository = RamaRepository(database, httpClientFactory, diagnosticLogger)
    val downloadManager = AttachmentDownloadManager(context, database, httpClientFactory, diagnosticLogger)
    val portalEngine = PortalSelectorEngine(context, httpClientFactory)
    val academicRepository = AcademicRepository(database)
    val aiHistoryRepository = AiHistoryRepository(database)
    val researchToolsRepository = id.ac.unimal.unimalone.tools.ResearchToolsRepository(database.researchToolsDao())
    val researchAiService = ResearchAiService()

    init {
        appScope.launch {
            settingsRepository.settings.collect { settings ->
                allowPortalHttpCache = settings.allowPortalHttp
            }
        }
        // A-06.4: sapu unduhan yatim sekali per proses (best-effort, tidak boleh
        // menggagalkan startup).
        appScope.launch {
            runCatching { downloadManager.cleanupOrphanedDownloads() }
        }
    }

    fun getPortalHttpAllowedSnapshot(): Boolean = allowPortalHttpCache
}

class UnimalOneApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        // NOTE: Firebase App Check is intentionally NOT initialized here.
        // It is wired in MainActivity.onCreate(this, intent) so debug tokens from Intent extras work.
        container = AppContainer(this)
    }
}

object ExternalIntentHelper {
    fun openCampusUrl(
        context: Context,
        rawUrl: String,
        allowPortalHttp: Boolean,
        allowAnyPublicWebSource: Boolean = false
    ): Boolean {
        val allowed = if (allowAnyPublicWebSource) {
            rawUrl.startsWith("https://", ignoreCase = true)
        } else {
            UrlSecurityValidator.validateUrl(rawUrl, allowPortalHttp = allowPortalHttp) is UrlValidationResult.Allowed
        }
        if (!allowed) return false

        val uri = runCatching { Uri.parse(rawUrl) }.getOrNull() ?: return false
        return try {
            CustomTabsIntent.Builder()
                .setShowTitle(true)
                .build()
                .launchUrl(context, uri)
            true
        } catch (_: Exception) {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, uri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                })
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    fun shareTextFile(context: Context, fileName: String, mimeType: String, content: String): Boolean {
        return try {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safeName = UrlSecurityValidator.sanitizeFileName(fileName, "export.txt")
            val file = File(exportDir, safeName)
            file.writeText(content, Charsets.UTF_8)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(sendIntent, fileName).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openDocumentViaFileProvider(context: Context, file: File, mimeType: String): Boolean {
        return try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(viewIntent, file.name).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            false
        }
    }
}
