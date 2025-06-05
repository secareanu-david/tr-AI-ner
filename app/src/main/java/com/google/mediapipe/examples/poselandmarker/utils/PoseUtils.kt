package com.google.mediapipe.examples.poselandmarker.utils

import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import kotlin.math.acos
import kotlin.math.pow
import kotlin.math.sqrt


object PoseUtils {
    fun calculateAngle(f: NormalizedLandmark, m: NormalizedLandmark, e: NormalizedLandmark): Float {
        val v1x = f.x() - m.x(); val v1y = f.y() - m.y()
        val v2x = e.x() - m.x(); val v2y = e.y() - m.y()
        val dot = v1x * v2x + v1y * v2y
        val mag1 = sqrt(v1x.pow(2) + v1y.pow(2))
        val mag2 = sqrt(v2x.pow(2) + v2y.pow(2))
        if (mag1 < 1e-3 || mag2 < 1e-3) return 0f
        return Math.toDegrees(acos((dot / (mag1 * mag2)).coerceIn(-1f, 1f)).toDouble()).toFloat()
    }

    fun calculateAllAngles(
        landmarks: List<NormalizedLandmark>,
        relevantJoints: List<Triple<Int, Int, Int>>
    ): Map<Set<Int>, Float> {
        return relevantJoints.flatMap { (a, b, c) ->
            val angle = calculateAngle(landmarks[a], landmarks[b], landmarks[c])
            listOf(setOf(a, b) to angle, setOf(b, c) to angle)
        }.toMap()
    }

}