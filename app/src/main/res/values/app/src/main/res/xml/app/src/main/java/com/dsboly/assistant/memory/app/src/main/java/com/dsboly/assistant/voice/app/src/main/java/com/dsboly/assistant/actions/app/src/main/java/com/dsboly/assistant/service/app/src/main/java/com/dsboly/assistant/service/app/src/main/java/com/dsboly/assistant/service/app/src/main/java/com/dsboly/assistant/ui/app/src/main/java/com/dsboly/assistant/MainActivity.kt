package com.dsboly.assistant

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.dsboly.assistant.actions.PhoneActionController
import com.dsboly.assistant.memory.MemoryStore
import com.dsboly.assistant.ui.BolyScreen
import com.dsboly.assistant.voice.VoiceManager
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : ComponentActivity() {

    private lateinit var memoryStore: MemoryStore
    private lateinit var voiceManager: VoiceManager
    private lateinit var actionController: PhoneActionController

    private var onSpokenResult: ((String) -> Unit)? = null

    private val speechRecognizerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull().orEmpty()
            if (spoken.isNotBlank()) {
                onSpokenResult?.invoke(spoken)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        memoryStore = MemoryStore(applicationContext)
        voiceManager = VoiceManager(applicationContext)
        actionController = PhoneActionController(applicationContext)

        setContent {
            val darkMode by memoryStore.darkModeFlow.collectAsState(initial = true)
            val scope = rememberCoroutineScope()
            var latestSpokenText by mutableStateOf("")

            onSpokenResult = { spoken ->
                latestSpokenText = spoken
            }

            MaterialTheme(
                colorScheme = if (darkMode) darkColorScheme() else lightColorScheme()
            ) {
                BolyScreen(
                    memoryStore = memoryStore,
                    voiceManager = voiceManager,
                    actionController = actionController,
                    onStartVoiceInput = { launchSpeechRecognizer() },
                    onToggleDarkMode = { enabled ->
                        scope.launch { memoryStore.setDarkMode(enabled) }
                    }
                )
            }
        }
    }

    private fun launchSpeechRecognizer() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale("bn", "BD"))
            putExtra(RecognizerIntent.EXTRA_PROMPT, "ᴰˢ⸙B〄LY-কে বলুন...")
        }
        runCatching {
            speechRecognizerLauncher.launch(intent)
        }
    }

    override fun onDestroy() {
        voiceManager.shutdown()
        super.onDestroy()
    }
}
