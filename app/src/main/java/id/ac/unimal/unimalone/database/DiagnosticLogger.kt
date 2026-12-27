package id.ac.unimal.unimalone.database

import id.ac.unimal.unimalone.core.Clock
import id.ac.unimal.unimalone.core.SystemClock
import id.ac.unimal.unimalone.security.LogRedactor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class DiagnosticLogger(
    private val dao: StorageAndDiagnosticDao,
    private val clock: Clock = SystemClock()
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun log(severity: String, subsystem: String, rawMessage: String) {
        val redacted = LogRedactor.redact(rawMessage)
        val cid = LogRedactor.newCorrelationId()
        val now = clock.nowUtcIso()
        scope.launch {
            try {
                dao.insertDiagnostic(
                    DiagnosticEventEntity(
                        timestampUtc = now,
                        severity = severity.uppercase(),
                        subsystem = subsystem.uppercase(),
                        correlationId = cid,
                        messageRedacted = redacted
                    )
                )
                dao.trimDiagnostics(500)
            } catch (_: Exception) {
                // Never crash app due to diagnostic logging failure
            }
        }
    }

    suspend fun exportBundleText(): String {
        val events = dao.getDiagnosticsForExport()
        val sb = StringBuilder()
        sb.appendLine("# Unimal One Redacted Diagnostic Bundle")
        sb.appendLine("# Generated: ${clock.nowUtcIso()}")
        sb.appendLine("# Count: ${events.size}")
        sb.appendLine()
        for (e in events) {
            sb.appendLine("[${e.timestampUtc}] ${e.severity} ${e.subsystem} cid=${e.correlationId} :: ${LogRedactor.redact(e.messageRedacted)}")
        }
        return sb.toString()
    }
}
