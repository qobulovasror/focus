package uz.focus.spike

import android.accessibilityservice.AccessibilityService
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.SharedPreferences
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

private const val HIT = "FocusHit"
private const val DUMP = "FocusDump"
private const val AMBER = 0xFFFFB020.toInt()
const val RED = 0xFFFF4D4D.toInt()
private const val SYSTEM_UI = "com.android.systemui"
private const val FLUSH_MS = 10_000L
private const val SAME_VISIT_MS = 60_000L // shu vaqt ichida qaytilsa pauza takrorlanmaydi

class DetectorService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private val wm by lazy { getSystemService(WINDOW_SERVICE) as WindowManager }
    private val store by lazy { Store.get(this) }
    private val gate by lazy { Gate(this, store, ::enter) }
    private val apps by lazy { Apps(this) }
    private var limits = emptyMap<String, Int>()
    private var limitsDay = ""
    private val power by lazy { getSystemService(PowerManager::class.java) }
    private var pill: TextView? = null
    private var pillFailed = false
    private var current: String? = null // hozir sanalayotgan ilova
    private var day = ""
    private var spentMs = 0L
    private var hasExtra = false
    private var unsavedMs = 0L
    private var lastTick = 0L
    private var lastBack = 0L
    private var lastDump = 0L
    private val lastSeen = mutableMapOf<String, Long>()
    private var closing = false // yopish tugaguncha event'lar e'tiborsiz

    // Diagnostika: servis ishga tushganini telefonda ko'rsatadi.
    override fun onServiceConnected() {
        Log.i(HIT, "servis ulandi")
        Toast.makeText(this, "Focus Spike ulandi", Toast.LENGTH_SHORT).show()
        keepAlive()
        Watchdog.schedule(this)
        apps.prefs.registerOnSharedPreferenceChangeListener(onAppsChanged)
        loadApps()
    }

    private val onAppsChanged = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> loadApps() }

    // Tizim faqat ro'yxatdagi ilovalar event'ini yuboradi, boshqalarini servis ko'rmaydi.
    private fun loadApps() {
        limitsDay = today()
        limits = apps.limits(limitsDay)
        if (current != null && current !in limits) stopTimer()
        // Ro'yxat bo'sh bo'lsa tizim hamma ilovani yuboradi, shuning uchun o'zimizning paket ham qo'shiladi.
        serviceInfo = serviceInfo?.apply { packageNames = (limits.keys + packageName).toTypedArray() }
    }

    // Jarayon o'ldirilmasligi uchun. HyperOS muzlatishiga bu yetmaydi, batareya cheklovini olib tashlash ham kerak.
    private fun keepAlive() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("focus", "Focus Spike", NotificationManager.IMPORTANCE_MIN))
        val n = Notification.Builder(this, "focus")
            .setSmallIcon(R.drawable.ic_mark)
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
        if (gate.isOpen || closing) return
        if (today() != limitsDay) loadApps()
        val root = rootInActiveWindow ?: return
        val active = root.packageName?.toString() ?: return
        if (active == SYSTEM_UI) return
        val pkg = watched(active) ?: return
        startTimer(pkg, pip = pkg != active)
        if (pkg != active || current == null) return
        val now = SystemClock.elapsedRealtime()

        // Yoqish: adb shell setprop log.tag.FocusDump DEBUG
        if (Log.isLoggable(DUMP, Log.DEBUG) && now - lastDump > 3000) {
            lastDump = now
            Log.d(DUMP, "==== $pkg ${AccessibilityEvent.eventTypeToString(event.eventType)}")
            dump(root, 0)
        }
        blockShorts(root, pkg)
    }

    // Event'da ham, har soniyada ham chaqiriladi: ochiq qolgan Shorts'ga qaytilganda event kelmasligi mumkin.
    private fun blockShorts(root: AccessibilityNodeInfo, pkg: String) {
        val now = SystemClock.elapsedRealtime()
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
            store.addEvent(today(), pkg, Store.SHORT)
        }
    }

    // Har soniya: ekran yoniq va faol oyna shu ilova bo'lsa vaqt qo'shiladi, boshqa ilova bo'lsa to'xtaydi.
    private val tick = object : Runnable {
        override fun run() {
            val pkg = current ?: return
            val root = rootInActiveWindow
            val active = root?.packageName?.toString()
            val now = SystemClock.elapsedRealtime()
            // Bildirishnoma pardasi yoki oyna almashishi: sanamay kutamiz, aks holda passiv video sanalmay qoladi.
            val paused = active == null || active == SYSTEM_UI
            val next = if (paused) pkg else watched(active)
            if (!power.isInteractive || next != pkg) {
                Log.i(HIT, "timer stop: pkg=$active interactive=${power.isInteractive}")
                stopTimer()
                if (power.isInteractive && next != null) startTimer(next, pip = next != active)
                return
            }
            if (today() != day) {
                flush()
                loadApps()
                if (current == null) return // bugundan kuzatilmaydi
                loadDay(pkg)
            }
            if (!paused) {
                val delta = minOf(now - lastTick, 2000)
                spentMs += delta
                unsavedMs += delta
                if (unsavedMs >= FLUSH_MS) flush()
            }
            lastTick = now
            if (left(pkg) <= 0) return closeApp(pkg, pip = !paused && active != pkg)
            render(pkg)
            if (root != null && active == pkg) blockShorts(root, pkg)
            handler.postDelayed(this, 1000)
        }
    }

    // Sanaladigan ilova: ochiq turgani, bo'lmasa kichik oynada (PiP) ishlayotgani.
    private fun watched(active: String?): String? =
        if (active in limits) active else pipRoots().map { it.packageName?.toString() }.firstOrNull { it in limits }

    private fun pipRoots() = windows.filter { it.isInPictureInPictureMode }.mapNotNull { it.root }

    private fun startTimer(pkg: String, pip: Boolean) {
        if (current == pkg) return
        stopTimer()
        loadDay(pkg)
        if (left(pkg) <= 0) return closeApp(pkg, pip)
        val seen = lastSeen[pkg]
        if (!pip && (seen == null || SystemClock.elapsedRealtime() - seen > SAME_VISIT_MS)) return gate.pause(pkg, spentMs)
        Log.i(HIT, "timer start: $pkg")
        current = pkg
        showPill()
        lastTick = SystemClock.elapsedRealtime()
        handler.post(tick)
    }

    // Avval bosh ekran, keyin PiP yopiladi, oxirida maqsad oynasi: oyna PiP'ni tizim ro'yxatidan to'sib qo'yadi.
    private fun closeApp(pkg: String, pip: Boolean) {
        Log.i(HIT, "limit tugadi: $pkg pip=$pip")
        stopTimer()
        closing = true
        if (!pip) performGlobalAction(GLOBAL_ACTION_HOME)
        dismissPip(pkg, tries = 5) {
            closing = false
            // PiP'da odam boshqa ilovada ishlayapti, uni oyna bilan to'smaymiz.
            if (pip) Toast.makeText(this, "${appLabel(pkg)}: bugungi vaqt tugadi", Toast.LENGTH_SHORT).show()
            else gate.open(pkg, spentMs)
        }
    }

    // PiP HOME'dan keyin kechikib chiqadi, shuning uchun 1,5 soniya kutib tekshiriladi.
    private fun dismissPip(pkg: String, tries: Int, done: () -> Unit) {
        val root = pipRoots().firstOrNull { it.packageName?.toString() == pkg }
        val dismissed = root?.performAction(AccessibilityNodeInfo.ACTION_DISMISS) == true
        if (root != null) Log.i(HIT, "PiP yopish: $pkg $dismissed")
        if (dismissed || tries == 0) done()
        else handler.postDelayed({ dismissPip(pkg, tries - 1, done) }, 300)
    }

    // Oynada "kirish" tanlandi. Passiv videoda event kelmasligi mumkin, shuning uchun taymer shu yerdan boshlanadi.
    private fun enter(pkg: String) {
        lastSeen[pkg] = SystemClock.elapsedRealtime()
        handler.postDelayed({
            if (!gate.isOpen && !closing && rootInActiveWindow?.packageName?.toString() == pkg) startTimer(pkg, pip = false)
        }, 500)
    }

    private fun stopTimer() {
        current?.let { lastSeen[it] = SystemClock.elapsedRealtime() }
        handler.removeCallbacks(tick)
        flush()
        current = null
        removePill()
    }

    private fun loadDay(pkg: String) {
        day = today()
        spentMs = store.spentMs(day, pkg)
        hasExtra = store.extraPkg(day) == pkg
    }

    private fun flush() {
        val pkg = current ?: return
        if (unsavedMs > 0) store.addUsage(day, pkg, unsavedMs)
        unsavedMs = 0
    }

    private fun left(pkg: String) = leftSec(spentMs, limits[pkg] ?: DEFAULT_LIMIT_MIN, hasExtra)

    private fun render(pkg: String) {
        pill?.text = clock(left(pkg))
        pill?.setTextColor(if (left(pkg) < 60) AMBER else Color.WHITE)
    }

    private fun removePill() {
        pill?.let { wm.removeView(it) }
        pill = null
    }

    // Qora pill old kamera teshigidan boshlanadi, matn teshikdan o'ngda. Teshik bo'lmasa: tepada markazda.
    private fun showPill() {
        if (pillFailed) return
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
        if (pill != null) { removePill(); showPill(); current?.let(::render) }
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        apps.prefs.unregisterOnSharedPreferenceChangeListener(onAppsChanged)
        stopTimer()
        handler.removeCallbacksAndMessages(null)
        gate.close()
        super.onDestroy()
    }
}

fun today(): String = LocalDate.now().toString()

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

// Matn va description (ismlar, DM) yozilmaydi: faqat class va id.
private fun dump(n: AccessibilityNodeInfo, depth: Int) {
    if (depth > 30) return
    val cls = n.className?.toString()?.substringAfterLast('.')
    val sel = if (n.isSelected) " [selected]" else ""
    Log.d(DUMP, "${"  ".repeat(depth)}$cls id=${n.viewIdResourceName}$sel")
    for (i in 0 until n.childCount) n.getChild(i)?.let { dump(it, depth + 1) }
}
