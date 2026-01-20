package com.example.demo2
import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit
object VoiceMonitorScheduler {
    fun schedule(context: Context){
        val req = PeriodicWorkRequestBuilder<VoiceMonitorWorker>(15, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "voice_monitor_periodic",
            ExistingPeriodicWorkPolicy.UPDATE,
            req
        )
    }
}