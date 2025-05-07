package com.google.mediapipe.examples.poselandmarker.helpers

import android.content.Context
import android.speech.tts.TextToSpeech
import android.util.Log
import java.util.*

object TtsHelper : TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private var ready = false

    /** Call once from Activity/Fragment onCreate/onViewCreated */
    fun init(context: Context) {
        if (tts == null) {
            tts = TextToSpeech(context.applicationContext, this)
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale.US
            ready = true
        } else {
            Log.e("TtsHelper", "TTS init failed: $status")
        }
    }

    /** Speak the given text if TTS is ready */
    fun speak(text: String) {
        if (!ready) return
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "TTS_ID")
    }

    /** Release TTS resources */
    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        ready = false
    }
}