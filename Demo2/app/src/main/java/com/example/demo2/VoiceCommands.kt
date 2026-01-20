package com.example.demo2

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.AlarmClock
import android.location.Address
import android.location.Geocoder
import android.net.Uri
import android.util.Log
import androidx.annotation.RequiresPermission
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder

class VoiceCommands(private val context: Context) {

    private val geocoder = Geocoder(context, Locale.getDefault())
    private val notesManager = NotesManager(context)
    fun detectOperation(transcription: String): Pair<String, String?> {
        val lower = transcription.lowercase().trim()

        val mapKeyWords = listOf(
            "take me to",
            "navigate to",
            "go to",
            "directions to",
            "find",
            "show me",
            "search for",
            "where is",
            "locate",
            "how do i get to"
        )

        val browserKeyWords = listOf(
            "browse",
            "search on web",
            "search on the internet",
        )

        val addNotePatterns = listOf(
            "add a note",
            "take a note",
            "note that",
            "remember that"
        )

        val showNotesPattern = listOf(
            "show my notess",
            "read my notes",
            "list notes",
            "show notes"
            )

        for (pattern in mapKeyWords) {
            if (lower.contains(pattern)) {
                val location = lower.substringAfter(pattern).trim()
                if (location.isNotBlank()) {
                    return Pair("map", location)
                }
            }
        }

        for(pattern in browserKeyWords){
            if(lower.contains(pattern)){
                 val query = lower.substringAfter(pattern).trim()
                return Pair("browser", query)
            }
        }

        for(pattern in addNotePatterns){
            if(lower.contains(pattern)){
                val content = lower.substringAfter(pattern).trim()
                return if(content.isNotBlank()){
                    Pair("ADD_NOTE",content)
                }else{
                    Pair("ADD_NOTE",null)
                }
            }
        }
        for (pattern in showNotesPattern) {
            if (lower.contains(pattern)) {
                return Pair("LIST_NOTES", null)
            }
        }

        if (lower.contains("set an alarm") || lower.contains("wake me up")){
            val timeRegex = Regex("""(\d{1,2})(?:[:.](\d{2}))?\s*(am|pm)?""")
            val match = timeRegex.find(lower)

            match?.let {
                val hour = it.groupValues[1].toIntOrNull() ?: return Pair("null",null)
                val minute = it.groupValues[2].toIntOrNull() ?: 0
                val ampm = it.groupValues[3]

                val normalizedHour = when (ampm) {
                    "am" -> if (hour == 12) 0 else hour
                    "pm" -> if (hour != 12) hour + 12 else hour
                    else -> hour
                }

                val formattedTime = String.format("%02d:%02d", normalizedHour, minute)
                return Pair("alarm", formattedTime)
            }
        }

        if(lower.contains("set a timer")){
            val timeRegex = Regex("""(?:(\d+)\s*h(?:ours?)?)?\s*(?:(\d+)\s*m(?:in(?:ute)?s?)?)?\s*(?:(\d+)\s*s(?:ec(?:ond)?s?)?)?""")
            val match = timeRegex.find(lower)
            var hour = 0
            var minute = 0
            var seconds = 0
            seconds = 0
            match?.let{
                hour = it.groupValues[1].toIntOrNull() ?: return Pair("null",null)
                minute = it.groupValues[2].toIntOrNull() ?: 0
                seconds = it.groupValues[3].toIntOrNull() ?: 0
            }
            val formattedTime = String.format("%02d:%02d:%02d",hour,minute,seconds)
            return Pair("timer", formattedTime)
        }
        if (lower.contains("snooze alarm")){
            return Pair("snooze", null)
        }

        if (lower.contains("dismiss") && lower.contains("timer")){
            return Pair("dismiss", null)
        }
        Log.d("Lower text", lower)
        var match = Regex("send (?:a )?sms to (.+)").find(lower)
        if (match != null) {
            val name = match.groupValues[1].trim().trimEnd('.', '!', '?', ',')
            Log.d("Name:",name)
            return Pair("SMS", name)
        }
        match = Regex("call (.+)").find(lower)
        if(lower.contains("call")){
            val name = match?.groupValues?.get(1)?.trim()?.trimEnd('.', '!', '?', ',')
            return Pair("CALL", name)
        }
        if(lower.contains("show last note")){
            return Pair("LAST_NOTE",null)
        }
        if(lower.contains("clear notes")){
            return Pair("clear_notes", null)
        }
        if (lower.contains("dismiss alarm") ||
            lower.contains("stop alarm") ||
            lower.contains("turn off alarm")){
            return Pair("dismissAlarm", null)
            }
        return Pair("llama", lower)
    }

