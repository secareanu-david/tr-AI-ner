package com.google.mediapipe.examples.poselandmarker.models

enum class ExerciseType(val id: Int) {
    PUSH_UPS(0),
    SQUATS(1),
    PULL_UPS(2);

    companion object {
        fun fromId(id: Int) = values().first { it.id == id }
    }
}