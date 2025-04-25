package com.google.mediapipe.examples.poselandmarker.helpers

import com.google.mediapipe.examples.poselandmarker.models.ExerciseType

object ExerciseHelper {
    fun getTargetAngle(exerciseType: ExerciseType, joint: String): Float {
        return when (exerciseType) {
            ExerciseType.PUSH_UPS -> when (joint) {
                "elbow" -> 90f
                "shoulder" -> 180f
                else -> 180f
            }
            ExerciseType.SQUATS -> when (joint) {
                "knee" -> 90f
                "hip" -> 160f
                else -> 180f
            }
            ExerciseType.PULL_UPS -> when (joint) {
                "elbow" -> 90f
                "shoulder" -> 45f
                else -> 180f
            }
        }
    }

    fun getRelevantJoints(exerciseType: ExerciseType): List<Triple<Int, Int, Int>> {
        return when (exerciseType) {
            ExerciseType.PUSH_UPS -> listOf(
                Triple(11, 13, 15), // Left elbow
                Triple(12, 14, 16), // Right elbow
                Triple(23, 11, 13), // Left shoulder
                Triple(24, 12, 14)  // Right shoulder
            )
            ExerciseType.SQUATS -> listOf(
                Triple(23, 25, 27), // Left knee
                Triple(24, 26, 28), // Right knee
                Triple(11, 23, 25), // Left hip
                Triple(12, 24, 26)  // Right hip
            )
            ExerciseType.PULL_UPS -> listOf(
                Triple(11, 13, 15), // Left elbow
                Triple(12, 14, 16), // Right elbow
                Triple(23, 11, 13), // Left shoulder
                Triple(24, 12, 14)  // Right shoulder
            )
        }
    }

    fun getTargetAngleForConnection(exercise: ExerciseType, connection: Set<Int>): Float {
        return when {
            connection.contains(13) || connection.contains(14) -> getTargetAngle(exercise, "elbow")
            connection.contains(25) || connection.contains(26) -> getTargetAngle(exercise, "knee")
            connection.contains(11) || connection.contains(12) -> getTargetAngle(exercise, "shoulder")
            connection.contains(23) || connection.contains(24) -> getTargetAngle(exercise, "hip")
            else -> 180f
        }
    }

    fun getTargetAngleForJoint(exercise: ExerciseType, jointIndex: Int): Float {
        return when (jointIndex) {
            13, 14 -> getTargetAngle(exercise, "elbow")
            25, 26 -> getTargetAngle(exercise, "knee")
            11, 12 -> getTargetAngle(exercise, "shoulder")
            23, 24 -> getTargetAngle(exercise, "hip")
            else -> 180f
        }
    }

    fun getMaxDeviation(exercise: ExerciseType, connection: Set<Int>): Float {
        return when (exercise) {
            ExerciseType.PUSH_UPS -> 30f
            ExerciseType.SQUATS -> 25f
            ExerciseType.PULL_UPS -> 20f
        }
    }
}