package com.example.demo2

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.text.input.TextFieldValue

enum class MainTab {
    Voice,
    Notes
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Create_MainScreen(activity: Activity) {
    var isRecording by remember { mutableStateOf(false) }
    val recorder = remember { Record(activity) }
    val whisper = remember { runWhisper() }
    val llama = remember { LLMWrapper() }
    val tts = remember { ttsEngine(activity) }
    val context = LocalContext.current
    val notesManager = remember { NotesManager(context) }
    val embeddingsStore = remember {
        StoreVoiceEmbeddings(context, "voice_embeddings.json")
    }
    val voiceRecognizer = remember {
        VoiceRecognizer(context)
    }
    val pendingStore = remember{ PendingVoiceStore(context) }
    val showEnrollDialog by EnrollBus.openDialog.collectAsState()
    var speakerName by remember { mutableStateOf(TextFieldValue(""))}
    LaunchedEffect(showEnrollDialog) {
        if(showEnrollDialog){
            speakerName = TextFieldValue(embeddingsStore.suggestNextId(prefix = "speaker_"))
        }
    }
    if(showEnrollDialog){
        AlertDialog(
            onDismissRequest = {
                EnrollBus.openDialog.value = false
            },
            title = { Text("New voice detected")},
            text = {
                Column{
                    Text("Do you want to register the speaker? Type a name:")
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = speakerName,
                        onValueChange = { speakerName = it },
                        label = { Text("Voice Name") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val emb = pendingStore.load()
                    val name = speakerName.text.trim()
                    if(emb != null && name.isNotEmpty()){
                        embeddingsStore.addSpeaker(name, emb)
                        pendingStore.clear()
                    }
                    EnrollBus.openDialog.value = false
                }) {
                    Text("yes")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    EnrollBus.openDialog.value = false
                }) {
                    Text("Cancel")
                }
            }
        )
    }

    var selectedTab by remember { mutableStateOf(MainTab.Voice) }
    var notes by remember { mutableStateOf(listOf<String>()) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(selectedTab) {
        if (selectedTab == MainTab.Notes) {
            notes = notesManager.getAllNotes()
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == MainTab.Voice,
                    onClick = { selectedTab = MainTab.Voice },
                    icon = { Text("🎙") },
                    label = { Text("Voice") }
                )
                NavigationBarItem(
                    selected = selectedTab == MainTab.Notes,
                    onClick = { selectedTab = MainTab.Notes },
                    icon = { Text("📝") },
                    label = { Text("Notes") }
                )
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentAlignment = Alignment.Center
        ) {
            when (selectedTab) {
                MainTab.Voice -> {
                    Surface(
                        modifier = Modifier.size(200.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        IconButton(onClick = {
                            val granted = ContextCompat.checkSelfPermission(
                                activity,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED

                            if (granted) {
                                val command = VoiceCommands(context)
                                command.runModels(
                                    isRecording = isRecording,
                                    onRecordingChange = { isRecording = it },
                                    activity = activity,
                                    record = recorder,
                                    whisper = whisper,
                                    llama = llama,
                                    tts = tts,
                                )
                            } else {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }) {
                            Icon(
                                painter = painterResource(id = R.drawable.microphone_black),
                                contentDescription = if (isRecording) "Stop Recording" else "Start Recording",
                                modifier = Modifier.size(48.dp),
                                tint = Color.Unspecified
                            )
                        }
                    }
                }

                MainTab.Notes -> {
                    NotesScreen(
                        notes = notes,
                        onRefresh = {
                            notes = notesManager.getAllNotes()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun NotesScreen(
    notes: List<String>,
    onRefresh: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Notes",
                style = MaterialTheme.typography.titleLarge
            )
            IconButton(onClick = onRefresh) {
                // simbol simplu de "refresh"
                Text("↻")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (notes.isEmpty()) {
            Text("Nu ai nicio notiță încă.")
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(notes) { index, note ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        tonalElevation = 2.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Text(
                                text = "Notiță ${index + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = note,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }
    }
}
