package uz.focus.spike

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Gravity
import android.view.KeyEvent
import android.view.WindowManager
import android.view.WindowManager.LayoutParams as LP
import android.widget.LinearLayout
import android.widget.ScrollView

private class Purpose(val key: String, val label: String, val earnsExtra: Boolean = true)

private val PURPOSES = listOf(
    Purpose("message", "Xabar yozish yoki javob berish"),
    Purpose("search", "Aniq bir narsani topish"),
    Purpose("work", "Ish yoki o'qish"),
    Purpose("bored", "Shunchaki zerikdim", earnsExtra = false),
)

// Kirishdagi pauza va limit tugagandagi maqsad oynasi. Klaviatura overlay ostida qolishi mumkin, shuning uchun javob tugma bilan.
class Gate(private val service: AccessibilityService, private val store: Store, private val onEnter: (String) -> Unit) {
    private val wm = service.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val handler = Handler(Looper.getMainLooper())
    private var view: ScrollView? = null
    val isOpen get() = view != null

    fun open(pkg: String, spentMs: Long) {
        show(::close) { ask(pkg, service.appLabel(pkg), spentMs) }
    }

    // Oyna chiqmasa ilova to'silmaydi, vaqt baribir sanaladi.
    fun pause(pkg: String, spentMs: Long) {
        var leaving = false
        val leave = {
            if (!leaving) {
                leaving = true
                store.addEvent(today(), pkg, Store.LEFT)
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
                // Ilova ekrandan ketguncha oyna turadi, aks holda pauza qayta chiqadi.
                handler.postDelayed(::close, 700)
            }
        }
        if (show(leave) { breathe(pkg, spentMs, leave) }) store.addEvent(today(), pkg, Store.PAUSE)
        else onEnter(pkg)
    }

    // onLeave: "orqaga" bosilganda yoki 60 soniya javob bo'lmaganda.
    private fun show(onLeave: () -> Unit, fill: LinearLayout.() -> Unit): Boolean {
        if (isOpen) return true
        val box = LinearLayout(service).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(28), dp(48), dp(28), dp(48))
        }
        val root = object : ScrollView(service) {
            override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                if (event.keyCode != KeyEvent.KEYCODE_BACK) return super.dispatchKeyEvent(event)
                if (event.action == KeyEvent.ACTION_UP) onLeave()
                return true
            }
        }.apply {
            setBackgroundColor(Color.BLACK)
            isFillViewport = true
            addView(box)
        }
        val lp = LP(LP.MATCH_PARENT, LP.MATCH_PARENT, LP.TYPE_ACCESSIBILITY_OVERLAY, LP.FLAG_LAYOUT_IN_SCREEN, PixelFormat.OPAQUE)
        return try {
            wm.addView(root, lp)
            view = root
            // Kiruvchi qo'ng'iroq va boshqa oynalarni cheksiz to'sib qolmasin.
            handler.postDelayed(onLeave, 60_000)
            box.fill()
            true
        } catch (e: Exception) {
            Log.e("FocusHit", "oyna chiqmadi", e)
            false
        }
    }

    fun close() {
        handler.removeCallbacksAndMessages(null)
        view?.let { wm.removeView(it) }
        view = null
    }

    private fun LinearLayout.breathe(pkg: String, spentMs: Long, leave: () -> Unit) {
        text("To'xta. Nafas ol.", 30f, Color.WHITE)
        text("Bugun ${service.appLabel(pkg)} umringdan ${duration(spentMs)} oldi.", 18f, Color.GRAY)
        text("Hozir rostdan kerakmi?", 22f, Color.WHITE)
        button("Yo'q, chiqaman", leave)
        val enter = button("") { close(); onEnter(pkg) }
        enter.isEnabled = false
        fun count(sec: Int) {
            enter.text = if (sec > 0) "Kirish ($sec)" else "Kirish"
            if (sec > 0) handler.postDelayed({ count(sec - 1) }, 1000) else enter.isEnabled = true
        }
        count(PAUSE_SEC)
    }

    private fun LinearLayout.ask(pkg: String, name: String, spentMs: Long) {
        text("Vaqting tugadi", 30f, RED)
        text("Bugun $name umringdan ${duration(spentMs)} oldi.", 18f, Color.WHITE)
        text("Yana nega kiryapsan?", 22f, Color.WHITE)
        for (p in PURPOSES) button(p.label) {
            store.addEvent(today(), pkg, Store.WHY + p.key)
            removeAllViews()
            answer(pkg, name, p)
        }
        button("Kirmayman") { close() }
    }

    private fun LinearLayout.answer(pkg: String, name: String, purpose: Purpose) {
        val canExtend = purpose.earnsExtra && store.extraPkg(today()) == null
        text(purpose.label, 18f, Color.GRAY)
        text(
            when {
                canExtend -> "$EXTRA_MIN daqiqa bor. Bugun boshqa berilmaydi."
                purpose.earnsExtra -> "Bugungi qo'shimcha vaqt ishlatilgan. $name ertaga ochiladi."
                else -> "Zerikish o'tadi, ketgan vaqt qaytmaydi. $name ertaga ochiladi."
            },
            22f, Color.WHITE,
        )
        if (canExtend) button("$EXTRA_MIN daqiqaga ochish") {
            store.addEvent(today(), pkg, Store.EXTRA)
            close()
            onEnter(pkg) // hozirgina maqsad so'raldi, pauza kerak emas
            service.packageManager.getLaunchIntentForPackage(pkg)?.let(service::startActivity)
        }
        button("Yopish") { close() }
    }

    private fun dp(v: Int) = service.dp(v)
}

fun Context.dp(v: Int) = (v * resources.displayMetrics.density).toInt()

// Ilova o'chirilgan bo'lsa statistikada paket nomi ko'rinadi.
fun Context.appLabel(pkg: String): String =
    runCatching { packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg)
