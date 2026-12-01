package com.example.sharu.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.sharu.model.AgentLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class VoiceUiState(
    val isListening: Boolean = false,
    val isSpeaking: Boolean = false,
    val partialTranscript: String = "",
    val speechRecognitionAvailable: Boolean = false,
    val ttsReady: Boolean = false,
    val urduTtsAvailable: Boolean = false,
    val setupStatusMessage: String = "Checking voice capabilities..."
)

class VoiceAgentManager(private val context: Context) {

    private val _state = MutableStateFlow(VoiceUiState())
    val state: StateFlow<VoiceUiState> = _state.asStateFlow()

    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null
    private var onFinalResultCallback: ((String) -> Unit)? = null
    private var onSpeechFinishedCallback: (() -> Unit)? = null

    init {
        checkAvailabilityAndInitTts()
    }

    private fun checkAvailabilityAndInitTts() {
        val srAvailable = SpeechRecognizer.isRecognitionAvailable(context)
        _state.value = _state.value.copy(
            speechRecognitionAvailable = srAvailable,
            setupStatusMessage = if (!srAvailable) {
                "Speech recognition service not installed on this device. Install Google Speech Services or type commands."
            } else {
                "Initializing Text-to-Speech engine..."
            }
        )

        textToSpeech = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val urduStatus = textToSpeech?.isLanguageAvailable(Locale("ur", "PK")) ?: TextToSpeech.LANG_NOT_SUPPORTED
                val urduOk = urduStatus >= TextToSpeech.LANG_AVAILABLE
                textToSpeech?.language = Locale.US
                textToSpeech?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _state.value = _state.value.copy(isSpeaking = true)
                    }

                    override fun onDone(utteranceId: String?) {
                        _state.value = _state.value.copy(isSpeaking = false)
                        onSpeechFinishedCallback?.invoke()
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _state.value = _state.value.copy(isSpeaking = false)
                    }
                })
                _state.value = _state.value.copy(
                    ttsReady = true,
                    urduTtsAvailable = urduOk,
                    setupStatusMessage = buildSetupMessage(srAvailable, true, urduOk)
                )
            } else {
                _state.value = _state.value.copy(
                    ttsReady = false,
                    urduTtsAvailable = false,
                    setupStatusMessage = buildSetupMessage(srAvailable, false, false)
                )
            }
        }
    }

    private fun buildSetupMessage(srAvailable: Boolean, ttsOk: Boolean, urduOk: Boolean): String {
        return when {
            !srAvailable && !ttsOk ->
                "Voice APIs unavailable on this device/emulator. Install Google Speech Services & TTS voice data in Android Settings."
            !srAvailable ->
                "TTS ready, but Speech-to-Text recognizer is not configured on this device."
            !ttsOk ->
                "Microphone ready, but Text-to-Speech engine failed to initialize."
            !urduOk ->
                "Voice active (English). Urdu TTS voice pack (ur-PK) is not installed on this device; falling back to default TTS."
            else ->
                "Voice Agent ready for English & Urdu (ur-PK)."
        }
    }

    fun startListening(
        language: AgentLanguage,
        onResult: (String) -> Unit
    ) {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            _state.value = _state.value.copy(
                speechRecognitionAvailable = false,
                setupStatusMessage = "Speech-to-Text service is not installed on this device. Use text input or install Speech Services."
            )
            return
        }

        stopListening()
        onFinalResultCallback = onResult

        val recognizer = SpeechRecognizer.createSpeechRecognizer(context).also {
            speechRecognizer = it
        }
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _state.value = _state.value.copy(isListening = true, partialTranscript = "")
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                _state.value = _state.value.copy(isListening = false)
            }

            override fun onError(error: Int) {
                val msg = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "Microphone audio error"
                    SpeechRecognizer.ERROR_NO_MATCH -> "No speech recognized. Try again."
                    SpeechRecognizer.ERROR_NETWORK -> "Network required for cloud speech recognition"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required"
                    else -> "Voice recognition error (code $error)"
                }
                _state.value = _state.value.copy(
                    isListening = false,
                    setupStatusMessage = msg
                )
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val transcript = matches?.firstOrNull().orEmpty()
                _state.value = _state.value.copy(isListening = false, partialTranscript = "")
                if (transcript.isNotBlank()) {
                    onFinalResultCallback?.invoke(transcript)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    .orEmpty()
                _state.value = _state.value.copy(partialTranscript = partial)
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.bcp47Tag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        recognizer.startListening(intent)
    }

    fun stopListening() {
        speechRecognizer?.stopListening()
        speechRecognizer?.destroy()
        speechRecognizer = null
        _state.value = _state.value.copy(isListening = false)
    }

    fun speak(
        text: String,
        language: AgentLanguage,
        onFinished: (() -> Unit)? = null
    ) {
        val tts = textToSpeech
        if (tts == null || !_state.value.ttsReady) {
            _state.value = _state.value.copy(
                setupStatusMessage = "Text-to-Speech is not ready on this device."
            )
            return
        }
        onSpeechFinishedCallback = onFinished
        val targetLocale = when (language) {
            AgentLanguage.URDU -> if (_state.value.urduTtsAvailable) Locale("ur", "PK") else Locale.US
            AgentLanguage.ROMAN_URDU, AgentLanguage.ENGLISH -> Locale.US
        }
        tts.language = targetLocale
        val cleanText = text.replace(Regex("\\[.*?\\]"), "").take(1200)
        tts.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, "sharu_tts_${System.currentTimeMillis()}")
    }

    fun stopSpeaking() {
        textToSpeech?.stop()
        _state.value = _state.value.copy(isSpeaking = false)
    }

    fun release() {
        stopListening()
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        textToSpeech = null
    }
}
