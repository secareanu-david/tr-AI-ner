package com.trainer.app

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.media.SoundPool
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContentProviderCompat.requireContext
import com.trainer.app.helpers.DrawingHelper
import com.trainer.app.helpers.ExerciseClassifierHelper
import com.trainer.app.helpers.ExerciseHelper
import com.trainer.app.helpers.TtsHelper
import com.trainer.app.models.ExerciseEntry
import com.trainer.app.models.ExerciseType
import com.trainer.app.utils.PoseUtils
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarkerResult
import com.trainer.app.auth.ProfileActivity
import com.trainer.app.helpers.UserManagement
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.min
import java.util.*

class OverlayView(context: Context, attrs: AttributeSet?) : View(context, attrs) {

    private val uiScope = CoroutineScope(Dispatchers.Main)

    private var results: PoseLandmarkerResult? = null
    private var inStartPosition = false

    private var lastPositionChangeTime = 0L
    private val positionCooldown = 1_000L
    private var lastInstructionChangeTime = 0L
    private val instructionCooldown = 1_500L

    private var displayedInstruction = ""

    private var instructionListener: ((String) -> Unit)? = null

    private val soundPool = SoundPool.Builder().setMaxStreams(1).build()
    private val soundId = soundPool.load(context, R.raw.success_sound, 1)

    private var scaleFactor = 1f
    private var imageWidth = 1
    private var imageHeight = 1

    private var exerciseClassifier: ExerciseClassifierHelper? = null
    private var lastValidDetectionTime: Long = 0
    private var hadNoneDetectionSinceLastValid = false

    var allDone = false

    var currentExercise: ExerciseType = ExerciseType.PUSH_UPS
        set(value) {
            field = value
            inStartPosition = false
            lastPositionChangeTime = 0L
            lastInstructionChangeTime = 0L
            displayedInstruction = ""
        }

    var exerciseList: List<ExerciseEntry> = emptyList()

