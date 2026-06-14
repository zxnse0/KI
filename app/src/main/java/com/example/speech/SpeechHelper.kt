package com.example.speech

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.util.Log
import java.util.Locale

class SpeechHelper(
    private val context: Context,
    private val onSpeechResult: (String) -> Unit,
    private val onPartialResult: (String) -> Unit,
    private val onListeningStateChanged: (Boolean) -> Unit,
    private val onError: (String) -> Unit
) : TextToSpeech.OnInitListener {

    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null
    private var isTtsReady = false
    private var currentLanguage = "en"

    init {
        initializeTts()
        initializeRecognizer()
    }

    private fun initializeTts() {
        try {
            textToSpeech = TextToSpeech(context, this)
        } catch (e: Exception) {
            Log.e("SpeechHelper", "Failed to init TTS: ${e.message}")
        }
    }

    private fun initializeRecognizer() {
        Handler(Looper.getMainLooper()).post {
            try {
                if (SpeechRecognizer.isRecognitionAvailable(context)) {
                    speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                        setRecognitionListener(object : RecognitionListener {
                            override fun onReadyForSpeech(params: Bundle?) {
                                onListeningStateChanged(true)
                            }

                            override fun onBeginningOfSpeech() {}

                            override fun onRmsChanged(rmsdB: Float) {}

                            override fun onBufferReceived(buffer: ByteArray?) {}

                            override fun onEndOfSpeech() {
                                onListeningStateChanged(false)
                            }

                            override fun onError(error: Int) {
                                val message = when (error) {
                                    SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                                    SpeechRecognizer.ERROR_CLIENT -> "Client side error"
                                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Insufficient permissions"
                                    SpeechRecognizer.ERROR_NETWORK -> "Network error"
                                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
                                    SpeechRecognizer.ERROR_NO_MATCH -> "No match found"
                                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognizer busy"
                                    SpeechRecognizer.ERROR_SERVER -> "Server error"
                                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Speech timeout"
                                    else -> "Unknown error"
                                }
                                Log.w("SpeechHelper", "SpeechRecognizer error: $message")
                                onError(message)
                                onListeningStateChanged(false)
                            }

                            override fun onResults(results: Bundle?) {
                                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                if (!matches.isNullOrEmpty()) {
                                    val normalizedResult = java.text.Normalizer.normalize(matches[0], java.text.Normalizer.Form.NFC)
                                    onSpeechResult(normalizedResult)
                                }
                                onListeningStateChanged(false)
                            }

                            override fun onPartialResults(partialResults: Bundle?) {
                                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                if (!matches.isNullOrEmpty()) {
                                    val normalizedResult = java.text.Normalizer.normalize(matches[0], java.text.Normalizer.Form.NFC)
                                    onPartialResult(normalizedResult)
                                }
                            }

                            override fun onEvent(eventType: Int, params: Bundle?) {}
                        })
                    }
                } else {
                    Log.w("SpeechHelper", "Speech recognition not available on this device")
                }
            } catch (e: Exception) {
                Log.e("SpeechHelper", "Error initializing Recognizer: ${e.message}")
            }
        }
    }

    fun setLanguage(langCode: String) {
        currentLanguage = langCode
        if (!isTtsReady || textToSpeech == null) return

        val locale = when (langCode) {
            "ko" -> Locale.KOREA
            "es" -> Locale("es", "ES")
            "ja" -> Locale.JAPAN
            "zh" -> Locale.CHINA
            else -> Locale.US
        }

        try {
            val result = textToSpeech?.setLanguage(locale)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                Log.e("SpeechHelper", "Language is not supported by TTS: $langCode")
            }
        } catch (e: Exception) {
            Log.e("SpeechHelper", "Error setting language: ${e.message}")
        }
    }

    fun startListening() {
        // Play "di di" sound effects before listening begins
        playDiDiSound()

        val speakIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            val localeStr = when (currentLanguage) {
                "ko" -> "ko-KR"
                "es" -> "es-ES"
                "ja" -> "ja-JP"
                "zh" -> "zh-CN"
                else -> "en-US"
            }
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeStr)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }

        Handler(Looper.getMainLooper()).post {
            try {
                speechRecognizer?.startListening(speakIntent) ?: run {
                    // Fallback to manual feedback or prompt if speech recognizer unavailable
                    onListeningStateChanged(true)
                }
            } catch (e: Exception) {
                Log.e("SpeechHelper", "Failed to start listening: ${e.message}")
                onError("Recognizer failed: ${e.message}")
            }
        }
    }

    fun stopListening() {
        Handler(Looper.getMainLooper()).post {
            try {
                speechRecognizer?.stopListening()
            } catch (e: Exception) {
                Log.e("SpeechHelper", "Failed to stop listening: ${e.message}")
            }
        }
    }

    fun speak(text: String) {
        if (!isTtsReady || textToSpeech == null) {
            Log.w("SpeechHelper", "TTS not ready yet")
            return
        }
        try {
            textToSpeech?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "KanResponse")
        } catch (e: Exception) {
            Log.e("SpeechHelper", "Error playing speaking: ${e.message}")
        }
    }

    fun stopSpeaking() {
        try {
            textToSpeech?.stop()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun playDiDiSound() {
        try {
            val toneGen = ToneGenerator(AudioManager.STREAM_MUSIC, 100)
            toneGen.startTone(ToneGenerator.TONE_PROP_BEEP, 100) // first "di"
            
            // Wait 150ms before the second "di"
            Handler(Looper.getMainLooper()).postDelayed({
                try {
                    toneGen.startTone(ToneGenerator.TONE_PROP_BEEP, 100) // second "di"
                    toneGen.release()
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }, 160)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isTtsReady = true
            setLanguage(currentLanguage)
        } else {
            Log.e("SpeechHelper", "TTS Initialization failed")
        }
    }

    fun release() {
        try {
            speechRecognizer?.destroy()
            textToSpeech?.stop()
            textToSpeech?.shutdown()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
