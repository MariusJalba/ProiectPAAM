package com.example.demo2

import android.Manifest
import  android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.core.content.ContextCompat

object BackgroundRecorder{
    fun recordOne(
        context: Context,
        seconds: Int = 4,
        sampleRate: Int = 16000
    ):FloatArray?{
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if(!granted) return null

        val channelConfig = AudioFormat.CHANNEL_IN_MONO
        val audioFormat = AudioFormat.ENCODING_PCM_16BIT
        val minBufferSize = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat)
        if(minBufferSize <= 0) return null

        val recorder = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate,
            channelConfig,
            audioFormat,
            minBufferSize
        )
        if(recorder.state != AudioRecord.STATE_INITIALIZED){
            recorder.release()
            return null
        }

        val totalSamples = seconds * sampleRate
        val out = FloatArray(totalSamples)
        val buffer = ShortArray(minBufferSize / 2)
        recorder.startRecording()

        var written = 0
        while(written < totalSamples){
            val read = recorder.read(buffer, 0, minOf(buffer.size, totalSamples - written))
            if(read > 0){
                for(i in 0 until read) out[written + i] = buffer[i] / 32768.0f
                written += read
            }else{
                break
            }
        }
        try{ recorder.stop() } catch (_: Exception){}
        recorder.release()
        return  if(written > sampleRate){
            if(written == out.size) out else out.copyOf(written)
        }else null
    }
}