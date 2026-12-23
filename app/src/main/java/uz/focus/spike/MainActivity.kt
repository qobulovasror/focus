package uz.focus.spike

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import android.widget.Button

class MainActivity : Activity() {
    private lateinit var button: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        button = Button(this).apply {
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        }
        setContentView(button)
    }

    // Ro'yxatda faqat tizim haqiqatan ulagan servislar bo'ladi ("crashed" holati bu yerda ko'rinmaydi).
    override fun onResume() {
        super.onResume()
        val running = getSystemService(AccessibilityManager::class.java)
            .getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .any { it.resolveInfo.serviceInfo.packageName == packageName }
        button.text = if (running) "✅ Focus Spike ishlayapti\n\nInstagram yoki YouTube'ni oching"
        else "❌ Servis ishlamayapti\n\nBosing → Focus Spike → o'chirib, qayta yoqing"
    }
}
