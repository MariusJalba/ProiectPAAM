package com.example.demo2

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.demo.ui.theme.DemoTheme
import kotlinx.coroutines.flow.MutableStateFlow

object EnrollBus {
    val openDialog = MutableStateFlow(false)
}


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)
        VoiceMonitorScheduler.schedule(this)
        setContent{
            DemoTheme{
                Create_MainScreen(activity = this)
            }
        }
    }
    override fun onNewIntent(intent: Intent){
        super.onNewIntent(intent)
        handleIntent(intent)
    }
    private fun handleIntent(intent: Intent?){
        if(intent?.action == "ACTION_ENROLL_VOICE"){
            EnrollBus.openDialog.value = true
        }
    }
}





