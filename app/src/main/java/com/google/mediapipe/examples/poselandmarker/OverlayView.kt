package com.google.mediapipe.examples.poselandmarker

import android.content.Context
import android.graphics.*
import android.media.SoundPool
import android.util.AttributeSet
import android.view.View
import androidx.compose.ui.geometry.Offset
import com.google.mediapipe.examples.poselandmarker.helpers.ExerciseHelper
import com.google.mediapipe.examples.poselandmarker.helpers.TtsHelper
import com.google.mediapipe.examples.poselandmarker.models.ExerciseType
import com.google.mediapipe.examples.poselandmarker.models.InstructionBox
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarkerResult
import kotlin.math.*

class OverlayView(context: Context, attrs: AttributeSet?) : View(context, attrs) {

    private var results: PoseLandmarkerResult? = null
    private var lastSpokenInstruction = ""
    private var repCount = 0
    private var inStartPosition = false

    private val soundPool: SoundPool = SoundPool.Builder().setMaxStreams(1).build()
    private var soundId: Int = 0

    init {
        soundId = soundPool.load(context, R.raw.success_sound, 1)
    }

    // Paints
    private val pointPaint = Paint().apply {
        color = Color.YELLOW; strokeWidth = LANDMARK_STROKE_WIDTH; style = Paint.Style.FILL
    }
    private val linePaint = Paint().apply {
        strokeWidth = LANDMARK_STROKE_WIDTH; style = Paint.Style.STROKE
    }
    private val anglePaint = Paint().apply {
        color = Color.YELLOW; textSize = 40f; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER
    }
    private val instructionPaint = Paint().apply {
        color = Color.WHITE; textSize = 40f; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.LEFT
    }
    private val boxPaint = Paint().apply {
        color = Color.argb(200, 0, 0, 0); style = Paint.Style.FILL
    }

    // Image scaling
    private var scaleFactor = 1f
    private var imageWidth = 1
    private var imageHeight = 1

    var currentExercise: ExerciseType = ExerciseType.PUSH_UPS
        set(value) {
            field = value
            repCount = 0
            inStartPosition = false
            invalidate()
        }

    private var repCountListener: ((Int) -> Unit)? = null

    /** Clients can set this to get updates whenever repCount changes */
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
            // 1) compute angles once
            val anglesMap  = calculateAllAngles(landmarks)
            val anglesList = getCurrentAnglesList(landmarks)

            // 2) compute the instruction once
            val instructionText = ExerciseHelper.getFirstInstruction(
                anglesList,
                currentExercise,
                inStartPhase = !inStartPosition
            )

            // 3) detect rep-transitions based on that same instruction
            detectRep(instructionText)

            // 4) TTS
            if (instructionText != lastSpokenInstruction) {
                TtsHelper.speak(instructionText)
                lastSpokenInstruction = instructionText
            }

