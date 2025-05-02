package com.google.mediapipe.examples.poselandmarker.helpers

import androidx.compose.ui.geometry.Offset
import com.google.mediapipe.examples.poselandmarker.models.ExerciseType
import com.google.mediapipe.examples.poselandmarker.models.InstructionBox

object ExerciseHelper {

    /** Joint index → human-readable name. */
    fun jointNameForIndex(b: Int): String = when (b) {
        13, 14 -> "Elbow"
        25, 26 -> "Knee"
        11, 12 -> "Shoulder"
        23, 24 -> "Hip"
        else   -> "Joint"
    }

    /** Target angles per exercise & joint. */
    fun getTargetAngle(ex: ExerciseType, joint: String): Float = when (ex) {
        ExerciseType.PUSH_UPS -> when (joint.lowercase()) {
            "elbow"    -> 90f
            "shoulder" -> 160f
            else       -> 180f
        }
        ExerciseType.SQUATS -> when (joint.lowercase()) {
            "knee" -> 90f
            "hip"  -> 140f
            else   -> 180f
        }
        ExerciseType.PULL_UPS -> when (joint.lowercase()) {
            "elbow"    -> 90f
            "shoulder" -> 45f
            else       -> 180f
        }
    }

    fun getTargetAngleForConnection(ex: ExerciseType, conn: Set<Int>) =
        when {
            conn.any { it in listOf(13, 14) } -> getTargetAngle(ex, "elbow")
            conn.any { it in listOf(25, 26) } -> getTargetAngle(ex, "knee")
            conn.any { it in listOf(11, 12) } -> getTargetAngle(ex, "shoulder")
            conn.any { it in listOf(23, 24) } -> getTargetAngle(ex, "hip")
            else                              -> 180f
        }

    /** Joints to track per exercise: (first, mid, end). */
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
    }

    fun getMaxDeviation(ex: ExerciseType) = when (ex) {
        ExerciseType.PUSH_UPS -> 30f
        ExerciseType.SQUATS  -> 25f
        ExerciseType.PULL_UPS-> 20f
    }

    /** Returns instruction text and a bounding box. */
    fun giveInstructions(
        angles: List<Triple<String, Float, Offset>>,
        ex: ExerciseType
    ): Pair<String, InstructionBox> {
        val lines = mutableListOf<String>()
        val threshold = 10f
        angles.forEach { (name, angle, _) ->
            val joint = name.split(" ").last().lowercase()
            val target = getTargetAngle(ex, joint)
            when {
                angle < target - threshold -> lines += "Straighten your $joint"
                angle > target + threshold -> lines += "Bend your $joint"
            }
        }
        if (lines.isEmpty()) lines += "Good form!"
        val text = lines.joinToString("\n")
        val box = InstructionBox(
            text    = text,
            position= Offset(50f, 150f),
            width   = 500f,
            height  = 100f + lines.size * 45f
        )
        return text to box
    }
}