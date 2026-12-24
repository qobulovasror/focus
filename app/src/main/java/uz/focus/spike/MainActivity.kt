package uz.focus.spike

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.telecom.TelecomManager
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.concurrent.thread

private val LIMIT_CHOICES = listOf(5, 10, 15, 20, 30, 45, 60, 90, 120)

class MainActivity : Activity() {
    private val apps by lazy { Apps(this) }
    private val store by lazy { Store.get(this) }
    private lateinit var box: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(32))
        }
        setContentView(ScrollView(this).apply {
            setBackgroundColor(Color.BLACK)
            fitsSystemWindows = true
            addView(box)
        })
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    private fun render() {
        box.removeAllViews()
        showStatus()
        showStats()
        showApps()
    }

    private fun showStatus() {
        val running = serviceRunning()
        val unrestricted = batteryUnrestricted()
        if (!unrestricted) {
            box.text("Batareya cheklovi yoqilgan. Telefon nazoratni muzlatib qo'yadi.", 18f, RED)
            box.button("Batareya cheklovini olib tashlash") {
                startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
            }
        }
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            box.text("Nazorat to'xtab qolsa, xabar bera olmayman.", 16f, Color.GRAY)
            box.button("Bildirishnomaga ruxsat berish") { requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1) }
        }
        if (running) {
            if (unrestricted) box.text("Nazorat yoqilgan", 14f, Color.GRAY)
            return
        }
        box.text("Nazorat ishlamayapti. Vaqt sanalmaydi.", 18f, RED)
        box.button("Nazoratni yoqish") { explainAccess() }
    }

    // Google Play talabi: ruxsatdan oldin nima o'qilishi va nima uchunligi aytiladi, rozilik so'raladi.
    private fun explainAccess() {
        AlertDialog.Builder(this)
            .setTitle("Accessibility ruxsati nima uchun kerak")
            .setMessage(R.string.a11y_disclosure)
            .setPositiveButton("Roziman, sozlamani ochish") { _, _ -> startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
            .setNegativeButton("Rozi emasman", null)
            .show()
    }

    private fun showStats() {
        val now = LocalDate.now()
        val today = store.byApp(now.toString())
        box.text("BUGUN YO'QOTDING", 14f, Color.GRAY)
        box.text(duration(today.values.sum()), 44f, RED)
        for ((pkg, ms) in today) box.text("${appLabel(pkg)}: ${duration(ms)}", 16f, Color.WHITE)

        val first = store.firstDay() ?: return
        val total = store.byApp(first)
        val days = ChronoUnit.DAYS.between(LocalDate.parse(first), now) + 1
        val cost = LifeCost(total.values.sum(), days)

        box.text("Oxirgi 7 kun", 20f, Color.WHITE)
        val week = store.byDay(now.minusDays(6).toString())
        val max = maxOf(week.values.maxOrNull() ?: 0, 1)
        for (i in 6L downTo 0) {
            val day = now.minusDays(i)
            val ms = week[day.toString()] ?: 0
            box.text(String.format(Locale.ROOT, "%02d.%02d  %s", day.dayOfMonth, day.monthValue, duration(ms)), 14f, Color.GRAY)
            box.addView(View(this).apply { setBackgroundColor(RED) },
                LinearLayout.LayoutParams((ms * (resources.displayMetrics.widthPixels - dp(40)) / max).toInt(), dp(6)))
        }

        box.text("Umringdan ketgani", 20f, Color.WHITE)
        for ((pkg, ms) in total) box.text("${appLabel(pkg)}: ${duration(ms)}", 16f, Color.WHITE)
        box.text("$days kun ichida jami ${duration(cost.perDayMs * days)}, kuniga o'rtacha ${duration(cost.perDayMs)}.", 16f, Color.GRAY)
        box.text(cost.text, 22f, RED)
        box.text("Bu vaqt qaytmaydi.", 16f, Color.GRAY)
        box.text("Kirishdan oldin to'xtab, fikringdan qaytganing: ${store.countEvents(Store.PAUSE)} tadan ${store.countEvents(Store.LEFT)} marta", 16f, Color.GRAY)
        box.text("To'silgan Reels/Shorts: ${store.countEvents(Store.SHORT)} marta", 16f, Color.GRAY)
    }

    private fun showApps() {
        box.text("Kuzatilayotgan ilovalar", 20f, Color.WHITE)
        for ((pkg, limit) in apps.limits().toList().sortedBy { appLabel(it.first).lowercase() }) {
            val next = when (val n = apps.pending(pkg)) {
                null -> ""
                0 -> "\nErtadan kuzatilmaydi"
                else -> "\nErtadan $n daqiqa"
            }
            box.button("${appLabel(pkg)}: ${duration(store.spentMs(today(), pkg))} / $limit daqiqa$next") { editApp(pkg) }
        }
        box.text("Kamaytirish darhol, oshirish va olib tashlash ertadan kuchga kiradi.", 14f, Color.GRAY)
        box.button("+ Ilova qo'shish") { pickApp() }
    }

    private fun editApp(pkg: String) {
        AlertDialog.Builder(this)
            .setTitle("${appLabel(pkg)}: kunlik limit")
            .setItems(LIMIT_CHOICES.map { "$it daqiqa" }.toTypedArray()) { _, i -> apps.set(pkg, LIMIT_CHOICES[i]); render() }
            .apply { if (pkg in apps.limits()) setNeutralButton("Kuzatmaslik") { _, _ -> apps.remove(pkg); render() } }
            .setNegativeButton("Bekor", null)
            .show()
    }

    // Nomlarni o'qish sekin (2 soniyadan ko'p), shuning uchun fon oqimida.
    private fun pickApp() = thread {
        val hidden = apps.limits().keys + untouchable()
        val found = packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .map { it.activityInfo.packageName }.distinct()
            .filter { it !in hidden }
            .map { it to appLabel(it) }
            .sortedBy { it.second.lowercase() }
        runOnUiThread { if (!isFinishing && !isDestroyed) showPicker(found) }
    }

    private fun showPicker(found: List<Pair<String, String>>) {
        AlertDialog.Builder(this)
            .setTitle("Qaysi ilova vaqtingni oladi?")
            .setItems(found.map { it.second }.toTypedArray()) { _, i ->
                editApp(found[i].first)
            }
            .setNegativeButton("Bekor", null)
            .show()
    }

    // Bular yopilsa telefonni boshqarib yoki qo'ng'iroq qilib bo'lmay qoladi.
    private fun untouchable(): Set<String> = setOfNotNull(
        packageName,
        Intent(Settings.ACTION_SETTINGS).resolveActivity(packageManager)?.packageName,
        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).resolveActivity(packageManager)?.packageName,
        getSystemService(TelecomManager::class.java)?.defaultDialerPackage,
    )
}

fun LinearLayout.text(value: String, size: Float, color: Int) = addView(TextView(context).apply {
    text = value
    textSize = size
    setTextColor(color)
    setPadding(0, context.dp(8), 0, context.dp(8))
    gravity = this@text.gravity
})

fun LinearLayout.button(label: String, onClick: () -> Unit): Button = Button(context).apply {
    text = label
    isAllCaps = false
    setOnClickListener { onClick() }
    this@button.addView(this, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
}
