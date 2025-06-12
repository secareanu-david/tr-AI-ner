package com.google.mediapipe.examples.poselandmarker.models

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class ExerciseEntry(val type: ExerciseType, val reps: Int) : Parcelable