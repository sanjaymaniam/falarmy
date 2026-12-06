package com.foss.clock.ui.theme

import android.content.Context
import android.os.VibrationEffect
import android.os.VibratorManager

/**
 * Pixel 10 Pro X-axis linear haptic motor helpers using VibrationEffect.Composition.
 */
class PixelHaptics(context: Context) {
    private val vibrator = context.getSystemService(VibratorManager::class.java).defaultVibrator

    fun wheelTick() = compose {
        addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.35f)
    }

    fun buttonClick() = compose {
        addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.6f)
    }

    fun stepRegistered() = compose {
        addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.7f)
    }

    fun missionComplete() = compose {
        addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, 0.8f)
        addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.9f, 40)
    }

    fun error() = compose {
        addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.9f)
        addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.9f, 80)
    }

    private inline fun compose(block: VibrationEffect.Composition.() -> Unit) {
        if (!vibrator.hasVibrator()) return
        val effect = VibrationEffect.startComposition().apply(block).compose()
        vibrator.vibrate(effect)
    }
}
