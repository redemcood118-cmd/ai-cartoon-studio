package com.snehanshu.cartoonstudio

import android.content.Intent
import android.speech.tts.Voice
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { StudioApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioApp() {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var title by remember { mutableStateOf("Mera Cartoon") }
    var script by remember { mutableStateOf("Namaste dosto! Aaj ki kahani shuru hoti hai...") }
    val scenes = remember { mutableStateListOf("Scene 1 - Intro") }
    var asset by remember { mutableStateOf("Koi image select nahi hui") }
    var assetInfo by remember { mutableStateOf("PNG transparency details yahan dikhenge.") }
    var key by remember { mutableStateOf(context.getSharedPreferences("studio", 0).getString("gemini_key", "") ?: "") }
    var message by remember { mutableStateOf("Project ready hai. Apna pehla scene banayein.") }
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    val phoneVoices = remember { mutableStateListOf<Voice>() }
    var selectedVoiceId by remember { mutableStateOf("") }
    var voiceMenu by remember { mutableStateOf(false) }
    var ttsReady by remember { mutableStateOf(false) }

    DisposableEffect(context) {
        val engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
                val available = tts?.voices?.filter { it.locale.language == "hi" || it.locale.language == "en" }?.sortedBy { it.name } ?: emptyList()
                phoneVoices.clear()
                phoneVoices.addAll(available)
                val chosen = available.firstOrNull { it.locale.language == "hi" } ?: available.firstOrNull()
                if (chosen != null) { tts?.voice = chosen; selectedVoiceId = chosen.name }
                else tts?.language = Locale.getDefault()
            } else ttsReady = false
        }
        tts = engine
        onDispose { engine.stop(); engine.shutdown(); tts = null }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            asset = uri.lastPathSegment ?: "Selected image"
            try {
                val bitmap = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                assetInfo = if (bitmap != null) {
                    val result = "Image ${bitmap.width} x ${bitmap.height}; alpha channel: ${if (bitmap.hasAlpha()) "available" else "not detected"}"
                    bitmap.recycle()
                    result
                } else "Image selected; metadata unavailable."
                message = "Asset import ho gaya."
            } catch (_: Exception) {
                assetInfo = "Image selected; metadata read nahi ho paya."
            }
        }
    }

    MaterialTheme {
        Scaffold(
            topBar = { TopAppBar(title = { Text("AI Cartoon Studio") }) },
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(tab == 0, { tab = 0 }, { Icon(Icons.Default.Movie, null) }, label = { Text("Studio") })
                    NavigationBarItem(tab == 1, { tab = 1 }, { Icon(Icons.Default.Collections, null) }, label = { Text("Assets") })
                    NavigationBarItem(tab == 2, { tab = 2 }, { Icon(Icons.Default.Security, null) }, label = { Text("Permissions") })
                    NavigationBarItem(tab == 3, { tab = 3 }, { Icon(Icons.Default.Settings, null) }, label = { Text("Settings") })
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                when (tab) {
                    0 -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Naya cartoon project", style = MaterialTheme.typography.headlineSmall)
                        OutlinedTextField(title, { title = it }, label = { Text("Project ka naam") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(script, { script = it }, label = { Text("Roman Hindi story / dialogue") }, modifier = Modifier.fillMaxWidth().heightIn(min = 130.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { tts?.speak(script, TextToSpeech.QUEUE_FLUSH, null, "script-preview"); message = "Voice preview start hua." }, modifier = Modifier.weight(1f)) { Icon(Icons.Default.VolumeUp, null); Text("Voice preview") }
                            Button(onClick = { scenes.add("Scene ${scenes.size + 1} - New scene"); message = "Naya scene add hua." }, modifier = Modifier.weight(1f)) { Icon(Icons.Default.Add, null); Text("Add scene") }
                        }
                        ElevatedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Phone Text-to-Speech", style = MaterialTheme.typography.titleMedium)
                                Text("Phone mein installed TTS engine ki Hindi/English voices select karein.")
                                Box {
                                    OutlinedButton(onClick = { voiceMenu = true }, modifier = Modifier.fillMaxWidth()) {
                                        Icon(Icons.Default.RecordVoiceOver, null)
                                        Text(phoneVoices.firstOrNull { it.name == selectedVoiceId }?.let { it.locale.displayName + " — " + it.name } ?: "Select phone voice")
                                        Icon(Icons.Default.ArrowDropDown, null)
                                    }
                                    DropdownMenu(expanded = voiceMenu, onDismissRequest = { voiceMenu = false }) {
                                        phoneVoices.forEach { voice ->
                                            DropdownMenuItem(text = { Text(voice.locale.displayName + " — " + voice.name) }, onClick = {
                                                selectedVoiceId = voice.name
                                                tts?.voice = voice
                                                voiceMenu = false
                                                message = "Phone TTS voice selected: " + voice.locale.displayName
                                            })
                                        }
                                        if (phoneVoices.isEmpty()) DropdownMenuItem(text = { Text("No installed voices found") }, onClick = { voiceMenu = false })
                                    }
                                }
                                OutlinedButton(onClick = {
                                    try { context.startActivity(Intent("com.android.settings.TTS_SETTINGS")) }
                                    catch (_: Exception) { message = "Phone Settings mein Text-to-Speech search karein." }
                                }, modifier = Modifier.fillMaxWidth()) {
                                    Icon(Icons.Default.Settings, null)
                                    Text("Manage phone TTS voices")
                                }
                                Text(if (ttsReady) "Phone TTS ready • " + phoneVoices.size + " available voices" else "Phone TTS engine initializing…", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Text("Scene timeline", style = MaterialTheme.typography.titleMedium)
                        scenes.forEachIndexed { index, scene ->
                            ElevatedCard(Modifier.fillMaxWidth()) {
                                Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("${index + 1}.")
                                    Text(scene, modifier = Modifier.weight(1f))
                                    Icon(Icons.Default.Movie, null)
                                }
                            }
                        }
                        Button(onClick = { message = "MP4 export renderer abhi development mein hai; is build mein export active nahi hai." }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.FileDownload, null); Text("Export 720p MP4") }
                        Text("Full animation renderer aur MP4 export agle development phase mein add honge.", style = MaterialTheme.typography.bodySmall)
                    }
                    1 -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Character & background assets", style = MaterialTheme.typography.headlineSmall)
                        Text("PNG, JPG ya WebP image system file picker se import karein.")
                        Button(onClick = { picker.launch(arrayOf("image/png", "image/jpeg", "image/webp")) }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.AddPhotoAlternate, null); Text("Choose image") }
                        ElevatedCard(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp)) { Text(asset); Text(assetInfo) } }
                    }
                    2 -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Permissions & privacy", style = MaterialTheme.typography.headlineSmall)
                        Text("Photos sirf Android system picker se aapke select karne par access hoti hain. All Files Access ki zaroorat nahi.")
                        Text("Gemini connection ke liye normal Internet permission use hoti hai.")
                        Text("SMS, calls, call logs, Accessibility Service aur overlay permission app nahi maangta.")
                    }
                    else -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("AI settings", style = MaterialTheme.typography.headlineSmall)
                        OutlinedTextField(key, { key = it }, label = { Text("Gemini API key") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        Button(onClick = { context.getSharedPreferences("studio", 0).edit().putString("gemini_key", key.trim()).apply(); message = "API key device par save ho gayi." }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Save, null); Text("Save API key") }
                        Text("API key save hoti hai; Gemini validation abhi implement nahi hai.", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
            }
        }
    }
}
