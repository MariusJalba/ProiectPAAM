package com.example.demo2
import Utils
import android.content.Context
import android.util.Log
import com.whispercpp.whisper.WhisperLib

class runWhisper(){
    val utils = Utils()

    fun transcribe(pcmFloatArray : FloatArray, context:Context) : String{
        var transcriptionResult = ""
        if (pcmFloatArray.isNotEmpty()) {
            var ctx: Long = 0
            try {
                val modelFile = utils.copyModelFile(context, "ggml-base.en.bin")
                Log.d("Whisper", "Model copied to: ${modelFile.absolutePath}, size=${modelFile.length()} bytes")

                if (!modelFile.exists()) {
                    Log.e("Whisper", "Model file not found after copy!")
                }

                ctx = WhisperLib.initContext(modelFile.absolutePath)
                Log.d("Whisper", "Whisper context initialized: $ctx")

                WhisperLib.fullTranscribe(ctx, 4, pcmFloatArray)

                val segmentCount = WhisperLib.getTextSegmentCount(ctx)
                transcriptionResult = buildString {
                    for (i in 0 until segmentCount) {
                        val text = WhisperLib.getTextSegment(ctx, i)
                        append(text)
                        append("\n")
                    }
                }
                Log.d("Transcription Result", transcriptionResult)
            } catch (e: Exception) {
                Log.e("Record", "Whisper processing failed", e)
            }finally{
                if (ctx != 0L){
                    WhisperLib.freeContext(ctx)
                    Log.d("Whisper","Context freed: $ctx")
                }
            }
        } else {
            Log.d("Record", "No audio to transcribe (pcmFloatArray is empty)")
        }
        return transcriptionResult
    }
}