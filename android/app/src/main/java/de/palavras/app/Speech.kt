package de.palavras.app

import android.content.Context
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

enum class Voice { NONE, BRAZIL, PORTUGAL }

class Speech(context: Context) {
    var voice by mutableStateOf(Voice.NONE)
        private set
    private var tts: TextToSpeech? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) refresh()
        }
    }

    /** Auch nach der Rückkehr in die App aufrufen, falls inzwischen eine Stimme installiert wurde. */
    fun refresh() {
        val t = tts ?: return
        voice = try {
            when {
                t.setLanguage(Locale("pt", "PT")) >= TextToSpeech.LANG_COUNTRY_AVAILABLE -> Voice.PORTUGAL
                t.setLanguage(Locale("pt", "BR")) >= TextToSpeech.LANG_AVAILABLE -> Voice.BRAZIL
                else -> Voice.NONE
            }
        } catch (_: RuntimeException) {
            Voice.NONE
        }
        t.setSpeechRate(0.9f)
    }

    fun say(text: String) {
        if (voice != Voice.NONE) tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "palavra")
    }

    fun close() {
        tts?.shutdown()
        tts = null
    }
}
