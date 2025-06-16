package com.google.mediapipe.examples.poselandmarker

import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.mediapipe.examples.poselandmarker.models.ExerciseEntry
import com.google.mediapipe.examples.poselandmarker.models.ExerciseType
import com.google.android.material.slider.Slider

class ExerciseInfoActivity : AppCompatActivity() {
    companion object {
        const val EXTRA_EXERCISE_TYPE = "EXERCISE_TYPE"
        const val EXTRA_EXERCISE_LIST = "EXERCISE_LIST"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.quick_info)

        // Retrieve selected type
        val typeId = intent.getIntExtra(EXTRA_EXERCISE_TYPE, -1)
        val exerciseType = ExerciseType.fromId(typeId)

        val sliderMap = mutableMapOf<ExerciseType, Slider>()

        val titleText = findViewById<TextView>(R.id.title_text)
        val imageView = findViewById<ImageView>(R.id.exercise_image)
        val instructionText = findViewById<TextView>(R.id.instruction_text)
        val nextBtn = findViewById<ImageButton>(R.id.next_button)

        // Set title and image based on exercise
        titleText.text = exerciseType.displayName
        imageView.setImageResource(getImageForType(exerciseType))

        var exerciseList: List<Pair<ExerciseType, Int>> = emptyList()

        // Customize instruction text and list for workout types
        when (exerciseType) {
            ExerciseType.EASY_WORKOUT -> {
                exerciseList = listOf(
                    ExerciseType.BICEP_CURLS to 12,
                    ExerciseType.TRICEPS_EXTENSIONS to 15
                )
                instructionText.text = buildExerciseListText(exerciseList)
            }

            ExerciseType.ADVANCED_WORKOUT -> {
                exerciseList = listOf(
                    ExerciseType.PULL_UPS to 10,
                    ExerciseType.PUSH_UPS to 15,
                    ExerciseType.SQUATS to 20
                )
                instructionText.text = buildExerciseListText(exerciseList)
            }
            ExerciseType.CUSTOM_WORKOUT -> {
                val contentLayout = findViewById<LinearLayout>(R.id.content_layout)
                val instructionText = findViewById<TextView>(R.id.instruction_text)
                instructionText.visibility = View.GONE // Hide instruction
                imageView.visibility = View.GONE // Hide image

                ExerciseType.values().forEach { type ->
                    if (!type.displayName.contains("Workout")) {
                        val label = TextView(this).apply {
                            text = type.displayName
                            setTextColor(android.graphics.Color.WHITE)
                            textSize = 18f
                            setPadding(0, 24, 0, 0)
                            gravity = Gravity.CENTER
                        }

                        val slider = Slider(this).apply {
                            valueFrom = 0f
                            valueTo = 20f
                            stepSize = 1f
                            value = 0f
                            layoutParams = LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT
                            ).apply {
                                setMargins(32, 0, 32, 8)
                            }
                        }

                        val valueLabel = TextView(this).apply {
                            text = "0"
                            setTextColor(android.graphics.Color.GRAY)
                            textSize = 14f
                            gravity = Gravity.CENTER
                        }

                        slider.addOnChangeListener { _, newValue, _ ->
                            valueLabel.text = newValue.toInt().toString()
                        }

                        // Add views to layout
                        sliderMap[type] = slider
                        val index = contentLayout.childCount - 1
                        contentLayout.addView(label,index)
                        contentLayout.addView(slider,index+1)
                        contentLayout.addView(valueLabel,index+2)
                    }
                }
            }

            else -> {
                instructionText.text = "When starting the exercise, please make sure you are in the shown position"
            }
        }

        nextBtn.setOnClickListener {
            val selectedExercises = sliderMap
                .mapNotNull { (type, slider) ->
                    val reps = slider.value.toInt()
                    if (reps != 0) Pair(type, reps) else null
                }

            val intent = Intent(this, MainActivity::class.java).apply {
                putExtra(EXTRA_EXERCISE_TYPE, typeId)

                if (exerciseType.displayName.contains("Workout")) {
                    putParcelableArrayListExtra(
                        EXTRA_EXERCISE_LIST,
                        ArrayList(selectedExercises.map { ExerciseEntry(it.first, it.second) })
                    )
                }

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
        ExerciseType.TRICEPS_EXTENSIONS -> R.drawable.standing_man
        ExerciseType.EASY_WORKOUT, ExerciseType.ADVANCED_WORKOUT, ExerciseType.CUSTOM_WORKOUT -> R.drawable.standing_man
    }

    private fun buildExerciseListText(list: List<Pair<ExerciseType, Int>>): String {
        return list.joinToString("\n") { "${it.first.displayName} : ${it.second} reps" }
    }
}
