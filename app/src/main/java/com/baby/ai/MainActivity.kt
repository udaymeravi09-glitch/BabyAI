package com.baby.ai

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {

    private val perms = arrayOf(
        Manifest.permission.RECORD_AUDIO,
        Manifest.permission.ANSWER_PHONE_CALLS,
        Manifest.permission.READ_PHONE_STATE,
        Manifest.permission.POST_NOTIFICATIONS
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(48, 48, 48, 48)
        }
        val title = TextView(this).apply {
            text = "💕 Baby AI"
            textSize = 32f
            gravity = Gravity.CENTER
        }
        val info = TextView(this).apply {
            text = "Step 1: Permissions do\nStep 2: Overlay permission do\nStep 3: Baby Chalu Karo\n\nPhir bolo: \"Baby YouTube kholo\""
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(0, 32, 0, 32)
        }
        val b1 = Button(this).apply {
            text = "1) Permissions Do"
            setOnClickListener { requestPermissions(perms, 1) }
        }
        val b2 = Button(this).apply {
            text = "2) Overlay Permission (apps kholne ke liye)"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")))
            }
        }
        val b3 = Button(this).apply {
            text = "3) Baby Chalu Karo"
            setOnClickListener {
                if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(perms, 1); return@setOnClickListener
                }
                val i = Intent(this@MainActivity, BabyService::class.java)
                if (Build.VERSION.SDK_INT >= 26) startForegroundService(i) else startService(i)
            }
        }
        val b4 = Button(this).apply {
            text = "Baby Band Karo"
            setOnClickListener { stopService(Intent(this@MainActivity, BabyService::class.java)) }
        }
        listOf(title, info, b1, b2, b3, b4).forEach { root.addView(it) }
        setContentView(root)
    }
}
