package com.dsboly.assistant.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.dsboly.assistant.model.VoicePersonality
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale
import java.util.UUID

class VoiceManager(context: Context) : TextToSpeech.OnInitListener {

    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var isReady = false

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking

    private val _ttsStatusMessage = MutableStateFlow<String?>(null)
    val ttsStatusMessage: StateFlow<String?> = _ttsStatusMessage

    init {
        tts = TextToSpeech(appContext, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val engine = tts ?: return
            val bnLocale = Locale("bn", "BD")
            val bnResult = engine.isLanguageAvailable(bnLocale)
            when {
                bnResult >= TextToSpeech.LANG_AVAILABLE -> {
                    engine.language = bnLocale
                    isReady = true
                }
                engine.isLanguageAvailable(Locale("bn", "IN")) >= TextToSpeech.LANG_AVAILABLE -> {
                    engine.language = Locale("bn", "IN")
                    isReady = true
                }
                else -> {
                    engine.language = Locale.US
                    isReady = true
                    _ttsStatusMessage.value =
                        "ফোনে বাংলা TTS ভয়েস ডাটা ইনস্টল করা থাকলে কণ্ঠস্বর আরও ভালো শোনাবে।"
                }
            }

            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isSpeaking.value = true
                }

                override fun onDone(utteranceId: String?) {
                    _isSpeaking.value = false
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _isSpeaking.value = false
                }
            })
        } else {
            isReady = false
            _ttsStatusMessage.value = "Text-to-Speech চালু করা যায়নি।"
        }
    }

    fun speak(text: String, personality: VoicePersonality) {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) return
        val engine = tts ?: return
        if (!isReady) return

        engine.setPitch(personality.pitch)
        engine.setSpeechRate(personality.speechRate)

        val utteranceId = UUID.randomUUID().toString()
        _isSpeaking.value = true
        engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    fun stopSpeaking() {
        tts?.stop()
        _isSpeaking.value = false
    }

    fun shutdown() {
        stopSpeaking()
        tts?.shutdown()
        tts = null
        isReady = false
    }
}
