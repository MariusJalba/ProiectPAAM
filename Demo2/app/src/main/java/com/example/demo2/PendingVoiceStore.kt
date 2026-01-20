package com.example.demo2

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
class PendingVoiceStore(private val context: Context) {
    private val file : File get() = File(context.filesDir, "pending_voice_embedding.json")
    fun save(embedding: FloatArray){
        var arr = JSONArray()
        for (v in embedding) arr.put(v.toDouble())
        val root = JSONObject()
        root.put("ts",System.currentTimeMillis())
        root.put("embedding", arr)
        file.writeText(root.toString(2), Charsets.UTF_8)
    }
    fun load(): FloatArray? {
        if(!file.exists()) return null
        val root = JSONObject(file.readText(Charsets.UTF_8))
        val arr = root.optJSONArray("embedding") ?: return null
        val emb = FloatArray(arr.length())
        for(i in 0 until arr.length()) emb[i] = arr.optDouble(i, 0.0).toFloat()
        return emb
    }
    fun clear(){
        if(!file.exists()) file.delete()
    }
    fun exists(): Boolean = file.exists()
}