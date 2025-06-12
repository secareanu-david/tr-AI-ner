package com.google.mediapipe.examples.poselandmarker

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.view.animation.AnimationUtils
import android.widget.ImageButton
import com.google.mediapipe.examples.poselandmarker.models.ExerciseType

class ExerciseSelectionActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_exercise_selection)

        // Load fade-in animation
        val fadeIn = AnimationUtils.loadAnimation(this, R.anim.fade_in)

        // Find buttons
        val workoutBtn = findViewById<ImageButton>(R.id.workout_btn)
        val pushUpsBtn = findViewById<ImageButton>(R.id.pushups_btn)
        val squatsBtn  = findViewById<ImageButton>(R.id.squats_btn)
        val pullUpsBtn = findViewById<ImageButton>(R.id.pullups_btn)
        val bicepCurlsBtn = findViewById<ImageButton>(R.id.bicep_curls_btn)
        val tricepsExtensionsBtn = findViewById<ImageButton>(R.id.triceps_extensions_btn)

        // Start the fade-in on each
        listOf(workoutBtn,pushUpsBtn, squatsBtn, pullUpsBtn, bicepCurlsBtn, tricepsExtensionsBtn).forEach { btn ->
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
        tricepsExtensionsBtn.setOnClickListener {
            launchInfoActivity(ExerciseType.TRICEPS_EXTENSIONS)
        }
    }

    private fun launchInfoActivity(exerciseType: ExerciseType) {
        Intent(this, ExerciseInfoActivity::class.java).apply {
            putExtra(ExerciseInfoActivity.EXTRA_EXERCISE_TYPE, exerciseType.id)
            startActivity(this)
        }
    }
}