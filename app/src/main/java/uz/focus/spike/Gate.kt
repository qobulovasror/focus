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
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

private class Purpose(val key: String, val label: String, val earnsExtra: Boolean = true)

private val PURPOSES = listOf(
    Purpose("message", "Xabar yozish yoki javob berish"),
    Purpose("search", "Aniq bir narsani topish"),
    Purpose("work", "Ish yoki o'qish"),
    Purpose("bored", "Shunchaki zerikdim", earnsExtra = false),
)

// Limit tugaganda chiqadigan oyna. Klaviatura overlay ostida qolishi mumkin, shuning uchun javob tugma bilan.
class Gate(private val service: AccessibilityService, private val store: Store) {
    private val wm = service.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val handler = Handler(Looper.getMainLooper())
    private val timeout = Runnable { close() }
    private var view: ScrollView? = null
    val isOpen get() = view != null

    fun open(pkg: String, spentMs: Long) {
        if (isOpen) return
        val name = service.appLabel(pkg)
        val box = LinearLayout(service).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(28), dp(48), dp(28), dp(48))
        }
        val root = object : ScrollView(service) {
            override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                if (event.keyCode != KeyEvent.KEYCODE_BACK) return super.dispatchKeyEvent(event)
                if (event.action == KeyEvent.ACTION_UP) close()
                return true
            }
        }.apply {
            setBackgroundColor(Color.BLACK)
            isFillViewport = true
            addView(box)
        }
        box.ask(pkg, name, spentMs)
        val lp = LP(LP.MATCH_PARENT, LP.MATCH_PARENT, LP.TYPE_ACCESSIBILITY_OVERLAY, LP.FLAG_LAYOUT_IN_SCREEN, PixelFormat.OPAQUE)
        try {
            wm.addView(root, lp)
            view = root
            // Kiruvchi qo'ng'iroq va boshqa oynalarni cheksiz to'sib qolmasin.
            handler.postDelayed(timeout, 60_000)
        } catch (e: Exception) {
            Log.e("FocusHit", "oyna chiqmadi", e)
        }
    }

    fun close() {
        handler.removeCallbacks(timeout)
        view?.let { wm.removeView(it) }
        view = null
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
            service.packageManager.getLaunchIntentForPackage(pkg)?.let(service::startActivity)
        }
        button("Yopish") { close() }
    }

    private fun LinearLayout.text(value: String, size: Float, color: Int) = addView(TextView(context).apply {
        text = value
        textSize = size
        setTextColor(color)
        gravity = Gravity.CENTER
        setPadding(0, dp(8), 0, dp(16))
    })

    private fun LinearLayout.button(label: String, onClick: () -> Unit) = addView(
        Button(context).apply {
            text = label
            isAllCaps = false
            setOnClickListener { onClick() }
        },
        LinearLayout.LayoutParams(LP.MATCH_PARENT, LP.WRAP_CONTENT),
    )

    private fun dp(v: Int) = service.dp(v)
}

fun Context.dp(v: Int) = (v * resources.displayMetrics.density).toInt()

// Ilova o'chirilgan bo'lsa statistikada paket nomi ko'rinadi.
fun Context.appLabel(pkg: String): String =
    runCatching { packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg)
