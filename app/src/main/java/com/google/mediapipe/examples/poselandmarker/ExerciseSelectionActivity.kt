package com.google.mediapipe.examples.poselandmarker

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.view.View
import android.view.animation.AnimationUtils
import android.widget.Button
import android.widget.ImageButton
import android.widget.LinearLayout
import com.google.mediapipe.examples.poselandmarker.models.ExerciseType

class ExerciseSelectionActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_exercise_selection)

        val fadeIn = AnimationUtils.loadAnimation(this, R.anim.fade_in)

        val workoutBtn = findViewById<ImageButton>(R.id.workout_btn)
        val pushUpsBtn = findViewById<ImageButton>(R.id.pushups_btn)
        val squatsBtn  = findViewById<ImageButton>(R.id.squats_btn)
        val pullUpsBtn = findViewById<ImageButton>(R.id.pullups_btn)
        val bicepCurlsBtn = findViewById<ImageButton>(R.id.bicep_curls_btn)
        val tricepsExtensionsBtn = findViewById<ImageButton>(R.id.triceps_extensions_btn)

        val workoutOptionsContainer = findViewById<LinearLayout>(R.id.workout_options_container)
        val easyWorkoutBtn = findViewById<Button>(R.id.easy_workout_btn)
        val advancedWorkoutBtn = findViewById<Button>(R.id.advanced_workout_btn)
        val customWorkoutBtn = findViewById<Button>(R.id.custom_workout_btn)

        listOf(workoutBtn, pushUpsBtn, squatsBtn, pullUpsBtn, bicepCurlsBtn, tricepsExtensionsBtn).forEach { btn ->
            btn.startAnimation(fadeIn)
        }

        workoutBtn.setOnClickListener {
            workoutBtn.visibility = View.GONE
            workoutOptionsContainer.visibility = View.VISIBLE
        }

        easyWorkoutBtn.setOnClickListener {
            launchInfoActivity(ExerciseType.EASY_WORKOUT)
        }

        advancedWorkoutBtn.setOnClickListener {
            launchInfoActivity(ExerciseType.ADVANCED_WORKOUT)
        }

        customWorkoutBtn.setOnClickListener {
            launchInfoActivity(ExerciseType.CUSTOM_WORKOUT)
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