    private fun createAlarm(context: Context, message: String, time: String) {
        val parts = time.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: return
        val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0

        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_MESSAGE, message)
            putExtra(AlarmClock.EXTRA_HOUR, hour)
            putExtra(AlarmClock.EXTRA_MINUTES, minute)
            putExtra(AlarmClock.EXTRA_SKIP_UI, true)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }

        if (intent.resolveActivity(context.packageManager) != null) {
            context.startActivity(intent)
            Log.d("VoiceCommands", "Alarm created for $hour:$minute")
        } else {
            Log.e("VoiceCommands", "No alarm app available.")
        }
    }

    private fun createTimer(context: Context, message: String, time: String){
        val parts = time.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: return
        val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0
        val seconds = parts.getOrNull(2)?.toIntOrNull() ?: 0
        val total = hour * 3600 + minute * 60 + seconds
        if(total<=0){
            return
        }
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_MESSAGE,message)
            putExtra(AlarmClock.EXTRA_LENGTH,total)
            putExtra(AlarmClock.EXTRA_SKIP_UI,true)
        }
        context.startActivity(intent)
    }

    private fun checkAlarmPermission(context : Context): Boolean {
        val hasAlarmPermission = ContextCompat.checkSelfPermission(
            context,
            "com.android.alarm.permission.SET_ALARM"
        ) == PackageManager.PERMISSION_GRANTED
        return hasAlarmPermission
    }

    private fun snoozeAlarm(context: Context){
        val intent = Intent(AlarmClock.ACTION_SNOOZE_ALARM).apply {
            putExtra(AlarmClock.EXTRA_SKIP_UI,true)
        }
        if(intent.resolveActivity(context.packageManager) != null){
            context.startActivity(intent)
        }
    }

    @RequiresPermission(Manifest.permission.RECORD_AUDIO)
    private fun recordMessage(
        context: Context,
        record: Record,
        whisper: runWhisper,
        activity: Activity,
        onMessageReady: (String) -> Unit
    ) {
        record.startRecording(context) { fullPcm ->
            GlobalScope.launch(Dispatchers.IO) {
                val message = whisper.transcribe(fullPcm, context)
                withContext(Dispatchers.Main) {
                    onMessageReady(message)
                }
            }
        }
        GlobalScope.launch(Dispatchers.IO) {
            kotlinx.coroutines.delay(7000L)
            record.stopRecording {}
        }
    }

    @SuppressLint("QueryPermissionsNeeded")
    private fun dismissTimer(context: Context) {
        val intent = Intent(AlarmClock.ACTION_DISMISS_TIMER).apply {
            putExtra(AlarmClock.EXTRA_SKIP_UI, true)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }

        try {
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
            } else {
                Log.e("VoiceCommands", "ACTION_DISMISS_TIMER not supported")
            }
        } catch (e: Exception) {
            Log.e("VoiceCommands", "dismissTimer failed", e)
        }
    }

    fun searchOnBrowser(query: String, onResult: (String?) -> Unit){
        val client = OkHttpClient()
        CoroutineScope(Dispatchers.IO).launch {
            try{
                val encodedQuery = URLEncoder.encode(query, "UTF-8")
                val url = "https://api.duckduckgo.com/?q=$encodedQuery&format=json&no_redirect=1&no_html=1"
                val request = Request.Builder()
                    .url(url)
                    .build()
                val response = client.newCall(request).execute()
                val body = response.body?.string()

                val resultText : String? =

                    if (response.isSuccessful && body != null)
                    {
                        extractDdgText(JSONObject(body))
                    }else {
                        null
                    }
                withContext(Dispatchers.Main){
                    onResult(resultText)
                }
            }catch (e :Exception){
                withContext(Dispatchers.Main) {
                    onResult(null)
                }
            }
        }
    }


    @RequiresPermission(Manifest.permission.RECORD_AUDIO)
    fun runModels(
        isRecording: Boolean,
        onRecordingChange: (Boolean) -> Unit,
        activity: Activity,
        record: Record,
        whisper: runWhisper,
        llama: LLMWrapper,
        tts: ttsEngine,
    ) {
        val contacts = Contacts()
        if (!isRecording) {
            val granted = ContextCompat.checkSelfPermission(
                activity,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED

            if (granted) {
                record.startRecording(context = activity) { pcm ->
                    GlobalScope.launch(Dispatchers.IO) {
                        var transcription = whisper.transcribe(pcm, activity)
                        Log.d("VoiceCommands", "Transcription: $transcription")

                        var (operation, param) = detectOperation(transcription)
                        when (operation) {
                            "map" -> if (param != null) open_Maps(context, param)
                            "alarm" -> if (param != null) {
                                val hasAlarmPermission = checkAlarmPermission(context)
                                if (hasAlarmPermission) {
                                    createAlarm(context, "Voice alarm", param)
                                    tts.speak("Alarm set for $param")
                                }else{
                                    Log.e("VoiceCommands","Missing SET_ALARM permission")
                                }
                            }
                            "dismissAlarm" -> {
                                val hasAlarmPermission = checkAlarmPermission(context)
                                if (hasAlarmPermission) {
                                    dismissAlarm(context)
                                    tts.speak("Alarm dismissed")
                                } else {
                                    Log.e("VoiceCommands", "Missing SET_ALARM permission")
                                }
                            }

                            "timer" -> if(param != null){
                                val hasAlarmPermission = checkAlarmPermission(context)
                                if(hasAlarmPermission){
                                    createTimer(context,"Voice timer", param)
                                    tts.speak("Timer set for $param")
                                }else{
                                    Log.e("VoiceCommands","Missing SET_ALARM permission")
                                }
                            }
                            "snooze" -> {
                                val hasAlarmPermission = checkAlarmPermission(context)
                                if(hasAlarmPermission){
                                    snoozeAlarm(context)
                                }else{
                                    Log.e("VoiceCommands", "Missing SET_ALARM permission")
                                }
                            }
                            "dismiss" -> {
                                val hasAlarmPermission = checkAlarmPermission(context)
                                if (hasAlarmPermission) {
                                    dismissTimer(context)
                                    tts.speak("I tried to cancel the timer.")
                                    openClockApp(context)
                                } else {
                                    Log.e("VoiceCommands", "Missing SET_ALARM permission")
                                }
                            }
                            "SMS" -> if(param != null){
                                val permission = contacts.getPermission(context)
                                if(permission.contains("permission granted")){
                                    val phoneNumber = contacts.getPhoneNumber(context,param)
                                    tts.speak("What message would you like to send to ${param}?")
                                    recordMessage(context, record, whisper, activity) { message ->
                                        contacts.sendMessage(context, phoneNumber, message)
                                    }
                                }
                            }
                            "CALL" -> if(param != null){
                                val permission = contacts.getPermission(context)
                                if(permission.contains("permission granted")){
                                    val phoneNumber = contacts.getPhoneNumber(context, param)
                                    tts.speak("Calling ${param}")
                                    contacts.callNumber(context, phoneNumber)
                                }
                            }
                            "browser" -> if(param != null){
                                searchOnBrowser(param){ resultText ->
                                    if (!resultText.isNullOrBlank()) {
                                        tts.speak(
                                            resultText,
                                        )
                                    }else{
                                        tts.speak("No information found on this topic")
                                    }
                                }
                            }
                            "ADD_NOTE" -> {
                                if (param != null && param.isNotBlank()) {
                                    notesManager.addNote(param)
                                    tts.speak("I have saved your note.")
                                } else {
                                    tts.speak("What should I write in your note?")
                                    recordMessage(context, record, whisper, activity) { message ->
                                        notesManager.addNote(message)
                                        tts.speak("Note saved.")
                                    }
                                }
                            }

                            "LIST_NOTES" -> {
                                val notes = notesManager.getAllNotes()
                                if (notes.isEmpty()) {
                                    tts.speak("You don't have any notes yet.")
                                } else {
                                    val speech = buildString {
                                        append("Here are your notes. ")
                                        notes.forEachIndexed { index, n ->
                                            append("Note ${index + 1}: $n. ")
                                        }
                                    }
                                    tts.speak(speech)
                                }
                            }
                            "LAST_NOTE" -> {
                                val last = notesManager.getLastNote()
                                if (last == null) {
                                    tts.speak("You don't have any notes yet.")
                                } else {
                                    tts.speak("Your last note says: $last")
                                }
                            }
                            "clear_notes" -> {
                                tts.speak("Deleting all notes")
                                notesManager.clearAllNotes()
                                tts.speak("All notes deleted")
                            }
                            "llama" -> {
                                val response = llama.runLlama(transcription, activity)
                                tts.speak(response)
                            }
                        }
                    }
                }
                onRecordingChange(true)
            }
        } else {
            record.stopRecording { }
            onRecordingChange(false)
        }
    }

    private fun openClockApp(context: Context) {
        val intent = context.packageManager
            .getLaunchIntentForPackage("com.sec.android.app.clockpackage")
            ?.apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }

        if (intent != null) {
            context.startActivity(intent)
        } else {
            Log.e("VoiceCommands", "Clock app not found")
        }
    }


    private fun dismissAlarm(context: Context) {
        val intent = Intent(AlarmClock.ACTION_DISMISS_ALARM).apply {
            putExtra(AlarmClock.EXTRA_SKIP_UI, true)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        if (intent.resolveActivity(context.packageManager) != null) {
            context.startActivity(intent)
        } else {
            Log.e("VoiceCommands", "No app can handle ACTION_DISMISS_ALARM")
        }
    }


    private fun extractDdgText(json: JSONObject): String? {
        fun pick(vararg keys: String): String? =
            keys.firstNotNullOfOrNull { k -> json.optString(k, "").trim().takeIf { it.isNotEmpty() } }

        pick("AbstractText", "Answer", "Definition")?.let { return it }

        val related = json.optJSONArray("RelatedTopics") ?: return null

        fun scan(arr: org.json.JSONArray): String? {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue

                obj.optString("Text", "").trim().takeIf { it.isNotEmpty() }?.let { return it }

                val topics = obj.optJSONArray("Topics")
                if (topics != null) {
                    val nested = scan(topics)
                    if (nested != null) return nested
                }
            }
            return null
        }

        return scan(related)
    }

    private fun open_Maps(context: Context, location: String) {
        if (location.isBlank()) {
            Log.d("VoiceCommands", "No location detected in transcription.")
            return
        }

        geocoder.getFromLocationName(location, 1, object : Geocoder.GeocodeListener {
            override fun onGeocode(results: MutableList<Address>) {
                if (results.isNotEmpty()) {
                    val result = results[0]
                    val lat = result.latitude
                    val lon = result.longitude
                    val locationEncoded = Uri.encode(location)
                    val uri = Uri.parse("geo:$lat,$lon?q=$lat,$lon($locationEncoded)")
                    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                        setPackage("com.google.android.apps.maps")
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    context.startActivity(intent)
                } else {
                    Log.d("Geocode", "No results found.")
                }
            }

            override fun onError(errorMessage: String?) {
                Log.e("Geocoder error", "Geocoding failed: $errorMessage")
            }
        })
    }
}
