package com.example.demo2
import android.content.Context
import android.speech.tts.TextToSpeech
import android.util.Log
import java.util.Locale
class ttsEngine(context: Context) {
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    init{
        tts = TextToSpeech(context){ status ->
            if(status == TextToSpeech.SUCCESS){
                val result = tts?.setLanguage(Locale.US)
                if(result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED){
                    Log.e("TTS","Language not supported")
                }else{
                    ttsReady = true

                }
            }else{
                Log.e("TTS","Initialization failed")
            }
        }
    }
    fun speak(text : String){
        if(ttsReady)
        {
            tts?.speak(text,TextToSpeech.QUEUE_FLUSH,null,null)
        }
    }
    fun shutdown(){
        tts?.stop()
        tts?.shutdown()
    }
}