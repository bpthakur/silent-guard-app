package com.techgyan.silentguard

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var statusText: TextView
    private lateinit var timerText: TextView
    private lateinit var rmsText: TextView

    private val uiUpdater = object : Runnable {
        override fun run() {
            if (VoiceMonitorService.isServiceRunning) {
                statusText.text = "Status: CHALU ACHE"
                timerText.text = "Kotha bolchen: ${VoiceMonitorService.speakingSeconds}s / ${VoiceMonitorService.maxSpeakSeconds}s"
                rmsText.text = "Live Sound (RMS): ${VoiceMonitorService.currentRms} (Threshold: ${VoiceMonitorService.noiseThreshold.toInt()})"
            } else {
                statusText.text = "Status: BONDHO"
                timerText.text = "Kotha bolchen: 0s / ${VoiceMonitorService.maxSpeakSeconds}s"
                rmsText.text = "Live Sound (RMS): 0 (Threshold: ${VoiceMonitorService.noiseThreshold.toInt()})"
            }
            handler.postDelayed(this, 300)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(64, 96, 64, 64)
        }

        val title = TextView(this).apply {
            text = "SilentGuard"
            textSize = 26f
            setPadding(0, 0, 0, 24)
        }

        statusText = TextView(this).apply { textSize = 18f }
        timerText = TextView(this).apply {
            textSize = 22f
            setPadding(0, 16, 0, 8)
        }
        rmsText = TextView(this).apply {
            textSize = 18f
            setPadding(0, 0, 0, 48)
        }

        // Alert Seconds Slider (10s - 120s)
        val secLabel = TextView(this).apply {
            text = "Alert Limit: ${VoiceMonitorService.maxSpeakSeconds} sec"
            textSize = 16f
        }
        val secSeek = SeekBar(this).apply {
            max = 110
            progress = VoiceMonitorService.maxSpeakSeconds - 10
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                    val sec = p + 10
                    VoiceMonitorService.maxSpeakSeconds = sec
                    secLabel.text = "Alert Limit: $sec sec"
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        }

        // Sound Threshold Slider (200 - 4000)
        val threshLabel = TextView(this).apply {
            text = "Sound Threshold: ${VoiceMonitorService.noiseThreshold.toInt()}"
            textSize = 16f
            setPadding(0, 32, 0, 0)
        }
        val threshSeek = SeekBar(this).apply {
            max = 3800
            progress = (VoiceMonitorService.noiseThreshold - 200).toInt()
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                    val valRms = p + 200
                    VoiceMonitorService.noiseThreshold = valRms.toDouble()
                    threshLabel.text = "Sound Threshold: $valRms"
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        }

        val startBtn = Button(this).apply {
            text = "Start Monitoring"
            setOnClickListener {
                if (hasPermissions()) {
                    val intent = Intent(this@MainActivity, VoiceMonitorService::class.java)
                    ContextCompat.startForegroundService(this@MainActivity, intent)
                    Toast.makeText(this@MainActivity, "Monitoring chalu hoyeche", Toast.LENGTH_SHORT).show()
                } else {
                    requestNeededPermissions()
                }
            }
        }

        val stopBtn = Button(this).apply {
            text = "Stop Monitoring"
            setOnClickListener {
                stopService(Intent(this@MainActivity, VoiceMonitorService::class.java))
                Toast.makeText(this@MainActivity, "Monitoring bondho hoyeche", Toast.LENGTH_SHORT).show()
            }
        }

        layout.addView(title)
        layout.addView(statusText)
        layout.addView(timerText)
        layout.addView(rmsText)
        layout.addView(secLabel)
        layout.addView(secSeek)
        layout.addView(threshLabel)
        layout.addView(threshSeek)
        layout.addView(startBtn)
        layout.addView(stopBtn)
        setContentView(layout)
    }

    override fun onResume() {
        super.onResume()
        handler.post(uiUpdater)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(uiUpdater)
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
