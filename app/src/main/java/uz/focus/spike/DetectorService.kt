package uz.focus.spike

import android.accessibilityservice.AccessibilityService
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import android.util.TypedValue
import android.view.Display
import android.view.Gravity
import android.view.WindowManager
import android.view.WindowManager.LayoutParams as LP
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.TextView
import android.widget.Toast
import java.time.LocalDate

private const val INSTAGRAM = "com.instagram.android"
private const val YOUTUBE = "com.google.android.youtube"
private const val HIT = "FocusHit"
private const val DUMP = "FocusDump"
private const val AMBER = 0xFFFFB020.toInt()
private const val RED = 0xFFFF4D4D.toInt()

class DetectorService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private val wm by lazy { getSystemService(WINDOW_SERVICE) as WindowManager }
    private val prefs by lazy { getSharedPreferences("usage", MODE_PRIVATE) }
    private val power by lazy { getSystemService(PowerManager::class.java) }
    private var pill: TextView? = null
    private var pillFailed = false
    private var lastTick = 0L
    private var lastBack = 0L
    private var lastDump = 0L

    // Diagnostika: servis ishga tushganini telefonda ko'rsatadi.
    override fun onServiceConnected() {
        Log.i(HIT, "servis ulandi")
        Toast.makeText(this, "Focus Spike ulandi", Toast.LENGTH_SHORT).show()
        keepAlive()
    }

    // HyperOS (Greezer) fondagi jarayonni muzlatadi; foreground servis bunga yo'l qo'ymaydi.
    private fun keepAlive() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("focus", "Focus Spike", NotificationManager.IMPORTANCE_MIN))
        val n = Notification.Builder(this, "focus")
            .setSmallIcon(android.R.drawable.ic_menu_recent_history)
            .setContentTitle("Focus Spike ishlayapti")
            .build()
        try {
            startForeground(1, n)
            Log.i(HIT, "foreground yoqildi")
        } catch (e: Exception) {
            Log.e(HIT, "foreground bo'lmadi", e)
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        val root = rootInActiveWindow ?: return
        val pkg = root.packageName?.toString() ?: return
        if (pkg == INSTAGRAM || pkg == YOUTUBE) startTimer()
        val now = SystemClock.elapsedRealtime()

        if (now - lastDump > 3000) {
            lastDump = now
            Log.d(DUMP, "==== $pkg ${AccessibilityEvent.eventTypeToString(event.eventType)}")
            dump(root, 0)
        }

        // ID'lar Redmi Note 14 dump'laridan (2026-11-29); ilova yangilanishida o'zgarishi mumkin.
        val hit = when (pkg) {
            YOUTUBE -> root.findAny { n -> n.viewIdResourceName.orEmpty().let { it.endsWith("reel_time_bar") || it.endsWith("reel_recycler") } && n.isVisibleToUser }
            INSTAGRAM -> root.findAny { it.viewIdResourceName.orEmpty().endsWith("clips_viewer_view_pager") && it.isVisibleToUser }
            else -> false
        }
        if (hit && now - lastBack > 1500) {
            lastBack = now
            Log.i(HIT, "$pkg: short-video ekran -> BACK")
            performGlobalAction(GLOBAL_ACTION_BACK)
        }
    }

    // Har soniya: ekran yoniq va faol oyna IG/YT bo'lsa vaqt qo'shiladi, aks holda pill yopiladi.
    private val tick = object : Runnable {
        override fun run() {
            val pkg = rootInActiveWindow?.packageName?.toString()
            if (!power.isInteractive || (pkg != INSTAGRAM && pkg != YOUTUBE)) {
                Log.i(HIT, "timer stop: pkg=$pkg interactive=${power.isInteractive}")
                return stopTimer()
            }
            val now = SystemClock.elapsedRealtime()
            val key = LocalDate.now().toString()
            // ponytail: diskka har soniya yoziladi; MVP'da yig'ib yozish kerak
            val spent = prefs.getLong(key, 0) + minOf(now - lastTick, 2000)
            prefs.edit().putLong(key, spent).apply()
            lastTick = now
            render(spent / 1000)
            handler.postDelayed(this, 1000)
        }
    }

    private fun startTimer() {
        if (pill != null || pillFailed) return
        Log.i(HIT, "timer start")
        showPill()
        if (pill == null) return
        lastTick = SystemClock.elapsedRealtime()
        handler.post(tick)
    }

    private fun stopTimer() {
        handler.removeCallbacks(tick)
        pill?.let { wm.removeView(it) }
        pill = null
    }

    private fun render(spentSec: Long) {
        val left = LIMIT_SEC - spentSec
        pill?.text = pillText(spentSec)
        pill?.setTextColor(if (left < 0) RED else if (left < 60) AMBER else Color.WHITE)
    }

    // Qora pill old kamera teshigidan boshlanadi, matn teshikdan o'ngda. Teshik bo'lmasa: tepada markazda.
    private fun showPill() {
        val pad = dp(6)
        val hole = cutoutRect()
        val view = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            fontFeatureSettings = "tnum"
            gravity = Gravity.CENTER_VERTICAL
            background = GradientDrawable().apply { setColor(Color.BLACK); cornerRadius = dp(100).toFloat() }
            setPadding(if (hole != null) hole.width() + pad * 2 else dp(10), 0, dp(10), 0)
        }
        val lp = LP(
            LP.WRAP_CONTENT,
            hole?.height() ?: dp(24),
            LP.TYPE_ACCESSIBILITY_OVERLAY,
            LP.FLAG_NOT_FOCUSABLE or LP.FLAG_NOT_TOUCHABLE or LP.FLAG_LAYOUT_IN_SCREEN or LP.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            if (hole != null) {
                gravity = Gravity.TOP or Gravity.START
                x = maxOf(hole.left - pad, 0)
                y = hole.top // vertikal chegara = cutout chegarasi, kontentga tushmaydi
            } else {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                y = dp(4)
            }
            if (Build.VERSION.SDK_INT >= 28) layoutInDisplayCutoutMode = LP.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        try {
            wm.addView(view, lp)
            pill = view
        } catch (e: Exception) {
            Log.e(HIT, "pill chiqmadi", e)
            pillFailed = true // har event'da toast takrorlanmasin
            Toast.makeText(this, "Pill xatosi: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun cutoutRect(): Rect? {
        if (Build.VERSION.SDK_INT < 29) return null
        val display = getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY)
        return display?.cutout?.boundingRectTop?.takeUnless { it.isEmpty }
    }

    // Ekran aylansa (YouTube fullscreen) kamera joyi o'zgaradi, pill qayta joylashtiriladi.
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (pill != null) { stopTimer(); startTimer() }
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        stopTimer()
        super.onDestroy()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}

private fun AccessibilityNodeInfo.findAny(limit: Int = 300, match: (AccessibilityNodeInfo) -> Boolean): Boolean {
    val queue = ArrayDeque<AccessibilityNodeInfo>().apply { add(this@findAny) }
    var seen = 0
    while (queue.isNotEmpty() && seen++ < limit) {
        val n = queue.removeFirst()
        if (match(n)) return true
        for (i in 0 until n.childCount) n.getChild(i)?.let(queue::add)
    }
    return false
}

// Matn (DM va h.k.) yozilmaydi: faqat class, id, qisqa description.
private fun dump(n: AccessibilityNodeInfo, depth: Int) {
    if (depth > 30) return
    val cls = n.className?.toString()?.substringAfterLast('.')
    val sel = if (n.isSelected) " [selected]" else ""
    Log.d(DUMP, "${"  ".repeat(depth)}$cls id=${n.viewIdResourceName} desc=${n.contentDescription?.take(40)}$sel")
    for (i in 0 until n.childCount) n.getChild(i)?.let { dump(it, depth + 1) }
}
