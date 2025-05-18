package com.google.mediapipe.examples.poselandmarker

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.media.SoundPool
import android.util.AttributeSet
import android.view.View
import androidx.compose.ui.text.font.Typeface
import com.google.mediapipe.examples.poselandmarker.helpers.ExerciseHelper
import com.google.mediapipe.examples.poselandmarker.helpers.TtsHelper
import com.google.mediapipe.examples.poselandmarker.models.ExerciseType
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarkerResult
import kotlin.math.acos
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

class OverlayView(context: Context, attrs: AttributeSet?) : View(context, attrs) {

    private var results: PoseLandmarkerResult? = null
    private var repCount = 0
    private var inStartPosition = false

    // cooldowns
    private var lastPositionChangeTime = 0L
    private val positionCooldown = 1_000L
    private var lastInstructionChangeTime = 0L
    private val instructionCooldown = 1_500L

    // the instruction we last sent
    private var displayedInstruction = ""

    // listeners
    private var repCountListener: ((Int) -> Unit)? = null
    private var instructionListener: ((String) -> Unit)? = null

    fun setOnRepCountChangedListener(listener: (Int) -> Unit) {
        repCountListener = listener
    }
    fun setOnInstructionChangedListener(listener: (String) -> Unit) {
        instructionListener = listener
    }

    // audio
    private val soundPool = SoundPool.Builder().setMaxStreams(1).build()
    private val soundId = soundPool.load(context, R.raw.success_sound, 1)

    // drawing
    private val linePaint = Paint().apply {
        strokeWidth = LANDMARK_STROKE_WIDTH
        style = Paint.Style.STROKE
    }
    private val anglePaint = Paint().apply {
        textSize = 40f
        typeface = android.graphics.Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
    }

    // sizing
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

    fun clear() {
        results = null
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        results?.landmarks()?.forEach { landmarks ->
            val now = System.currentTimeMillis()

            // generate the next instruction
            val anglesList = getCurrentAnglesList(landmarks)
            val candidate = ExerciseHelper.getFirstInstruction(
                anglesList,
                currentExercise,
                inStartPhase = !inStartPosition
            )

            // if it’s new AND cooldown has passed → send it
            if (candidate != displayedInstruction &&
                now - lastInstructionChangeTime > instructionCooldown
            ) {
                displayedInstruction = candidate
                lastInstructionChangeTime = now
                handleInstruction(candidate)
            }

            // always draw skeleton & angles
            val anglesMap = calculateAllAngles(landmarks)
            drawLandmarksAndConnections(canvas, landmarks, anglesMap)
            drawJointAngles(canvas, landmarks)
        }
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

    private fun drawLandmarksAndConnections(
        canvas: Canvas,
        landmarks: List<NormalizedLandmark>,
        anglesMap: Map<Set<Int>, Float>
    ) {
        ExerciseHelper.getRelevantJoints(currentExercise).forEach { (a, b, c) ->
            listOf(setOf(a, b), setOf(b, c)).forEach { conn ->
                val angle = anglesMap[conn] ?: return@forEach
                val target = ExerciseHelper.getFinishTargetAngleForConnection(currentExercise, conn)
                val deviation = abs(angle - target)
                linePaint.color = if (deviation <= ExerciseHelper.getMaxDeviation(currentExercise)) Color.GREEN else Color.RED

                val (i, j) = conn.toList()
                landmarks.getOrNull(i)?.let { start ->
                    landmarks.getOrNull(j)?.let { end ->
                        canvas.drawLine(
                            start.x() * imageWidth * scaleFactor,
                            start.y() * imageHeight * scaleFactor,
                            end.x() * imageWidth * scaleFactor,
                            end.y() * imageHeight * scaleFactor,
                            linePaint
                        )
                    }
                }
            }
        }
    }

    private fun drawJointAngles(canvas: Canvas, landmarks: List<NormalizedLandmark>) {
        ExerciseHelper.getRelevantJoints(currentExercise).forEach { (a, b, c) ->
            val f = landmarks.getOrNull(a) ?: return@forEach
            val m = landmarks.getOrNull(b) ?: return@forEach
            val e = landmarks.getOrNull(c) ?: return@forEach
            val angle = calculateAngle(f, m, e)
            val target = ExerciseHelper.getFinishTargetAngleForConnection(currentExercise, setOf(a, b))
            val deviation = abs(angle - target)
            anglePaint.color = if (deviation <= ExerciseHelper.getMaxDeviation(currentExercise)) Color.GREEN else Color.YELLOW
            canvas.drawText(
                "%.0f°".format(angle),
                m.x() * imageWidth * scaleFactor,
                m.y() * imageHeight * scaleFactor + 50f,
                anglePaint
            )
        }
    }

    private fun calculateAllAngles(landmarks: List<NormalizedLandmark>): Map<Set<Int>, Float> {
        return ExerciseHelper.getRelevantJoints(currentExercise).flatMap { (a, b, c) ->
            val ang = calculateAngle(landmarks[a], landmarks[b], landmarks[c])
            listOf(setOf(a, b) to ang, setOf(b, c) to ang)
        }.toMap()
    }

    private fun getCurrentAnglesList(landmarks: List<NormalizedLandmark>) =
        ExerciseHelper.getRelevantJoints(currentExercise).map { (a, b, c) ->
            Triple(
                ExerciseHelper.jointNameForIndex(b).capitalize(),
                calculateAngle(landmarks[a], landmarks[b], landmarks[c]),
                androidx.compose.ui.geometry.Offset(
                    landmarks[b].x() * imageWidth * scaleFactor,
                    landmarks[b].y() * imageHeight * scaleFactor)
            )
        }

    private fun calculateAngle(
        f: NormalizedLandmark,
        m: NormalizedLandmark,
        e: NormalizedLandmark
    ): Float {
        val v1x = f.x() - m.x(); val v1y = f.y() - m.y()
        val v2x = e.x() - m.x(); val v2y = e.y() - m.y()
        val dot = v1x * v2x + v1y * v2y
        val mag1 = sqrt(v1x.pow(2) + v1y.pow(2))
        val mag2 = sqrt(v2x.pow(2) + v2y.pow(2))
        if (mag1 < 1e-3 || mag2 < 1e-3) return 0f
        return Math.toDegrees(acos((dot / (mag1 * mag2)).coerceIn(-1f, 1f)).toDouble()).toFloat()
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
        private const val LANDMARK_STROKE_WIDTH = 8f
        private var lastUpdateTime = 0L
    }
}