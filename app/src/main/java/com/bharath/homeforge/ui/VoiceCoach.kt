package com.bharath.homeforge.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

/** Says short cues with the phone's own voice, turning music down while it speaks. */
class VoiceCoach private constructor(private val context: Context) {

    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        .setAudioAttributes(attributes)
        .build()
    private val audio = context.getSystemService(AudioManager::class.java)

    private var engine: TextToSpeech? = null
    private var ready = false
    private var waiting: String? = null

    /** Speaks [text], replacing anything still being said. Silent if the phone has no speech engine. */
    fun say(text: String) {
        val tts = engine
        when {
            tts == null -> {
                waiting = text
                engine = TextToSpeech(context, ::onReady)
            }
            !ready -> waiting = text
            else -> speak(tts, text)
        }
    }

    fun stop() {
        waiting = null
        runCatching { engine?.stop() }
        audio?.abandonAudioFocusRequest(focus)
    }

    private fun onReady(status: Int) {
        val tts = engine ?: return
        if (status != TextToSpeech.SUCCESS) {
            // Try again next time: the engine may have been updating.
            tts.shutdown()
            engine = null
            return
        }
        // The cues are written in English, so an engine set to another language would mispronounce them.
        val locale = Locale.getDefault().takeIf { it.language == Locale.ENGLISH.language } ?: Locale.US
        runCatching { tts.setLanguage(locale) }
        tts.setAudioAttributes(attributes)
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) = Unit
            override fun onDone(id: String?) = release(id)

            @Deprecated("Required by the base class")
            override fun onError(id: String?) = release(id)
            override fun onError(id: String?, errorCode: Int) = release(id)
        })
        ready = true
        waiting?.let { speak(tts, it) }
        waiting = null
    }

    private fun speak(tts: TextToSpeech, text: String) {
        audio?.requestAudioFocus(focus)
        tts.playSilentUtterance(GAP_MS, TextToSpeech.QUEUE_FLUSH, "gap")
        tts.speak(text, TextToSpeech.QUEUE_ADD, null, CUE)
    }

    private fun release(id: String?) {
        if (id == CUE) audio?.abandonAudioFocusRequest(focus)
    }

    companion object {
        private const val CUE = "cue"

        /** Room for the beep that comes before some cues. */
        private const val GAP_MS = 450L

        @Volatile
        private var instance: VoiceCoach? = null

        fun get(context: Context): VoiceCoach =
            instance ?: synchronized(this) { instance ?: VoiceCoach(context.applicationContext).also { instance = it } }
    }
}
