package com.example.audio

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.speech.tts.TextToSpeech
import android.util.Log
import java.util.Locale

/**
 * Coordinates spoken TextToSpeech step instructions with gentle non-startling alignment
 * and countdown chimes while the phone is strapped to the user's forehead or side of face.
 */
class AudioGuidanceManager(context: Context) {

  private var tts: TextToSpeech? = null
  private var ttsReady = false
  private var pendingSpeech: String? = null
  private var toneGenerator: ToneGenerator? = null

  var voiceEnabled: Boolean = true
  var chimesEnabled: Boolean = true

  init {
    try {
      toneGenerator = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 65)
    } catch (t: Throwable) {
      Log.w("AudioGuidance", "ToneGenerator unavailable", t)
    }
    try {
      tts = TextToSpeech(context.applicationContext) { status ->
        if (status == TextToSpeech.SUCCESS) {
          tts?.language = Locale.getDefault()
          tts?.setSpeechRate(0.95f)
          ttsReady = true
          pendingSpeech?.let { text ->
            pendingSpeech = null
            speak(text, interrupt = true)
          }
        }
      }
    } catch (t: Throwable) {
      Log.w("AudioGuidance", "TextToSpeech unavailable", t)
    }
  }

  fun speak(text: String, interrupt: Boolean = true) {
    if (!voiceEnabled) return
    if (!ttsReady) {
      pendingSpeech = text
      return
    }
    val mode = if (interrupt) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
    tts?.speak(text, mode, null, "vertiguide_${System.nanoTime()}")
  }

  fun playAlignedLockChime() {
    if (!chimesEnabled) return
    try {
      toneGenerator?.startTone(ToneGenerator.TONE_PROP_ACK, 160)
    } catch (_: Throwable) {
    }
  }

  fun playAdjustPromptTone() {
    if (!chimesEnabled) return
    try {
      toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 90)
    } catch (_: Throwable) {
    }
  }

  fun playCountdownTick() {
    if (!chimesEnabled) return
    try {
      toneGenerator?.startTone(ToneGenerator.TONE_PROP_PROMPT, 70)
    } catch (_: Throwable) {
    }
  }

  fun playStepCompleteChime() {
    if (!chimesEnabled) return
    try {
      toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP2, 260)
    } catch (_: Throwable) {
    }
  }

  fun stopSpeaking() {
    pendingSpeech = null
    tts?.stop()
  }

  fun release() {
    try {
      tts?.stop()
      tts?.shutdown()
    } catch (_: Throwable) {
    }
    try {
      toneGenerator?.release()
    } catch (_: Throwable) {
    }
    tts = null
    toneGenerator = null
  }
}
