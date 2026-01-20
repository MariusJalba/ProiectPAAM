package com.example.demo2

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import android.widget.TextView
import androidx.annotation.RequiresPermission
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat


class Record(private val activity: Activity, private val outputTextView: TextView? = null) {

    private var recorder: AudioRecord? = null
    private var isRecording = false
    private var recordingThread: Thread? = null

    private val sampleRate = 16000
    private val channelConfig = AudioFormat.CHANNEL_IN_MONO
    private val audioFormat = AudioFormat.ENCODING_PCM_16BIT

    private val minBufferSize = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat)

    private val floatSamples = mutableListOf<Float>()



    fun requestMicrophonePermission() {
        if (ContextCompat.checkSelfPermission(
                activity,
                Manifest.permission.RECORD_AUDIO
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                activity,
                arrayOf(Manifest.permission.RECORD_AUDIO),
                101
            )
        }
    }

    @RequiresPermission(Manifest.permission.RECORD_AUDIO)
    fun startRecording(context: Context, onRecordingFinished: (FloatArray) -> Unit) {
        if (ContextCompat.checkSelfPermission(
                activity,
                Manifest.permission.RECORD_AUDIO
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            Log.e("Record", "Microphone permission not granted")
            return
        }

        if (minBufferSize == AudioRecord.ERROR || minBufferSize == AudioRecord.ERROR_BAD_VALUE) {
            Log.e("Record", "Invalid buffer size from getMinBufferSize()")
            return
        }

        try {
            recorder = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                channelConfig,
                audioFormat,
                minBufferSize
            )
        } catch (e: Exception) {
            Log.e("Record", "Failed to create AudioRecord", e)
            return
        }

        if (recorder?.state != AudioRecord.STATE_INITIALIZED) {
            Log.e("Record", "AudioRecord init failed!")
            return
        }

        floatSamples.clear()
        isRecording = true

        recorder?.startRecording()
        Log.d("Record", "Recording started (bufferSize=$minBufferSize)")

        recordingThread = Thread {
            val buffer = ShortArray(minBufferSize / 2)
            try {
                while (isRecording && recorder != null) {
                    val read = recorder!!.read(buffer, 0, buffer.size)
                    if (read > 0) {
                        synchronized(floatSamples) {
                            for (i in 0 until read) {
                                floatSamples.add(buffer[i] / 32768.0f)
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("Record", "Recording thread crashed", e)
            } finally {
                stopRecordingInternal()
                val pcmFloatArray = synchronized(floatSamples) {
                    floatSamples.toFloatArray()
                }
                onRecordingFinished(pcmFloatArray)
                Log.d("Recorder:","PCM created")
            }
        }
        recordingThread?.start()
    }

    fun stopRecording(onStopped: (FloatArray) -> Unit ={}) {
        isRecording = false
        Thread{
            recordingThread?.join()
            recordingThread = null

            val copy: List<Float>
            synchronized(floatSamples){
                copy = floatSamples.toList()
            }
            onStopped(copy.toFloatArray())
        }.start()
    }

    private fun stopRecordingInternal() {
        try {
            recorder?.stop()
        } catch (e: Exception) {
            Log.e("Record", "Error stopping recorder", e)
        }
        recorder?.release()
        recorder = null
    }
}
