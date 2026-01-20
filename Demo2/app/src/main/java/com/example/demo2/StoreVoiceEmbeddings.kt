package com.example.demo2
import android.content.Context
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.math.max
import kotlin.math.sqrt

class StoreVoiceEmbeddings(private val context: Context, private val fileName: String) {
    private val tag = "StoreVoiceEmbedding"
    private val file:File
        get() = File(context.filesDir, fileName)
    fun load():MutableMap<String,FloatArray>{
        val map = mutableMapOf<String,FloatArray>()
        if (!file.exists()) return map
        return try{
            val json = JSONObject(file.readText(Charsets.UTF_8))
            val embeddingsObj = json.optJSONObject("embeddings") ?: JSONObject()
            val keys = embeddingsObj.keys()
            while(keys.hasNext()){
                val key = keys.next()
                val arr = embeddingsObj.optJSONArray(key) ?: continue
                val emb = FloatArray(arr.length())
                for(i in 0 until arr.length()){
                    emb[i] = arr.optDouble(i, 0.0).toFloat()
                }
                map[key] = emb
            }
            map
        }catch (e:Exception){
            Log.e(tag, "Failed to load embeddings JSON, returning empty",e)
            mutableMapOf()
        }
    }
    fun save(map: Map<String,FloatArray>){
        try{
            val embeddingsObj = JSONObject()
            for((k, v) in map){
                val arr = JSONArray()
                for(x in v) arr.put(x.toDouble())
                embeddingsObj.put(k, arr)
            }
            val root = JSONObject()
            root.put("version",1)
            root.put("embeddings", embeddingsObj)
            file.writeText(root.toString(2), Charsets.UTF_8)
        }catch (e:Exception){
            Log.e(tag, "Failed to save embeddings JSON",e)
        }
    }
    fun identify(embedding:FloatArray, threshold: Float = 0.75f):String?{
        val map = load()
        var bestId: String? = null
        var bestSim = -1f
        for((id, ref) in map){
            if(ref.size != embedding.size) continue
            val sim = cosineSimilarity(embedding, ref)
            if(sim > bestSim){
                bestSim = sim
                bestId = id
            }
        }
        return  if(bestId != null && bestSim >= threshold) bestId else null
    }
    fun suggestNextId(prefix:String = "spearker_"):String{
        val map = load()
        var maxN = 0
        for(id in map.keys){
            if(!id.startsWith(prefix)) continue
            val n = id.removePrefix(prefix).toIntOrNull() ?: continue
            if(n > maxN) maxN = n
        }
        return prefix + (maxN + 1)
    }
    fun addSpeaker(speakerId: String, embedding: FloatArray){
        val  map = load()
        map[speakerId] = embedding.copyOf()
        save(map)
    }
    private fun cosineSimilarity(a: FloatArray, b:FloatArray): Float{
        var dot = 0f
        var na = 0f
        var nb = 0f
        for(i in a.indices){
            val x = a[i]
            val y = b[i]
            dot += x * y
            na += x * y
            nb += y * y
        }
        val denom = sqrt(na) * sqrt(nb)
        return if( denom == 0f) -1f else dot / denom
    }
}