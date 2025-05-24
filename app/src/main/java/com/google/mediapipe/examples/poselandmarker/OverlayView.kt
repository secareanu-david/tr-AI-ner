package com.google.mediapipe.examples.poselandmarker

import android.content.Context
import android.graphics.Canvas
import android.media.SoundPool
import android.util.AttributeSet
import android.view.View
import com.google.mediapipe.examples.poselandmarker.helpers.DrawingHelper
import com.google.mediapipe.examples.poselandmarker.helpers.ExerciseHelper
import com.google.mediapipe.examples.poselandmarker.helpers.TtsHelper
import com.google.mediapipe.examples.poselandmarker.models.ExerciseType
import com.google.mediapipe.examples.poselandmarker.utils.PoseUtils
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarkerResult
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import java.util.*

class OverlayView(context: Context, attrs: AttributeSet?) : View(context, attrs) {

    private var results: PoseLandmarkerResult? = null
    private var repCount = 0
    private var inStartPosition = false

    private var lastPositionChangeTime = 0L
    private val positionCooldown = 1_000L
    private var lastInstructionChangeTime = 0L
    private val instructionCooldown = 1_500L

    private var displayedInstruction = ""

    private var repCountListener: ((Int) -> Unit)? = null
    private var instructionListener: ((String) -> Unit)? = null

    private val soundPool = SoundPool.Builder().setMaxStreams(1).build()
    private val soundId = soundPool.load(context, R.raw.success_sound, 1)

    private var scaleFactor = 1f
    private var imageWidth = 1
    private var imageHeight = 1

    var currentExercise: ExerciseType = ExerciseType.PUSH_UPS
        set(value) {
            field = value
            repCount = 0
            inStartPosition = false
            lastPositionChangeTime = 0L
            lastInstructionChangeTime = 0L
            displayedInstruction = ""
        }

    fun setOnRepCountChangedListener(listener: (Int) -> Unit) {
        repCountListener = listener
    }

    fun clear() {
        results = null
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        results?.landmarks()?.forEach { landmarks ->
            val now = System.currentTimeMillis()

            val anglesList = getCurrentAnglesList(landmarks)
            val candidate = ExerciseHelper.getFirstInstruction(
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
                canvas, landmarks, anglesMap, currentExercise,
                scaleFactor, imageWidth, imageHeight
            )

            DrawingHelper.drawJointAngles(
                canvas, landmarks, currentExercise,
                scaleFactor, imageWidth, imageHeight
            )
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
                    repCount++
                    soundPool.play(soundId, 1f, 1f, 0, 0, 1f)
                    repCountListener?.invoke(repCount)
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
        val now = System.currentTimeMillis()
        if (now - lastUpdateTime < 1_000) return
        lastUpdateTime = now
        this.results = results
        this.imageWidth = imageWidth
        this.imageHeight = imageHeight
        scaleFactor = when (runningMode) {
            RunningMode.IMAGE, RunningMode.VIDEO ->
                min(width.toFloat() / imageWidth, height.toFloat() / imageHeight)

            RunningMode.LIVE_STREAM ->
                max(width.toFloat() / imageWidth, height.toFloat() / imageHeight)
        }
        invalidate()
    }

    fun releaseSound() = soundPool.release()

    companion object {
        private var lastUpdateTime = 0L
    }
}
