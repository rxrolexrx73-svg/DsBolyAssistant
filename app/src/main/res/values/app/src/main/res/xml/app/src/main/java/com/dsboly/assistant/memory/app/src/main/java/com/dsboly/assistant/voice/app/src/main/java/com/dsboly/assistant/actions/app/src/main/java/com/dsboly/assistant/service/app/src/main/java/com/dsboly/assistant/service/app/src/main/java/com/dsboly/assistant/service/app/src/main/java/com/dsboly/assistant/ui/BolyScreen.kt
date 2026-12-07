package com.dsboly.assistant.ui

import android.app.Activity
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dsboly.assistant.actions.PhoneActionController
import com.dsboly.assistant.identity.IdentityAndPersonality
import com.dsboly.assistant.memory.MemoryStore
import com.dsboly.assistant.model.AssistantAction
import com.dsboly.assistant.model.VoicePersonality
import com.dsboly.assistant.service.BolyAccessibilityService
import com.dsboly.assistant.service.BolyForegroundService
import com.dsboly.assistant.voice.VoiceManager
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BolyScreen(
    memoryStore: MemoryStore,
    voiceManager: VoiceManager,
    actionController: PhoneActionController,
    onStartVoiceInput: () -> Unit,
    onToggleDarkMode: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()

    val selectedVoice by memoryStore.voicePersonalityFlow.collectAsState(initial = VoicePersonality.SUMAIYA)
    val darkMode by memoryStore.darkModeFlow.collectAsState(initial = true)
    val alwaysReady by memoryStore.alwaysReadyFlow.collectAsState(initial = false)
    val memories by memoryStore.memoriesFlow.collectAsState(initial = emptyList())
    val isSpeaking by voiceManager.isSpeaking.collectAsState()
    val serviceRunning by BolyForegroundService.isServiceRunning.collectAsState()
    val accessibilityEnabled by BolyAccessibilityService.isEnabled.collectAsState()

    var commandText by remember { mutableStateOf("") }
    var memKey by remember { mutableStateOf("") }
    var memValue by remember { mutableStateOf("") }
    var replyText by remember {
        mutableStateOf(
            "স্বাগতম! আমি ${IdentityAndPersonality.BRAND_NAME}। কীভাবে সাহায্য করতে পারি?"
        )
    }

    fun processCommand(input: String) {
        val clean = input.trim()
        if (clean.isEmpty()) return

        val action: AssistantAction = when {
            clean.contains("ক্যামেরা", ignoreCase = true) || clean.contains("camera", ignoreCase = true) ->
                AssistantAction.OpenCamera
            clean.contains("ফ্ল্যাশলাইট চালু", ignoreCase = true) || clean.contains("flashlight on", ignoreCase = true) ->
                AssistantAction.ToggleFlashlight(true)
            clean.contains("ফ্ল্যাশলাইট বন্ধ", ignoreCase = true) || clean.contains("flashlight off", ignoreCase = true) ->
                AssistantAction.ToggleFlashlight(false)
            clean.contains("ভলিউম বাড়া", ignoreCase = true) || clean.contains("volume up", ignoreCase = true) ->
                AssistantAction.AdjustVolume(true)
            clean.contains("ভলিউম কমা", ignoreCase = true) || clean.contains("volume down", ignoreCase = true) ->
                AssistantAction.AdjustVolume(false)
            clean.contains("আবহাওয়া", ignoreCase = true) || clean.contains("weather", ignoreCase = true) ->
                AssistantAction.SearchWeather
            else -> AssistantAction.None
        }

        val actionResult = if (action !is AssistantAction.None) {
            actionController.executeAction(action, activity)
        } else {
            ""
        }

        val matchedMemory = memories.firstOrNull {
            clean.contains(it.key, ignoreCase = true) || it.key.contains(clean, ignoreCase = true)
        }

        val finalReply = when {
            actionResult.isNotEmpty() -> actionResult
            matchedMemory != null -> "স্মৃতি থেকে বলছি—${matchedMemory.key}: ${matchedMemory.value}"
            else -> "আপনার কথা পেয়েছি: \"$clean\"। (নির্মাতা: ${IdentityAndPersonality.CREATOR_NAME})"
        }

        replyText = finalReply
        voiceManager.speak(finalReply, selectedVoice)
        commandText = ""
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = IdentityAndPersonality.BRAND_NAME,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "নির্মাতা: ${IdentityAndPersonality.CREATOR_NAME}",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "উত্তর",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = replyText, style = MaterialTheme.typography.bodyLarge)
                        if (isSpeaking) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(onClick = { voiceManager.stopSpeaking() }) {
                                Icon(Icons.Default.Stop, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("কথা বলা থামান")
                            }
                        }
                    }
                }
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("কমান্ড লিখুন বা ভয়েস দিন", fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = commandText,
                                onValueChange = { commandText = it },
                                modifier = Modifier.weight(1f),
                                placeholder = { Text("যেমন: ক্যামেরা খোলো") },
                                singleLine = true
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            IconButton(onClick = onStartVoiceInput) {
                                Icon(Icons.Default.Mic, contentDescription = "ভয়েস ইনপুট")
                            }
                            IconButton(onClick = { processCommand(commandText) }) {
                                Icon(Icons.Default.Send, contentDescription = "পাঠান")
                            }
                        }
                    }
                }
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("ভয়েস ও থিম সেটিংস", fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            VoicePersonality.entries.forEach { voice ->
                                FilterChip(
                                    selected = selectedVoice == voice,
                                    onClick = {
                                        scope.launch {
                                            memoryStore.setVoicePersonality(voice)
                                            voiceManager.speak("${voice.displayName} কণ্ঠ সক্রিয় হয়েছে।", voice)
                                        }
                                    },
                                    label = { Text(voice.displayName) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("ডার্ক মোড")
                            Switch(checked = darkMode, onCheckedChange = onToggleDarkMode)
                        }
                    }
                }
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("ব্যাকগ্রাউন্ড ও অ্যাক্সেসিবিলিটি", fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Always Ready সার্ভিস")
                                Text(
                                    text = if (serviceRunning) "চালু আছে" else "বন্ধ আছে",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Switch(
                                checked = alwaysReady || serviceRunning,
                                onCheckedChange = { enabled ->
                                    scope.launch { memoryStore.setAlwaysReady(enabled) }
                                    if (enabled) {
                                        BolyForegroundService.startService(context)
                                    } else {
                                        BolyForegroundService.stopService(context)
                                    }
                                }
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (accessibilityEnabled) "Accessibility সক্রিয়" else "Accessibility অনুমোদন প্রয়োজন",
                                style = MaterialTheme.typography.bodySmall
                            )
                            OutlinedButton(
                                onClick = {
                                    context.startActivity(
                                        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                    )
                                }
                            ) {
                                Text("সেটিংস খুলুন")
                            }
                        }
                    }
                }
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("স্মৃতি সংরক্ষণ (Memory)", fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = memKey,
                            onValueChange = { memKey = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("বিষয় বা কী (যেমন: প্রিয় রঙ)") },
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = memValue,
                            onValueChange = { memValue = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("তথ্য (যেমন: নীল)") },
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                scope.launch {
                                    memoryStore.saveMemory(memKey, memValue, memories)
                                    memKey = ""
                                    memValue = ""
                                }
                            }
                        ) {
                            Text("স্মৃতিতে সেভ করুন")
                        }
                    }
                }
            }

            items(memories, key = { it.id }) { item ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.key, fontWeight = FontWeight.SemiBold)
                            Text(item.value, style = MaterialTheme.typography.bodyMedium)
                        }
                        IconButton(
                            onClick = {
                                scope.launch { memoryStore.deleteMemory(item.id, memories) }
                            }
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "মুছুন")
                        }
                    }
                }
            }
        }
    }
}

