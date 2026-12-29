package com.techgyan.silentguard

import android.annotation.SuppressLint
import android.app.*
import android.content.Context
import android.content.Intent
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.*
import androidx.core.app.NotificationCompat
import kotlin.math.sqrt

class VoiceMonitorService : Service() {

    private var isRunning = false
    private var monitorThread: Thread? = null

    private val CHANNEL_MONITOR = "silent_monitor_channel"
    private val CHANNEL_ALERT = "silent_alert_channel"

    // থ্রেশহোল্ড ও লিমিট (প্রয়োজনমতো পরিবর্তন করতে পারবেন)
    private val NOISE_THRESHOLD = 1800.0   // কথা বলার ন্যূনতম সাউন্ড লেভেল
    private val MAX_SPEAK_SECONDS = 30     // টানা ৩০ সেকেন্ড কথা বললে অ্যালার্ট
    private val SILENCE_RESET_SECONDS = 5  // ৫ সেকেন্ড চুপ থাকলে টাইমার ০ হবে

    override fun onCreate() {
        super.onCreate()
        createChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val ongoingNotification = NotificationCompat.Builder(this, CHANNEL_MONITOR)
            .setContentTitle("SilentGuard চালু আছে")
            .setContentText("টানা $MAX_SPEAK_SECONDS সেকেন্ড কথা বললে অ্যালার্ট দেবে")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setOngoing(true)
            .build()

        startForeground(1, ongoingNotification)

        if (!isRunning) {
            isRunning = true
            startAudioMonitoring()
        }
        return START_STICKY
    }

    @SuppressLint("MissingPermission")
    private fun startAudioMonitoring() {
        monitorThread = Thread {
            val sampleRate = 8000
            val bufferSize = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val recorder = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize
            )

            val buffer = ShortArray(bufferSize)
            recorder.startRecording()

            var speakingMs = 0L
            var silenceMs = 0L
            val loopDelay = 250L

            while (isRunning) {
                val read = recorder.read(buffer, 0, buffer.size)
                if (read > 0) {
                    var sum = 0.0
                    for (i in 0 until read) {
                        sum += buffer[i] * buffer[i]
                    }
                    val rms = sqrt(sum / read)

                    if (rms > NOISE_THRESHOLD) {
                        speakingMs += loopDelay
                        silenceMs = 0L
                    } else {
                        silenceMs += loopDelay
                        if (silenceMs >= SILENCE_RESET_SECONDS * 1000L) {
                            speakingMs = 0L
                        }
                    }

                    if (speakingMs >= MAX_SPEAK_SECONDS * 1000L) {
                        triggerAlert()
                        speakingMs = 0L
                        silenceMs = 0L
                    }
                }
                try {
                    Thread.sleep(loopDelay)
                } catch (_: InterruptedException) {
                    break
                }
            }

            try {
                recorder.stop()
                recorder.release()
            } catch (_: Exception) {}
        }
        monitorThread?.start()
    }

    private fun triggerAlert() {
        val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 300, 150, 300), -1))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(500)
        }

        val alertNotif = NotificationCompat.Builder(this, CHANNEL_ALERT)
            .setContentTitle("একটু চুপ থাকুন!")
            .setContentText("আপনি টানা $MAX_SPEAK_SECONDS সেকেন্ড কথা বলেছেন।")
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(2, alertNotif)
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_MONITOR, "Monitoring Status", NotificationManager.IMPORTANCE_LOW)
            )
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ALERT, "Talk Alerts", NotificationManager.IMPORTANCE_HIGH)
            )
        }
    }

    override fun onDestroy() {
        isRunning = false
        monitorThread?.interrupt()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
