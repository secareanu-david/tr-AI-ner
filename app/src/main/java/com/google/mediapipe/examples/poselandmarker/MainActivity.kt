package com.google.mediapipe.examples.poselandmarker

import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import androidx.activity.viewModels
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.mediapipe.examples.poselandmarker.ExerciseInfoActivity.Companion.EXTRA_EXERCISE_LIST
import com.google.mediapipe.examples.poselandmarker.databinding.ActivityMainBinding
import com.google.mediapipe.examples.poselandmarker.helpers.TtsHelper
import com.google.mediapipe.examples.poselandmarker.models.ExerciseEntry
import com.google.mediapipe.examples.poselandmarker.models.ExerciseType

class MainActivity : AppCompatActivity() {
    private lateinit var activityMainBinding: ActivityMainBinding
    val viewModel : MainViewModel by viewModels()
    private lateinit var navController: NavController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN
        window.setFlags(
            WindowManager.LayoutParams.FLAG_FULLSCREEN,
            WindowManager.LayoutParams.FLAG_FULLSCREEN
        )

        activityMainBinding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(activityMainBinding.root)

        val exerciseId = intent.getIntExtra("EXERCISE_TYPE", 0)
        val exerciseType = ExerciseType.fromId(exerciseId)
        viewModel.setExerciseType(exerciseType)

        val entries = intent.getParcelableArrayListExtra<ExerciseEntry>(EXTRA_EXERCISE_LIST)
        entries?.let { viewModel.setExerciseList(it) }

        TtsHelper.init(applicationContext)

        viewModel.currentInstruction.observe(this) { instr ->
            activityMainBinding.instructionText.text = instr
            activityMainBinding.instructionBar.visibility =
                if (instr.isNullOrBlank()) View.GONE else View.VISIBLE
        }

        // Set up navigation
        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.fragment_container) as NavHostFragment
        navController = navHostFragment.navController

        // Connect BottomNavigationView with NavController
        findViewById<BottomNavigationView>(R.id.navigation).setupWithNavController(navController)

    }

    override fun onBackPressed() {
        super.onBackPressed()
        val intent = Intent(this, ExerciseInfoActivity::class.java).apply {
            putExtra("EXERCISE_TYPE", intent?.getStringExtra("EXERCISE_TYPE"))
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        startActivity(intent)
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        TtsHelper.shutdown()

    }
}