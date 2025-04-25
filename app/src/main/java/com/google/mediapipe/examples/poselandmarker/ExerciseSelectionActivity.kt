package com.google.mediapipe.examples.poselandmarker

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.widget.Button
import com.google.mediapipe.examples.poselandmarker.models.ExerciseType

class ExerciseSelectionActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_exercise_selection)
        setupExerciseButtons()
    }

    private fun setupExerciseButtons() {
        findViewById<Button>(R.id.btn_pushups).setOnClickListener {
            launchMainActivity(ExerciseType.PUSH_UPS)
        }
        findViewById<Button>(R.id.btn_squats).setOnClickListener {
            launchMainActivity(ExerciseType.SQUATS)
        }
        findViewById<Button>(R.id.btn_pullups).setOnClickListener {
            launchMainActivity(ExerciseType.PULL_UPS)
        }
    }

    private fun launchMainActivity(exerciseType: ExerciseType) {
        Intent(this, MainActivity::class.java).apply {
            putExtra("EXERCISE_TYPE", exerciseType.id)
            startActivity(this)
        }
    }
}