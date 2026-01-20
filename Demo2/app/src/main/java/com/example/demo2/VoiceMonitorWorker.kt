package com.example.demo2
import android.content.Context
import android.content.Intent
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.core.content.ContextCompat

class VoiceMonitorWorker(
    appContext: Context,
    params: WorkerParameters,

    ): Worker(appContext, params){
    override fun doWork(): Result{
        val i = Intent(applicationContext, VoiceMonitorService::class.java)
        ContextCompat.startForegroundService(applicationContext, i)
        return Result.success()
    }
}