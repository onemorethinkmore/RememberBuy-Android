package com.example.util

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

@Stable
class VoiceSpeechController(
    val isListening: Boolean,
    val partialText: String,
    val rmsLevel: Float,
    private val onStart: () -> Unit,
    private val onStop: () -> Unit
) {
    fun toggleListening() {
        if (isListening) onStop() else onStart()
    }

    fun startListening() = onStart()
    fun stopListening() = onStop()
}

@Composable
fun rememberVoiceSpeechController(
    lang: AppLanguage,
    voiceLocaleTag: String? = null,
    onResult: (String) -> Unit,
    onError: (String) -> Unit
): VoiceSpeechController {
    val context = LocalContext.current
    val currentLang by rememberUpdatedState(lang)
    val currentVoiceLocaleTag by rememberUpdatedState(voiceLocaleTag)
    val currentOnResult by rememberUpdatedState(onResult)
    val currentOnError by rememberUpdatedState(onError)

    var isListening by remember { mutableStateOf(false) }
    var partialText by remember { mutableStateOf("") }
    var rmsLevel by remember { mutableFloatStateOf(0f) }

    val recognizerHolder = remember { arrayOfNulls<SpeechRecognizer>(1) }

    val intentSpeechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        isListening = false
        partialText = ""
        rmsLevel = 0f
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val text = matches?.firstOrNull()?.trim().orEmpty()
            if (text.isNotEmpty()) {
                currentOnResult(text)
            } else {
                currentOnError(Strings.voiceNoSpeech(currentLang))
            }
        }
    }

    fun buildRecognizerIntent(language: AppLanguage): Intent {
        // 粵語 zh-HK／普通話 zh-CN／英文 en-US；未揀就跟 App 語言
        val localeTag = currentVoiceLocaleTag ?: if (language == AppLanguage.EN) "en-US" else "zh-HK"
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_PROMPT, Strings.voiceListening(language))
        }
    }

    fun launchSystemSpeechDialog() {
        try {
            isListening = true
            intentSpeechLauncher.launch(buildRecognizerIntent(currentLang))
        } catch (_: ActivityNotFoundException) {
            isListening = false
            currentOnError(Strings.voiceUnavailable(currentLang))
        } catch (_: Exception) {
            isListening = false
            currentOnError(Strings.voiceUnavailable(currentLang))
        }
    }

    fun startNativeSpeechRecognizer() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            launchSystemSpeechDialog()
            return
        }

        try {
            recognizerHolder[0]?.destroy()
            val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
            recognizerHolder[0] = recognizer

            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    isListening = true
                    partialText = ""
                }

                override fun onBeginningOfSpeech() {}

                override fun onRmsChanged(rmsdB: Float) {
                    rmsLevel = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                }

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    rmsLevel = 0f
                }

                override fun onError(error: Int) {
                    isListening = false
                    partialText = ""
                    rmsLevel = 0f
                    when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                            currentOnError(Strings.voiceNoSpeech(currentLang))
                        }
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                            currentOnError(Strings.voicePermissionNeeded(currentLang))
                        }
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
                            recognizer.cancel()
                        }
                        else -> {
                            // Fallback to system recognition intent if direct service failed
                            launchSystemSpeechDialog()
                        }
                    }
                }

                override fun onResults(results: Bundle?) {
                    isListening = false
                    rmsLevel = 0f
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val spoken = matches?.firstOrNull()?.trim().orEmpty()
                    partialText = ""
                    if (spoken.isNotEmpty()) {
                        currentOnResult(spoken)
                    } else {
                        currentOnError(Strings.voiceNoSpeech(currentLang))
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val live = matches?.firstOrNull()?.trim().orEmpty()
                    if (live.isNotEmpty()) {
                        partialText = live
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            isListening = true
            recognizer.startListening(buildRecognizerIntent(currentLang))
        } catch (_: Exception) {
            isListening = false
            launchSystemSpeechDialog()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startNativeSpeechRecognizer()
        } else {
            currentOnError(Strings.voicePermissionNeeded(currentLang))
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                recognizerHolder[0]?.destroy()
            } catch (_: Exception) {
            }
            recognizerHolder[0] = null
        }
    }

    return VoiceSpeechController(
        isListening = isListening,
        partialText = partialText,
        rmsLevel = rmsLevel,
        onStart = {
            val hasPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED

            if (hasPermission) {
                startNativeSpeechRecognizer()
            } else {
                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        },
        onStop = {
            try {
                recognizerHolder[0]?.stopListening()
            } catch (_: Exception) {
                isListening = false
                partialText = ""
                rmsLevel = 0f
            }
        }
    )
}
