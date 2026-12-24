package uz.focus.spike

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.view.accessibility.AccessibilityManager

private const val ID = 2
private const val CHANNEL = "alert"

// Har 15 daqiqada (tizim ruxsat bergan eng qisqa oraliq) nazorat ishlayotganini tekshiradi.
class Watchdog : JobService() {
    private val handler = Handler(Looper.getMainLooper())

    override fun onStartJob(params: JobParameters): Boolean {
        val nm = getSystemService(NotificationManager::class.java)
        if (problem() == null) {
            nm.cancel(ID)
            return false
        }
        // Jarayon hozirgina qayta ishga tushgan bo'lsa servis hali ulanmagan bo'lishi mumkin.
        handler.postDelayed({
            problem()?.let { nm.alert(it) } ?: nm.cancel(ID)
            jobFinished(params, false)
        }, 15_000)
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        handler.removeCallbacksAndMessages(null)
        return false
    }

    private fun problem(): String? = when {
        !serviceRunning() -> "Vaqt sanalmayapti. Focus Spike'ni qayta yoqing."
        !batteryUnrestricted() -> "Batareya cheklovi nazoratni muzlatib qo'yadi."
        else -> null
    }

    private fun NotificationManager.alert(message: String) {
        createNotificationChannel(NotificationChannel(CHANNEL, "Nazorat to'xtadi", NotificationManager.IMPORTANCE_HIGH))
        val open = PendingIntent.getActivity(this@Watchdog, 0, Intent(this@Watchdog, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        notify(ID, Notification.Builder(this@Watchdog, CHANNEL)
            .setSmallIcon(R.drawable.ic_mark)
            .setContentTitle("Nazorat ishlamayapti")
            .setContentText(message)
            .setContentIntent(open)
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .build())
    }

    companion object {
        fun schedule(context: Context) {
            val job = JobInfo.Builder(ID, ComponentName(context, Watchdog::class.java))
                .setPeriodic(15 * 60_000L)
                .setPersisted(true)
                .build()
            context.getSystemService(JobScheduler::class.java).schedule(job)
        }
    }
}

// Ro'yxatda faqat tizim haqiqatan ulagan servislar bo'ladi ("crashed" holati bu yerda ko'rinmaydi).
fun Context.serviceRunning(): Boolean = getSystemService(AccessibilityManager::class.java)
    .getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
    .any { it.resolveInfo.serviceInfo.packageName == packageName }

// HyperOS cheklovdagi ilovani boshqa ilova ochilganda muzlatadi: servis ulangan ko'rinadi, lekin ishlamaydi.
fun Context.batteryUnrestricted(): Boolean =
    getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName)
