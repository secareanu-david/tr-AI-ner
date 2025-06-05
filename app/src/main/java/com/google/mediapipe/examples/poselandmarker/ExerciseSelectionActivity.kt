package com.google.mediapipe.examples.poselandmarker

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.widget.Button
import android.view.animation.AnimationUtils
import com.google.mediapipe.examples.poselandmarker.models.ExerciseType

class ExerciseSelectionActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_exercise_selection)

        // Load fade-in animation
        val fadeIn = AnimationUtils.loadAnimation(this, R.anim.fade_in)

        // Find buttons
        val workoutBtn = findViewById<Button>(R.id.btn_workout)
        val pushUpsBtn = findViewById<Button>(R.id.btn_pushups)
        val squatsBtn  = findViewById<Button>(R.id.btn_squats)
        val pullUpsBtn = findViewById<Button>(R.id.btn_pullups)
        val bicepCurlsBtn = findViewById<Button>(R.id.btn_bicep_curls)

        // Start the fade-in on each
        listOf(workoutBtn,pushUpsBtn, squatsBtn, pullUpsBtn, bicepCurlsBtn).forEach { btn ->
            btn.startAnimation(fadeIn)
        }

        // Set up click listeners to go to info screen
        workoutBtn.setOnClickListener {
            launchInfoActivity(ExerciseType.WORKOUT)
        }
        pushUpsBtn.setOnClickListener {
            launchInfoActivity(ExerciseType.PUSH_UPS)
        }
        squatsBtn.setOnClickListener {
            launchInfoActivity(ExerciseType.SQUATS)
        }
        pullUpsBtn.setOnClickListener {
            launchInfoActivity(ExerciseType.PULL_UPS)
        }
        bicepCurlsBtn.setOnClickListener {
            launchInfoActivity(ExerciseType.BICEP_CURLS)
        }
    }

    private fun launchInfoActivity(exerciseType: ExerciseType) {
        Intent(this, ExerciseInfoActivity::class.java).apply {
            putExtra(ExerciseInfoActivity.EXTRA_EXERCISE_TYPE, exerciseType.id)
            startActivity(this)
        }
    }
}