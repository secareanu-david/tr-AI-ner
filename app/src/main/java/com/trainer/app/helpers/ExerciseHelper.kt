package com.trainer.app.helpers

import androidx.compose.ui.geometry.Offset
import com.trainer.app.models.ExerciseType
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import kotlin.math.abs

object ExerciseHelper {
    /** Joint index → human-readable name. */
    fun jointNameForIndex(b: Int): String = when (b) {
        13, 14 -> "elbow"
        25, 26 -> "knee"
        11, 12 -> "shoulder"
        23, 24 -> "hip"
        else   -> "joint"
    }

    /** Which triples to track per exercise. */
    fun getRelevantJoints(ex: ExerciseType) = when (ex) {
        ExerciseType.PUSH_UPS -> listOf(
            Triple(11, 13, 15), Triple(12, 14, 16),  // elbows
            Triple(23, 11, 13), Triple(24, 12, 14)   // shoulders
        )
        ExerciseType.SQUATS -> listOf(
            Triple(23, 25, 27), Triple(24, 26, 28),  // knees
            Triple(11, 23, 25), Triple(12, 24, 26)   // hips
        )
        ExerciseType.PULL_UPS -> listOf(
            Triple(11, 13, 15), Triple(12, 14, 16),  // elbows
            Triple(23, 11, 13), Triple(24, 12, 14)   // shoulders
        )
        ExerciseType.BICEP_CURLS -> listOf(
            Triple(11, 13, 15), Triple(12, 14, 16)   // elbows
        )
        ExerciseType.TRICEPS_EXTENSIONS -> listOf(
            Triple(11, 13, 15), Triple(12, 14, 16)   // elbows
        )
        ExerciseType.EASY_WORKOUT, ExerciseType.ADVANCED_WORKOUT, ExerciseType.CUSTOM_WORKOUT -> listOf(
            Triple(23, 11, 13), Triple(24, 12, 14),
            Triple(11, 13, 15), Triple(12, 14, 16),
            Triple(23, 25, 27), Triple(24, 26, 28),
            Triple(11, 23, 25), Triple(12, 24, 26)
        )
    }

    /** How much angle deviation we tolerate. */
    fun getMaxDeviation(ex: ExerciseType) = when (ex) {
        ExerciseType.PUSH_UPS    -> 30f
        ExerciseType.SQUATS      -> 25f
        ExerciseType.PULL_UPS    -> 20f
        ExerciseType.BICEP_CURLS -> 25f
        ExerciseType.TRICEPS_EXTENSIONS -> 25f
        ExerciseType.EASY_WORKOUT, ExerciseType.ADVANCED_WORKOUT, ExerciseType.CUSTOM_WORKOUT -> 30f // mock value
    }

    /** Finish‐position target angle for a single connection (used for coloring). */
    fun getFinishTargetAngleForConnection(
        ex: ExerciseType,
        conn: Set<Int>
    ): Float {
        val name = jointNameForIndex(conn.first { it in listOf(11,12,13,14,23,24,25,26) })
        return ex.getFinishTargetAngle(name)
    }

    fun getStartTargetAngleForConnection(
        ex: ExerciseType,
        conn: Set<Int>
    ): Float {
        val name = jointNameForIndex(conn.first { it in listOf(11,12,13,14,23,24,25,26) })
        return ex.getStartTargetAngle(name)
    }

    fun getFirstInstruction(
        angles: List<Triple<String, Float, Offset>>,
        ex: ExerciseType,
        inStartPhase: Boolean
    ): String {
        val threshold = getMaxDeviation(ex)
        val targetFn = if (inStartPhase)
            { joint: String -> ex.getStartTargetAngle(joint) }
        else
            { joint: String -> ex.getFinishTargetAngle(joint) }

        for ((name, angle, _) in angles) {
            val joint = name.lowercase()
            val target = targetFn(joint)
            if (angle < target - threshold) return "Straighten your $joint"
            if (angle > target + threshold) return "Bend your $joint"
        }
        return if (inStartPhase) "Start the exercise" else "Good Form! Go back to starting position"
    }

    fun getTorsoOrientation(
        hip: NormalizedLandmark,
        shoulder: NormalizedLandmark
    ): String {
        val dx = shoulder.x() - hip.x()
        val dy = shoulder.y() - hip.y()
        return if (abs(dx) > abs(dy) * 1.2f) {
            "HORIZONTAL"
        } else {
            "VERTICAL"
        }
    }
}
