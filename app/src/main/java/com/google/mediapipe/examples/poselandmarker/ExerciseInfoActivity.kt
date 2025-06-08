package com.google.mediapipe.examples.poselandmarker

import android.content.Intent
import android.os.Bundle
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.mediapipe.examples.poselandmarker.models.ExerciseType

class ExerciseInfoActivity : AppCompatActivity() {
    companion object {
        const val EXTRA_EXERCISE_TYPE = "EXERCISE_TYPE"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.quick_info)

        // Retrieve selected type
        val typeId = intent.getIntExtra(EXTRA_EXERCISE_TYPE, -1)
        val exerciseType = ExerciseType.fromId(typeId)

        // Views
        val titleText = findViewById<TextView>(R.id.title_text)
        val imageView = findViewById<ImageView>(R.id.exercise_image)
        val nextBtn = findViewById<ImageButton>(R.id.next_button)

        // Set title and image based on exercise
        titleText.text = exerciseType.displayName
        imageView.setImageResource(getImageForType(exerciseType))

        // Next: launch MainActivity
        nextBtn.setOnClickListener {
            val intent = Intent(this, MainActivity::class.java).apply {
                putExtra("EXERCISE_TYPE", typeId)
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            startActivity(intent)
        }
    }

    private fun getImageForType(type: ExerciseType): Int = when (type) {
        ExerciseType.PULL_UPS    -> R.drawable.hanging_man
        ExerciseType.BICEP_CURLS -> R.drawable.standing_man
        ExerciseType.SQUATS      -> R.drawable.standing_man
        ExerciseType.PUSH_UPS    -> R.drawable.pushups_man
        ExerciseType.WORKOUT -> R.drawable.standing_man
    }
}