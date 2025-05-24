package com.google.mediapipe.examples.poselandmarker.utils

import android.graphics.Color

object ColorUtils {
    fun blendColors(startColor: Int, endColor: Int, ratio: Float): Int {
        val inv = 1 - ratio
        val a = (Color.alpha(startColor) * inv + Color.alpha(endColor) * ratio).toInt()
        val r = (Color.red(startColor) * inv + Color.red(endColor) * ratio).toInt()
        val g = (Color.green(startColor) * inv + Color.green(endColor) * ratio).toInt()
        val b = (Color.blue(startColor) * inv + Color.blue(endColor) * ratio).toInt()
        return Color.argb(a, r, g, b)
    }
}