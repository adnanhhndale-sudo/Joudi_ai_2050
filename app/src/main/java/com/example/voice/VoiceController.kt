package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class VoiceUiState(
    val isListening: Boolean = false,
    val partialText: String = "",
    val rmsLevel: Float = 0f,
    val speakingMessageId: Long? = null,
    val errorMessage: String? = null
)

class VoiceController(private val context: Context) {
    private val appContext = context.applicationContext
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var isTtsReady = false

    private val _state = MutableStateFlow(VoiceUiState())
    val state: StateFlow<VoiceUiState> = _state.asStateFlow()

    private var onFinalTranscript: ((String) -> Unit)? = null
    private var onPartialTranscript: ((String) -> Unit)? = null

    init {
        initTts()
    }

    private fun initTts() {
        runCatching {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val arLocale = Locale("ar")
                    val result = tts?.setLanguage(arLocale)
                    isTtsReady = result != TextToSpeech.LANG_MISSING_DATA &&
                        result != TextToSpeech.LANG_NOT_SUPPORTED
                    if (!isTtsReady) {
                        // Fall back cleanly to device default locale
                        val fallback = tts?.setLanguage(Locale.getDefault())
                        isTtsReady = fallback != TextToSpeech.LANG_MISSING_DATA &&
                            fallback != TextToSpeech.LANG_NOT_SUPPORTED
                    }
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) = Unit
                        override fun onDone(utteranceId: String?) {
                            _state.value = _state.value.copy(speakingMessageId = null)
                        }
                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _state.value = _state.value.copy(speakingMessageId = null)
                        }
                    })
                }
            }
        }
    }

    fun startListening(
        languageTag: String,
        onPartial: (String) -> Unit,
        onFinal: (String) -> Unit
    ) {
        stopSpeaking()
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            _state.value = _state.value.copy(
                isListening = false,
                errorMessage = appContext.getString(R.string.err_speech_unavailable)
            )
            return
        }

        onPartialTranscript = onPartial
        onFinalTranscript = onFinal

        runCatching {
            destroyRecognizer()
            val recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
            speechRecognizer = recognizer
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _state.value = _state.value.copy(
                        isListening = true,
                        partialText = "",
                        rmsLevel = 0.2f,
                        errorMessage = null
                    )
                }

                override fun onBeginningOfSpeech() = Unit

                override fun onRmsChanged(rmsdB: Float) {
                    val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.08f, 1f)
                    _state.value = _state.value.copy(rmsLevel = normalized)
                }

                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() {
                    _state.value = _state.value.copy(rmsLevel = 0.1f)
                }

                override fun onError(error: Int) {
                    val message = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                            appContext.getString(R.string.err_speech_no_match)
                        SpeechRecognizer.ERROR_NETWORK,
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                            appContext.getString(R.string.err_speech_network)
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                            appContext.getString(R.string.err_mic_permission)
                        else -> appContext.getString(R.string.err_speech_unavailable)
                    }
                    _state.value = _state.value.copy(
                        isListening = false,
                        rmsLevel = 0f,
                        partialText = "",
                        errorMessage = message
                    )
                }

                override fun onResults(results: Bundle?) {
                    val text = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    _state.value = _state.value.copy(
                        isListening = false,
                        rmsLevel = 0f,
                        partialText = ""
                    )
                    if (text.isNotEmpty()) {
                        onFinalTranscript?.invoke(text)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    if (partial.isNotEmpty()) {
                        _state.value = _state.value.copy(partialText = partial)
                        onPartialTranscript?.invoke(partial)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            recognizer.startListening(intent)
        }.onFailure {
            _state.value = _state.value.copy(
                isListening = false,
                rmsLevel = 0f,
                errorMessage = appContext.getString(R.string.err_speech_unavailable)
            )
        }
    }

    fun stopListening() {
        runCatching { speechRecognizer?.stopListening() }
        _state.value = _state.value.copy(isListening = false, rmsLevel = 0f, partialText = "")
    }

    fun toggleSpeak(messageId: Long, rawText: String) {
        if (_state.value.speakingMessageId == messageId) {
            stopSpeaking()
            return
        }
        val engine = tts
        if (engine == null || !isTtsReady) {
            _state.value = _state.value.copy(
                errorMessage = appContext.getString(R.string.err_tts_unavailable)
            )
            return
        }
        val cleanText = stripMarkdownForSpeech(rawText)
        _state.value = _state.value.copy(speakingMessageId = messageId, errorMessage = null)
        engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, "msg_$messageId")
    }

    fun stopSpeaking() {
        runCatching { tts?.stop() }
        _state.value = _state.value.copy(speakingMessageId = null)
    }

    fun consumeError() {
        _state.value = _state.value.copy(errorMessage = null)
    }

    fun reportError(message: String) {
        _state.value = _state.value.copy(errorMessage = message)
    }

    private fun stripMarkdownForSpeech(text: String): String {
        return text
            .replace(Regex("```[\\s\\S]*?```"), " كود برمجي. ")
            .replace(Regex("[*_`#>]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(1200)
    }

    private fun destroyRecognizer() {
        runCatching {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        }
        speechRecognizer = null
    }

    fun release() {
        destroyRecognizer()
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
    }
}
