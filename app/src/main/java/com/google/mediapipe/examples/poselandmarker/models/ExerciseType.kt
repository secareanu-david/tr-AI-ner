package com.google.mediapipe.examples.poselandmarker.models

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
enum class ExerciseType(val id: Int, val displayName: String) : Parcelable {
    PUSH_UPS(0, "Push Ups"),
    SQUATS(1, "Squats"),
    PULL_UPS(2, "Pull Ups"),
    BICEP_CURLS(3, "Bicep Curls"),
    TRICEPS_EXTENSIONS(4, "Triceps Extensions"),
    EASY_WORKOUT(5, "Easy Workout"),
    ADVANCED_WORKOUT(6, "Advanced Workout"),
    CUSTOM_WORKOUT(7, "Custom Workout");

    companion object {
        fun fromId(id: Int) = values().first { it.id == id }
    }

    /** Start‐position target angles (standing up / arms straight). */
    fun getStartTargetAngle(joint: String): Float = when (this) {
        PUSH_UPS -> when (joint) {
            "elbow"    -> 170f
            "shoulder" -> 60f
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
        TRICEPS_EXTENSIONS -> when (joint) {
            "elbow"    -> 50f
            "shoulder" -> 10f
            else       -> 180f
        }

        EASY_WORKOUT -> when (joint){
            "shoulder" -> 180f
            else -> 180f
        }
        ADVANCED_WORKOUT -> when (joint){
            "shoulder" -> 180f
            else -> 180f
        }
        CUSTOM_WORKOUT -> when (joint){
            "shoulder" -> 180f
            else -> 180f
        }
    }

    /** Finish‐position target angles (top of curl / bottom of squat / lowest push-up). */
    fun getFinishTargetAngle(joint: String): Float = when (this) {
        PUSH_UPS -> when (joint) {
            "elbow"    -> 80f
            "shoulder" -> 10f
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

        TRICEPS_EXTENSIONS -> when (joint) {
            "elbow"    -> 170f
            "shoulder" -> 20f
            "knee" -> 160f
            "hip" -> 150f
            else       -> 180f
        }
        EASY_WORKOUT -> when (joint) {
            "shoulder"    -> 180f
            else       -> 180f
        }
        ADVANCED_WORKOUT -> when (joint) {
            "shoulder"    -> 180f
            else       -> 180f
        }
        CUSTOM_WORKOUT -> when (joint) {
            "shoulder"    -> 180f
            else       -> 180f
        }
    }
}
