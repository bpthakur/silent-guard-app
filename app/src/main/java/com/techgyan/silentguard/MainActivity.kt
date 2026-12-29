package com.techgyan.silentguard

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(64, 128, 64, 64)
        }

        val title = TextView(this).apply {
            text = "SilentGuard\nবেশি কথা বললেই অ্যালার্ট দেবে"
            textSize = 22f
            setPadding(0, 0, 0, 64)
        }

        val startBtn = Button(this).apply {
            text = "Start Monitoring"
            setOnClickListener {
                if (hasPermissions()) {
                    val intent = Intent(this@MainActivity, VoiceMonitorService::class.java)
                    ContextCompat.startForegroundService(this@MainActivity, intent)
                    Toast.makeText(this@MainActivity, "মনিটরিং চালু হয়েছে", Toast.LENGTH_SHORT).show()
                } else {
                    requestNeededPermissions()
                }
            }
        }

        val stopBtn = Button(this).apply {
            text = "Stop Monitoring"
            setOnClickListener {
                stopService(Intent(this@MainActivity, VoiceMonitorService::class.java))
                Toast.makeText(this@MainActivity, "মনিটরিং বন্ধ হয়েছে", Toast.LENGTH_SHORT).show()
            }
        }

        layout.addView(title)
        layout.addView(startBtn)
        layout.addView(stopBtn)
        setContentView(layout)
    }

    private fun hasPermissions(): Boolean {
        val micOk = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        val notifOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else true
        return micOk && notifOk
    }

    private fun requestNeededPermissions() {
        val perms = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        ActivityCompat.requestPermissions(this, perms.toTypedArray(), 101)
    }
}
