package com.google.mediapipe.examples.poselandmarker.models

enum class ExerciseType(val id: Int) {
    PUSH_UPS(0),
    SQUATS(1),
    PULL_UPS(2),
    BICEP_CURLS(3);

    companion object {
        fun fromId(id: Int) = values().first { it.id == id }
    }

    /** Human‐readable joint names */
    private fun joints() = listOf("elbow", "shoulder", "hip", "knee")

    /** Start‐position target angles (standing up / arms straight). */
    fun getStartTargetAngle(joint: String): Float = when (this) {
        PUSH_UPS -> when (joint) {
            "elbow"    -> 180f
            "shoulder" -> 60f
            else       -> 180f
        }
        SQUATS -> when (joint) {
            "knee" -> 180f
            "hip"  -> 180f
            else   -> 180f
        }
        PULL_UPS -> when (joint) {
            "elbow"    -> 180f
            "shoulder" -> 0f
            else       -> 180f
        }
        BICEP_CURLS -> when (joint) {
            "elbow"    -> 170f
            "shoulder" -> 0f
            else       -> 180f
        }
    }

    /** Finish‐position target angles (top of curl / bottom of squat / lowest push-up). */
    fun getFinishTargetAngle(joint: String): Float = when (this) {
        PUSH_UPS -> when (joint) {
            "elbow"    -> 90f
            "shoulder" -> 10f
            else       -> 180f
        }
        SQUATS -> when (joint) {
            "knee" -> 90f
            "hip"  -> 140f
            else   -> 180f
        }
        PULL_UPS -> when (joint) {
            "elbow"    -> 90f
            "shoulder" -> 45f
            else       -> 180f
        }
        BICEP_CURLS -> when (joint) {
            "elbow"    -> 40f   // arm curled close to chest
            "shoulder" -> 10f   // slight shoulder movement
            else       -> 180f
        }
    }
}
