package com.phishai.detector.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.*

class VoiceAssistant(private val context: Context) {
    
    private var tts: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null
    
    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening
    
    private val _recognizedText = MutableStateFlow("")
    val recognizedText: StateFlow<String> = _recognizedText
    
    init {
        initializeTTS()
        initializeSpeechRecognizer()
    }
    
    private fun initializeTTS() {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
            }
        }
    }
    
    private fun initializeSpeechRecognizer() {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context)
            speechRecognizer?.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _isListening.value = true
                }
                
                override fun onBeginningOfSpeech() {}
                
                override fun onRmsChanged(rmsdB: Float) {}
                
                override fun onBufferReceived(buffer: ByteArray?) {}
                
                override fun onEndOfSpeech() {
                    _isListening.value = false
                }
                
                override fun onError(error: Int) {
                    _isListening.value = false
                }
                
                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    if (!matches.isNullOrEmpty()) {
                        _recognizedText.value = matches[0]
                    }
                    _isListening.value = false
                }
                
                override fun onPartialResults(partialResults: Bundle?) {}
                
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }
    }
    
    fun speak(text: String, priority: Int = TextToSpeech.QUEUE_ADD) {
        tts?.speak(text, priority, null, null)
    }
    
    fun speakAlert(riskLevel: String, message: String) {
        val alertText = when (riskLevel.uppercase()) {
            "PHISHING" -> "Warning! This message is a phishing attempt. Do not click any links or provide information."
            "SUSPICIOUS" -> "Caution! This message looks suspicious. Proceed with care."
            else -> "This message appears safe."
        }
        speak(alertText, TextToSpeech.QUEUE_FLUSH)
    }
    
    fun startListening() {
        if (!_isListening.value) {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Say your command...")
            }
            speechRecognizer?.startListening(intent)
        }
    }
    
    fun stopListening() {
        speechRecognizer?.stopListening()
        _isListening.value = false
    }
    
    fun processVoiceCommand(command: String): VoiceCommand {
        val lowerCommand = command.lowercase()
        return when {
            lowerCommand.contains("scan") || lowerCommand.contains("analyze") -> 
                VoiceCommand.SCAN_MESSAGE
            lowerCommand.contains("safe") || lowerCommand.contains("is this safe") -> 
                VoiceCommand.CHECK_SAFETY
            lowerCommand.contains("explain") || lowerCommand.contains("why") -> 
                VoiceCommand.EXPLAIN_THREAT
            lowerCommand.contains("help") -> 
                VoiceCommand.HELP
            else -> 
                VoiceCommand.UNKNOWN
        }
    }
    
    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        speechRecognizer?.destroy()
    }
}

enum class VoiceCommand {
    SCAN_MESSAGE,
    CHECK_SAFETY,
    EXPLAIN_THREAT,
    HELP,
    UNKNOWN
}
