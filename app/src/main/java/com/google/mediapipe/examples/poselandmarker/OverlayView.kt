package com.google.mediapipe.examples.poselandmarker

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.media.SoundPool
import android.util.AttributeSet
import android.view.View
import com.google.mediapipe.examples.poselandmarker.helpers.ExerciseHelper
import com.google.mediapipe.examples.poselandmarker.helpers.TtsHelper
import com.google.mediapipe.examples.poselandmarker.models.ExerciseType
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarkerResult
import java.util.Locale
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

    // audio
    private val soundPool = SoundPool.Builder().setMaxStreams(1).build()
    private val soundId = soundPool.load(context, R.raw.success_sound, 1)

    // drawing
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeWidth = 12f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val anglePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 36f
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

            // generate instruction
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

            // draw improved skeleton
            val anglesMap = calculateAllAngles(landmarks)
            drawSmoothConnections(canvas, landmarks, anglesMap)
            drawJointAngles(canvas, landmarks)
        }
    }

    private fun drawSmoothConnections(
        canvas: Canvas,
        landmarks: List<NormalizedLandmark>,
        anglesMap: Map<Set<Int>, Float>
    ) {
        val path = Path()
        ExerciseHelper.getRelevantJoints(currentExercise).forEach { (a, b, c) ->
            val maxDev = ExerciseHelper.getMaxDeviation(currentExercise)
            listOf(setOf(a, b), setOf(b, c)).forEach { conn ->
                val angle = anglesMap[conn] ?: return@forEach
                val target = ExerciseHelper.getFinishTargetAngleForConnection(currentExercise, conn)
                val deviation = abs(angle - target)
                val ratio = (deviation / maxDev).coerceIn(0f, 1f)
                linePaint.color = blendColors(Color.GREEN, Color.RED, ratio)

                val (i, j) = conn.toList()
                val start = landmarks.getOrNull(i)
                val end = landmarks.getOrNull(j)
                if (start != null && end != null) {
                    path.reset()
                    path.moveTo(start.x() * imageWidth * scaleFactor, start.y() * imageHeight * scaleFactor)
                    path.lineTo(end.x() * imageWidth * scaleFactor, end.y() * imageHeight * scaleFactor)
                    canvas.drawPath(path, linePaint)
                }
            }
        }
    }

    private fun drawJointAngles(canvas: Canvas, landmarks: List<NormalizedLandmark>) {
        ExerciseHelper.getRelevantJoints(currentExercise).forEach { (a, b, c) ->
            val middle = landmarks.getOrNull(b) ?: return@forEach
            val angle = calculateAngle(landmarks[a], middle, landmarks[c])
            val target = ExerciseHelper.getFinishTargetAngleForConnection(currentExercise, setOf(a, b))
            val deviation = abs(angle - target)
            val ratio = (deviation / ExerciseHelper.getMaxDeviation(currentExercise)).coerceIn(0f,1f)
            anglePaint.color = blendColors(Color.GREEN, Color.YELLOW, ratio)
            canvas.drawText(
                "%.0f°".format(angle),
                middle.x() * imageWidth * scaleFactor,
                middle.y() * imageHeight * scaleFactor - 20f,
                anglePaint
            )
        }
    }

    private fun blendColors(startColor: Int, endColor: Int, ratio: Float): Int {
        val inv = 1 - ratio
        val a = (Color.alpha(startColor) * inv + Color.alpha(endColor) * ratio).toInt()
        val r = (Color.red(startColor) * inv + Color.red(endColor) * ratio).toInt()
        val g = (Color.green(startColor) * inv + Color.green(endColor) * ratio).toInt()
        val b = (Color.blue(startColor) * inv + Color.blue(endColor) * ratio).toInt()
        return Color.argb(a, r, g, b)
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

    private fun calculateAllAngles(landmarks: List<NormalizedLandmark>): Map<Set<Int>, Float> {
        return ExerciseHelper.getRelevantJoints(currentExercise).flatMap { (a, b, c) ->
            val ang = calculateAngle(landmarks[a], landmarks[b], landmarks[c])
            listOf(setOf(a, b) to ang, setOf(b, c) to ang)
        }.toMap()
    }

    private fun getCurrentAnglesList(landmarks: List<NormalizedLandmark>) =
        ExerciseHelper.getRelevantJoints(currentExercise).map { (a, b, c) ->
            Triple(
                ExerciseHelper.jointNameForIndex(b)
                    .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }, // may cause some issues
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
        private var lastUpdateTime = 0L
    }
}