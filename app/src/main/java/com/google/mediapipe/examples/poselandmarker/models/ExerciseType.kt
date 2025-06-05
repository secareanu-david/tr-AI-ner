package com.google.mediapipe.examples.poselandmarker.models

enum class ExerciseType(val id: Int, val displayName: String) {
    PUSH_UPS(0, "Push Ups"),
    SQUATS(1, "Squats"),
    PULL_UPS(2, "Pull Ups"),
    BICEP_CURLS(3, "Bicep Curls"),
    WORKOUT(4, "Workout");

    companion object {
        fun fromId(id: Int) = values().first { it.id == id }
    }

    /** Start‐position target angles (standing up / arms straight). */
    fun getStartTargetAngle(joint: String): Float = when (this) {
        PUSH_UPS -> when (joint) {
            "elbow"    -> 170f
            "shoulder" -> 70f
            else       -> 180f
        }
        SQUATS -> when (joint) {
            "knee" -> 180f
            "hip"  -> 180f
            else   -> 180f
        }
        PULL_UPS -> when (joint) {
            "elbow"    -> 140f
            "shoulder" -> 160f
            else       -> 180f
        }
        BICEP_CURLS -> when (joint) {
            "elbow"    -> 170f
            "shoulder" -> 0f
            else       -> 180f
        }
        WORKOUT -> when (joint) {
            "elbow"    -> 180f
            "shoulder" -> 60f
            "knee"     -> 180f
            "hip"      -> 180f
            else       -> 180f
        }
    }

    /** Finish‐position target angles (top of curl / bottom of squat / lowest push-up). */
    fun getFinishTargetAngle(joint: String): Float = when (this) {
        PUSH_UPS -> when (joint) {
            "elbow"    -> 65f
            "shoulder" -> 20f
            else       -> 180f
        }
        SQUATS -> when (joint) {
            "knee" -> 90f
            "hip"  -> 70f
            else   -> 180f
        }
        PULL_UPS -> when (joint) {
            "elbow"    -> 60f
            "shoulder" -> 75f
            else       -> 180f
        }
        BICEP_CURLS -> when (joint) {
            "elbow"    -> 40f
            "shoulder" -> 10f
            else       -> 180f
        }
        WORKOUT -> when (joint) {
            "elbow"    -> 90f
            "shoulder" -> 10f
            "knee"     -> 90f
            "hip"      -> 70f
            else       -> 180f
        }
    }
}
