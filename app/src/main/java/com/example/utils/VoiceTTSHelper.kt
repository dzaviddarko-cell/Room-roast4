package com.example.utils

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.util.Locale

class VoiceTTSHelper(
    context: Context,
    private val onSpeakingStarted: () -> Unit,
    private val onSpeakingFinished: () -> Unit
) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    private var isInitialized = false
    private var pendingPlayText: String? = null
    private var pendingVoiceName: String? = null

    init {
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                onSpeakingStarted()
            }

            override fun onDone(utteranceId: String?) {
                onSpeakingFinished()
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                onSpeakingFinished()
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                onSpeakingFinished()
            }

            override fun onStop(utteranceId: String?, interrupted: Boolean) {
                onSpeakingFinished()
            }
        })
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isInitialized = true
            Log.d("VoiceTTSHelper", "TTS Initialized successfully")
            val text = pendingPlayText
            val voice = pendingVoiceName
            if (text != null && voice != null) {
                pendingPlayText = null
                pendingVoiceName = null
                speak(text, voice)
            }
        } else {
            Log.e("VoiceTTSHelper", "TTS Initialization failed")
        }
    }

    fun speak(text: String, voiceName: String) {
        if (!isInitialized) {
            pendingPlayText = text
            pendingVoiceName = voiceName
            return
        }

        stop()

        val instance = tts ?: return

        when (voiceName) {
            "Grizzled Cowboy" -> {
                instance.language = Locale.US
                instance.setPitch(0.55f)
                instance.setSpeechRate(0.8f)
            }
            "Sassy Assistant" -> {
                instance.language = Locale.US
                instance.setPitch(1.2f)
                instance.setSpeechRate(1.25f)
            }
            "British Butler" -> {
                instance.language = Locale.UK
                instance.setPitch(0.85f)
                instance.setSpeechRate(0.9f)
            }
            "Valley Girl" -> {
                instance.language = Locale.US
                instance.setPitch(1.35f)
                instance.setSpeechRate(1.3f)
            }
            "Angry Chef" -> {
                instance.language = Locale.US
                instance.setPitch(0.65f)
                instance.setSpeechRate(1.4f)
            }
            "Shakespearean Actor" -> {
                instance.language = Locale.UK
                instance.setPitch(0.9f)
                instance.setSpeechRate(0.75f)
            }
            else -> {
                instance.language = Locale.getDefault()
                instance.setPitch(1.0f)
                instance.setSpeechRate(1.0f)
            }
        }

        val params = android.os.Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "roast_tts")
        }
        instance.speak(text, TextToSpeech.QUEUE_FLUSH, params, "roast_tts")
    }

    fun stop() {
        if (isInitialized) {
            tts?.stop()
        }
    }

    fun shutdown() {
        tts?.shutdown()
        tts = null
    }
}
