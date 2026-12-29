/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.academic

/**
 * Ngurus WorkManager dan BroadcastReceiver pas HP abis reboot supaya pengingat kelas gak ikutan molor atau kelupaan bunyi.
 */

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.R
import id.ac.unimal.unimalone.app.UnimalOneApplication
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

object ClassReminderScheduler {
    private const val WORK_NAME = "unimal_one_class_reminder"
    const val CHANNEL_ID = "class_reminders"
    const val KEY_LEAD_MINUTES = "lead_minutes"

    fun schedule(context: Context, leadMinutes: Int) {
        ensureNotificationChannel(context)
        val request = PeriodicWorkRequestBuilder<ClassReminderWorker>(15, TimeUnit.MINUTES)
            .setInputData(workDataOf(KEY_LEAD_MINUTES to leadMinutes.coerceIn(5, 60)))
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Pengingat Kelas",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Pengingat jadwal kelas Universitas Malikussaleh (WIB)"
            }
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.createNotificationChannel(channel)
        }
    }
}

class ClassReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(applicationContext, android.Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return Result.success()
        }

        val leadMinutes = inputData.getInt(ClassReminderScheduler.KEY_LEAD_MINUTES, 15)
        val app = applicationContext as? UnimalOneApplication ?: return Result.success()
        val schedules = app.container.database.academicDao().getAllSchedules()
        if (schedules.isEmpty()) return Result.success()

        val wib = TimeZone.getTimeZone("Asia/Jakarta")
        val cal = Calendar.getInstance(wib)
        val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val todayEnum = when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> "MONDAY"
            Calendar.TUESDAY -> "TUESDAY"
            Calendar.WEDNESDAY -> "WEDNESDAY"
            Calendar.THURSDAY -> "THURSDAY"
            Calendar.FRIDAY -> "FRIDAY"
            Calendar.SATURDAY -> "SATURDAY"
            else -> "SUNDAY"
        }

        val upcoming = schedules.filter { entry ->
            if (entry.dayOfWeek != todayEnum) return@filter false
            val startMin = AcademicEngine.parseTimeMinutes(entry.startTime) ?: return@filter false
            val diff = startMin - nowMinutes
            diff in 1..leadMinutes
        }

        if (upcoming.isNotEmpty()) {
            ClassReminderScheduler.ensureNotificationChannel(applicationContext)
            val first = upcoming.first()
            val notif = NotificationCompat.Builder(applicationContext, ClassReminderScheduler.CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_unimal)
                .setContentTitle("Kelas Sebentar Lagi: ${first.courseName}")
                .setContentText("${first.startTime ?: ""} WIB${first.room?.let { " • Ruang $it" } ?: ""}")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .build()
            runCatching {
                NotificationManagerCompat.from(applicationContext).notify(first.id.toInt() + 1000, notif)
            }
        }
        return Result.success()
    }
}

class BootRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            ClassReminderScheduler.ensureNotificationChannel(context)
            val app = context.applicationContext as? UnimalOneApplication ?: return
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val settings = app.container.settingsRepository.settings.first()
                    if (settings.classRemindersEnabled) {
                        ClassReminderScheduler.schedule(context.applicationContext, settings.reminderLeadMinutes)
                    }
                } catch (_: Exception) {
                    // Best-effort reschedule
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
