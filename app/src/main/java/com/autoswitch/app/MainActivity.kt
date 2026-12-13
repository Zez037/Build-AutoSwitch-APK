package com.autoswitch.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val p = getSharedPreferences("autoswitch", MODE_PRIVATE)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 48, 36, 36)
        }
        layout.addView(TextView(this).apply {
            text = "AutoSwitch\n\nYouTube → ByeDPI\nTelegram → Happ\n\nДля работы включи службу специальных возможностей."
            textSize = 20f
        })
        layout.addView(Button(this).apply {
            text = "Открыть настройки специальных возможностей"
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        })
        layout.addView(Button(this).apply {
            text = if (p.getBoolean("enabled", true)) "Автоматизация: ВКЛ" else "Автоматизация: ВЫКЛ"
            setOnClickListener {
                val next = !p.getBoolean("enabled", true)
                p.edit().putBoolean("enabled", next).apply()
                text = if (next) "Автоматизация: ВКЛ" else "Автоматизация: ВЫКЛ"
            }
        })
        layout.addView(TextView(this).apply {
            text = "\nПримечание: Android может показывать системное подтверждение VPN. Работа на конкретных версиях ByeDPI/Happ требует проверки."
            textSize = 14f
        })
        setContentView(layout)
    }
}
