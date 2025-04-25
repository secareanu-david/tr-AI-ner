package com.google.mediapipe.examples.poselandmarker

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.widget.Button

class ExerciseSelectionActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_exercise_selection)

        setupExerciseButtons()
    }

    private fun setupExerciseButtons() {
        findViewById<Button>(R.id.btn_pushups).setOnClickListener { launchMainActivity() }
        findViewById<Button>(R.id.btn_squats).setOnClickListener { launchMainActivity() }
        findViewById<Button>(R.id.btn_pullups).setOnClickListener { launchMainActivity() }
    }

    private fun launchMainActivity() {
        startActivity(Intent(this, MainActivity::class.java))
    }
}