            // 5) drawing
            drawLandmarksAndConnections(canvas, landmarks, anglesMap)
            drawJointAngles(canvas, landmarks)
            drawInstructionBox(canvas, instructionText)
        }
    }

    private fun detectRep(instruction: String) {
        when (instruction) {
            "Start the exercise" -> {
                inStartPosition = true
            }
            "Go back to starting position" -> {
                repCount += 1
                soundPool.play(soundId, 1f, 1f, 0, 0, 1f)
                repCountListener?.invoke(repCount)
                inStartPosition = false
            }
        }
    }

    private fun drawLandmarksAndConnections(
        canvas: Canvas,
        landmarks: List<NormalizedLandmark>,
        anglesMap: Map<Set<Int>, Float>
    ) {
        for ((first, mid, end) in ExerciseHelper.getRelevantJoints(currentExercise)) {
            val connections = listOf(setOf(first, mid), setOf(mid, end))
            for (conn in connections) {
                val angle = anglesMap[conn] ?: continue
                val target = ExerciseHelper.getFinishTargetAngleForConnection(currentExercise, conn)
                val deviation = abs(angle - target)
                linePaint.color = if (deviation <= ExerciseHelper.getMaxDeviation(currentExercise)) Color.GREEN
                else Color.RED

                val idx = conn.toList()
                val lmStart = landmarks.getOrNull(idx[0])
                val lmEnd = landmarks.getOrNull(idx[1])
                if (lmStart != null && lmEnd != null) {
                    canvas.drawLine(
                        lmStart.x() * imageWidth * scaleFactor,
                        lmStart.y() * imageHeight * scaleFactor,
                        lmEnd.x() * imageWidth * scaleFactor,
                        lmEnd.y() * imageHeight * scaleFactor,
                        linePaint
                    )
                }
            }
        }
    }

    private fun drawJointAngles(
        canvas: Canvas,
        landmarks: List<NormalizedLandmark>
    ) {
        ExerciseHelper.getRelevantJoints(currentExercise).forEach { (first, mid, end) ->
            val f = landmarks.getOrNull(first) ?: return@forEach
            val m = landmarks.getOrNull(mid) ?: return@forEach
            val e = landmarks.getOrNull(end) ?: return@forEach
            val angle = calculateAngle(f, m, e)
            val deviation = abs(angle - ExerciseHelper.getFinishTargetAngleForConnection(
                currentExercise, setOf(first, mid)
            ))
            anglePaint.color = if (deviation <= ExerciseHelper.getMaxDeviation(currentExercise)) Color.GREEN
            else Color.YELLOW

            canvas.drawText(
                "%.0f°".format(angle),
                m.x() * imageWidth * scaleFactor,
                m.y() * imageHeight * scaleFactor + 50f,
                anglePaint
            )
        }
    }

    private fun drawInstructionBox(canvas: Canvas, text: String) {
        val box = InstructionBox( text = text, position = Offset(50f,150f), width = 500f, height = 145f)
        canvas.drawRect(box.position.x, box.position.y,
            box.position.x + box.width, box.position.y + box.height, boxPaint)
        canvas.drawText(text, box.position.x + 20f, box.position.y + 50f, instructionPaint)
    }

    private fun calculateAllAngles(
        landmarks: List<NormalizedLandmark>
    ): Map<Set<Int>, Float> {
        val map = mutableMapOf<Set<Int>, Float>()
        ExerciseHelper.getRelevantJoints(currentExercise).forEach { (a, b, c) ->
            val angle = calculateAngle(landmarks[a], landmarks[b], landmarks[c])
            map[setOf(a, b)] = angle
            map[setOf(b, c)] = angle
        }
        return map
    }

    private fun getCurrentAnglesList(
        landmarks: List<NormalizedLandmark>
    ): List<Triple<String, Float, Offset>> {
        return ExerciseHelper.getRelevantJoints(currentExercise).map { (a, b, c) ->
            Triple(
                ExerciseHelper.jointNameForIndex(b).capitalize(),
                calculateAngle(landmarks[a], landmarks[b], landmarks[c]),
                Offset(landmarks[b].x() * imageWidth * scaleFactor,
                    landmarks[b].y() * imageHeight * scaleFactor)
            )
        }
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
        if (now - lastUpdateTime < 1000) return
        lastUpdateTime = now
        this.results = results
        this.imageWidth = imageWidth
        this.imageHeight = imageHeight
        scaleFactor = when (runningMode) {
            RunningMode.IMAGE, RunningMode.VIDEO -> min(width.toFloat()/imageWidth, height.toFloat()/imageHeight)
            RunningMode.LIVE_STREAM           -> max(width.toFloat()/imageWidth, height.toFloat()/imageHeight)
        }
        invalidate()
    }

    fun releaseSound() {
        soundPool.release()
    }

    companion object {
        private const val LANDMARK_STROKE_WIDTH = 8f
        private var lastUpdateTime = 0L
    }
}
