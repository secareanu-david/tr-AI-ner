package com.google.mediapipe.examples.poselandmarker.models

import androidx.compose.ui.geometry.Offset

data class InstructionBox(
    val text: String,
    val position: Offset,
    val width: Float,
    val height: Float
)
