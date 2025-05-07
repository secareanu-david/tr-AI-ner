package com.google.mediapipe.examples.poselandmarker

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.widget.Button
import com.google.mediapipe.examples.poselandmarker.models.ExerciseType
import android.view.animation.AnimationUtils

class ExerciseSelectionActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_exercise_selection)

        // Load fade-in animation
        val fadeIn = AnimationUtils.loadAnimation(this, R.anim.fade_in)

        // Find buttons
        val pushUpsBtn = findViewById<Button>(R.id.btn_pushups)
        val squatsBtn  = findViewById<Button>(R.id.btn_squats)
        val pullUpsBtn = findViewById<Button>(R.id.btn_pullups)
        val bicepCurlsBtn = findViewById<Button>(R.id.btn_bicep_curls)

        // Start the fade-in on each
        listOf(pushUpsBtn, squatsBtn, pullUpsBtn, bicepCurlsBtn).forEach { btn ->
            btn.startAnimation(fadeIn)
        }

        // Set up click listeners
        pushUpsBtn.setOnClickListener {
            launchMainActivity(ExerciseType.PUSH_UPS)
        }
        squatsBtn.setOnClickListener {
            launchMainActivity(ExerciseType.SQUATS)
        }
        pullUpsBtn.setOnClickListener {
            launchMainActivity(ExerciseType.PULL_UPS)
        }
        bicepCurlsBtn.setOnClickListener(){
            launchMainActivity(ExerciseType.BICEP_CURLS)
        }
    }

    private fun launchMainActivity(exerciseType: ExerciseType) {
        Intent(this, MainActivity::class.java).apply {
            putExtra("EXERCISE_TYPE", exerciseType.id)
            startActivity(this)
        }
    }
}