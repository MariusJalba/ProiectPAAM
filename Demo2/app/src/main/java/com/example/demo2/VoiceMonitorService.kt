package com.example.demo2

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.speech.tts.Voice
import androidx.core.app.NotificationCompat

class VoiceMonitorService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(1001, buildForegroundNotification())

        Thread {
            try {
                val embeddingsStore = StoreVoiceEmbeddings(this, "voice_embeddings.json")
                val voiceRecognizer = VoiceRecognizer(this)
                val pendingsStore = PendingVoiceStore(this)

                val pcm = BackgroundRecorder.recordOne(this, seconds = 3) ?: run {
                    stopSelf()
                    return@Thread
                }

                val embedding = voiceRecognizer.embed(pcm)
                val knownId = embeddingsStore.identify(embedding, threshold = 0.75f)
                if (knownId == null) {
                    pendingsStore.save(embedding)
                    showEnrollNotification()
                }
            }catch (_:Exception){

            }finally {
                stopSelf()
            }
        }.start()
        return START_NOT_STICKY
    }

    private fun ensureChannel(id: String, name:String){
        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
        {
            val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            val existing = nm.getNotificationChannel(id)
            if(existing == null){
                nm.createNotificationChannel(
                    NotificationChannel(id, name, NotificationManager.IMPORTANCE_DEFAULT)
                )
            }
        }
    }

    private fun buildForegroundNotification(): Notification{
        ensureChannel("voice_monitor_fg", "Voice monitor")

        return NotificationCompat.Builder(this, "voice_monitor_fg")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("Voice monitor")
            .setContentText("Checking for unknown speaker")
            .setOngoing(true)
            .build()
    }
    private fun showEnrollNotification(){
        ensureChannel("voice_enroll", "Voice enroll")

        val openIntent = Intent(this, MainActivity::class.java).apply {
            action = "ACTION_ENROLL_VOICE"
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            this,
            2001,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0)
        )
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager

        val notif = NotificationCompat.Builder(this, "voice_enroll")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle(("New voice detected"))
            .setContentText("Do you want to register the new voice?")
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        nm.notify(2002, notif)
    }
}