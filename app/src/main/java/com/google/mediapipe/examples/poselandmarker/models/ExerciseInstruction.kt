package com.google.mediapipe.examples.poselandmarker.models

data class ExerciseInstruction(
    val joint: String,
    val currentAngle: Float,
    val targetAngle: Float
)