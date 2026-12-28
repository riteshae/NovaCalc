package com.example.data

import android.content.Context
import android.media.AudioManager
import android.view.HapticFeedbackConstants
import android.view.View

class FeedbackHelper(private val context: Context) {
    private val audioManager by lazy {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    fun performKeyFeedback(
        view: View,
        hapticsEnabled: Boolean,
        soundEnabled: Boolean,
        isHeavy: Boolean = false
    ) {
        if (hapticsEnabled) {
            val flag = if (isHeavy) {
                HapticFeedbackConstants.CONTEXT_CLICK
            } else {
                HapticFeedbackConstants.KEYBOARD_TAP
            }
            view.performHapticFeedback(flag)
        }
        if (soundEnabled) {
            audioManager?.playSoundEffect(AudioManager.FX_KEY_CLICK, 0.35f)
        }
    }
}