    fun clear() {
        results = null
        invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (currentExercise.displayName.contains("Workout")) {
            exerciseClassifier = ExerciseClassifierHelper.create(context)
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val allPoses = results?.landmarks() ?: return
        if (allPoses.isEmpty()) return


        if (currentExercise.displayName.contains("Workout")&&!allDone) {
            results?.landmarks()?.forEach { landmarks ->
                val now = System.currentTimeMillis()
                // Check classifier initialization
                if (exerciseClassifier == null) return

                // Validate required landmarks
                val requiredIndices = listOf( 23, 24, 25, 26)
                if (requiredIndices.any { idx ->
                        idx >= landmarks.size ||
                                landmarks[idx].visibility().get() < 0.7f ||
                                landmarks[idx].presence().get() < 0.4f
                    }) {
                    return
                }
                displayedInstruction = exerciseList.joinToString("\n") { e ->
                    "${e.type.displayName}: ${e.reps} reps"
                }
                (context as? MainActivity)?.viewModel?.setCurrentInstruction(displayedInstruction)

                // Calculate angles
                val rightShoulderAngle =
                    PoseUtils.calculateAngle(landmarks[23], landmarks[11], landmarks[13])
                val rightElbowAngle =
                    PoseUtils.calculateAngle(landmarks[11], landmarks[13], landmarks[15])
                val rightHipAngle =
                    PoseUtils.calculateAngle(landmarks[11], landmarks[23], landmarks[25])
                val rightKneeAngle =
                    PoseUtils.calculateAngle(landmarks[23], landmarks[25], landmarks[27])

                val leftShoulderAngle =
                    PoseUtils.calculateAngle(landmarks[24], landmarks[12], landmarks[14])
                val leftElbowAngle =
                    PoseUtils.calculateAngle(landmarks[12], landmarks[14], landmarks[16])
                val leftHipAngle =
                    PoseUtils.calculateAngle(landmarks[12], landmarks[24], landmarks[26])
                val leftKneeAngle =
                    PoseUtils.calculateAngle(landmarks[24], landmarks[26], landmarks[28])

                val isHorizontal =
                    ExerciseHelper.getTorsoOrientation(landmarks[23], landmarks[11]) == "HORIZONTAL"

                if (now - lastInstructionChangeTime > 500) {
                    // Classify exercise
                    val result = exerciseClassifier!!.classify(
                        rightShoulderAngle,
                        rightElbowAngle,
                        rightHipAngle,
                        rightKneeAngle,
                        leftShoulderAngle,
                        leftElbowAngle,
                        leftHipAngle,
                        leftKneeAngle,
                        isHorizontal
                    )
                    val detectedLabel = result.label

                    when {
                        detectedLabel != "None" && hadNoneDetectionSinceLastValid -> {
                            // New valid exercise detected
                            if (now - lastValidDetectionTime > 1000 ) {
                                // Only decrement if we had a None detection and it's been >1 second
                                exerciseList = exerciseList.map { entry ->
                                    if (entry.type.displayName == detectedLabel && entry.reps > 0) {
                                        val updated = entry.copy(reps = entry.reps - 1)
                                        handleWorkoutInstruction(updated.type.displayName, updated.reps)
                                        updated
                                    } else {
                                        entry
                                    }
                                }

                                // Check if every exercise has reached 0 reps
                                allDone = exerciseList.all { it.reps == 0 }

                                if (allDone) {
                                    displayedInstruction = "Well done!"
                                    TtsHelper.speak(displayedInstruction)

                                    uiScope.launch {
                                        // 1) adaugă workout-ul pentru azi
                                        UserManagement.addWorkout(context)

                                        // 2) lansează ProfileActivity
                                        val intent = Intent(context, ProfileActivity::class.java)
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        context.startActivity(intent)
                                    }
                                } else {
                                    exerciseList.joinToString("\n") { e ->
                                        "${e.type.displayName}: ${e.reps} reps"
                                    }
                                }
                                (context as? MainActivity)?.viewModel?.setCurrentInstruction(displayedInstruction)
                                lastInstructionChangeTime = now
                            }

                            // Update tracking variables
                            lastValidDetectionTime = now
                            hadNoneDetectionSinceLastValid = false
                        }
                        detectedLabel == "None" -> {
                            hadNoneDetectionSinceLastValid = true
                        }
                    }
                }
            }
        }
        else {
                results?.landmarks()?.forEach { landmarks ->
                    val now = System.currentTimeMillis()
                    // Original exercise-specific logic
                    val anglesList = getCurrentAnglesList(landmarks)
                    var candidate:String
                    val requiredIndices = listOf( 23, 24)
                    if (requiredIndices.any { idx ->
                            idx >= landmarks.size ||
                                    landmarks[idx].visibility().get() < 0.7f ||
                                    landmarks[idx].presence().get() < 0.4f
                        }) {
                        candidate="Step back!"
                    }
                    else
                        candidate = ExerciseHelper.getFirstInstruction(
                        anglesList,
                        currentExercise,
                        inStartPhase = !inStartPosition
                    )

                    if (candidate != displayedInstruction && now - lastInstructionChangeTime > instructionCooldown) {
                        displayedInstruction = candidate
                        lastInstructionChangeTime = now
                        handleInstruction(candidate)
                    }

                    val anglesMap = PoseUtils.calculateAllAngles(
                        landmarks,
                        ExerciseHelper.getRelevantJoints(currentExercise)
                    )

                    DrawingHelper.drawSmoothConnections(
                        canvas, landmarks, anglesMap, !inStartPosition, currentExercise,
                        scaleFactor, imageWidth, imageHeight
                    )

//                    DrawingHelper.drawJointAngles(
//                        canvas, landmarks, currentExercise,
//                        scaleFactor, imageWidth, imageHeight
//                    )
                }
            }
    }

    private fun getCurrentAnglesList(landmarks: List<NormalizedLandmark>) =
        ExerciseHelper.getRelevantJoints(currentExercise).map { (a, b, c) ->
            Triple(
                ExerciseHelper.jointNameForIndex(b)
                    .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() },
                PoseUtils.calculateAngle(landmarks[a], landmarks[b], landmarks[c]),
                androidx.compose.ui.geometry.Offset(
                    landmarks[b].x() * imageWidth * scaleFactor,
                    landmarks[b].y() * imageHeight * scaleFactor
                )
            )
        }

    private fun handleWorkoutInstruction(exercise:String, reps:Int){
        val instr = "$exercise ${reps} reps"
        soundPool.play(soundId, 1f, 1f, 0, 0, 1f)
        instructionListener?.invoke(instr)
        TtsHelper.speak(instr)
    }

    private fun handleInstruction(instr: String) {
        val now = System.currentTimeMillis()
        when (instr) {
            "Start the exercise" -> {
                if (!inStartPosition && now - lastPositionChangeTime > positionCooldown) {
                    inStartPosition = true
                    lastPositionChangeTime = now
                }
            }

            "Good Form! Go back to starting position" -> {
                if (inStartPosition && now - lastPositionChangeTime > positionCooldown) {
                    soundPool.play(soundId, 1f, 1f, 0, 0, 1f)
                    inStartPosition = false
                    lastPositionChangeTime = now
                }
            }
        }
        instructionListener?.invoke(instr)
        (context as? MainActivity)?.viewModel?.setCurrentInstruction(instr)
        TtsHelper.speak(instr)
    }

    fun setResults(
        results: PoseLandmarkerResult,
        imageHeight: Int,
        imageWidth: Int,
        runningMode: RunningMode
    ) {
        this.results = results
        this.imageWidth = imageWidth
        this.imageHeight = imageHeight
        scaleFactor = when (runningMode) {
            RunningMode.IMAGE, RunningMode.VIDEO ->
                min(width.toFloat() / imageWidth, height.toFloat() / imageHeight)

            RunningMode.LIVE_STREAM ->
                max(width.toFloat() / imageWidth, height.toFloat() / imageHeight)
        }
        postInvalidateOnAnimation()
    }

    fun releaseSound() = soundPool.release()

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        uiScope.coroutineContext.cancelChildren()
        exerciseClassifier?.close()
        exerciseClassifier = null
    }
}