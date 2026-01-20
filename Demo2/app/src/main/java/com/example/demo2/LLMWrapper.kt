package com.example.demo2

import android.llama.cpp.LLamaAndroid
import android.content.Context
import android.util.Log
import kotlinx.coroutines.*
import Utils

class LLMWrapper(
    private val llamaAndroid: LLamaAndroid = LLamaAndroid.instance()
) {
    private val utils = Utils()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile
    private var isModelLoaded = false

    interface MessageHandler {
        fun h(msg: String)
    }

    private suspend fun loadModelIfNeeded(assetName: String, context: Context) {
        if (isModelLoaded) {
            Log.d("LLM", "Model already loaded, skipping")
            return
        }

        val llamaModelFile = withContext(Dispatchers.IO) {
            utils.copyModelFile(context, assetName)
        }

        Log.d("LLM", "Preparing LLaMA model: ${llamaModelFile.absolutePath}, size=${llamaModelFile.length()} bytes")

        withContext(Dispatchers.IO) {
            llamaAndroid.load(llamaModelFile.absolutePath)
        }

        isModelLoaded = true
        Log.d("LLM", "Model loaded successfully")
    }

    fun unloadModel() {
        scope.launch {
            try {
                llamaAndroid.unload()
                isModelLoaded = false
                Log.d("LLM", "Model unloaded")
            } catch (e: Exception) {
                Log.e("LLM", "Error unloading model", e)
            }
        }
    }

    fun send(msg: String, mh: MessageHandler) {
        GlobalScope.launch {
            try {
                val builder = StringBuilder()
                llamaAndroid.send(msg).collect { token->
                    builder.append(token)
                }
                mh.h(builder.toString())
            } catch (e: Exception) {
                Log.e("LLM", "Error sending to LLaMA", e)
            }
        }
    }

    suspend fun runLlama(transcriptionResult: String, context: Context): String {
        if (transcriptionResult.isBlank()) return ""

        return withContext(Dispatchers.IO){
            try {
                loadModelIfNeeded("llama-3.2-1b-instruct-q8_0.gguf", context)
                val builder = StringBuilder()
                llamaAndroid.send(transcriptionResult).collect { token->
                    builder.append(token)
                }
                builder.toString()
            } catch (e: Exception) {
                Log.e("LLM", "Llama processing failed", e)
                ""
            }
        }
    }
    fun close() {
        scope.cancel()
    }
}
