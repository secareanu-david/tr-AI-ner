package com.google.mediapipe.examples.poselandmarker

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import androidx.compose.ui.geometry.Offset
import com.google.mediapipe.examples.poselandmarker.helpers.ExerciseHelper
import com.google.mediapipe.examples.poselandmarker.models.ExerciseType
import com.google.mediapipe.examples.poselandmarker.models.InstructionBox
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarkerResult
import kotlin.math.*

class OverlayView(context: Context, attrs: AttributeSet?) : View(context, attrs) {

    private var results: PoseLandmarkerResult? = null
    private var lastUpdateTime = 0L

    private val pointPaint = Paint().apply {
        color = Color.YELLOW
        strokeWidth = LANDMARK_STROKE_WIDTH
        style = Paint.Style.FILL
    }
    private val linePaint = Paint().apply {
        color = Color.RED
        strokeWidth = LANDMARK_STROKE_WIDTH
        style = Paint.Style.STROKE
    }
    private var scaleFactor = 1f
    private var imageWidth = 1
    private var imageHeight = 1

    // Paint for angle text
    private val anglePaint = Paint().apply {
        color = Color.YELLOW
        textSize = 40f
        typeface = Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
    }

    // Paints for instruction box
    private val instructionPaint = Paint().apply {
        color = Color.WHITE
        textSize = 40f
        typeface = Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.LEFT
    }
    private val boxPaint = Paint().apply {
        color = Color.argb(200, 0, 0, 0)
        style = Paint.Style.FILL
    }

    // Selected exercise
    var currentExercise: ExerciseType = ExerciseType.PUSH_UPS
        set(value) {
            field = value
            invalidate()
        }

    /**
     * Clears any existing results and redraws empty overlay.
     */
    fun clear() {
        results = null
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        results?.let { result ->
            for (landmarks in result.landmarks()) {
                val anglesMap = calculateAllAngles(landmarks)
                val currentAngles = getCurrentAnglesList(landmarks)
                val (instructionText, instructionBox) =
                    ExerciseHelper.giveInstructions(currentAngles, currentExercise)

                drawLandmarksAndConnections(canvas, landmarks, anglesMap)
                drawJointAngles(canvas, landmarks)
                drawInstructionBox(canvas, instructionBox, instructionText)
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
            for (connectionKey in connections) {
                val angle = anglesMap[connectionKey] ?: continue
                val target = ExerciseHelper.getTargetAngleForConnection(currentExercise, connectionKey)
                val deviation = abs(angle - target)
                linePaint.color = if (deviation <= ExerciseHelper.getMaxDeviation(currentExercise)) {
                    Color.GREEN
                } else {
                    Color.RED
                }

                val idxList = connectionKey.toList()
                val startLm = landmarks.getOrNull(idxList[0])
                val endLm = landmarks.getOrNull(idxList[1])
                if (startLm != null && endLm != null) {
                    canvas.drawLine(
                        startLm.x() * imageWidth * scaleFactor,
                        startLm.y() * imageHeight * scaleFactor,
                        endLm.x() * imageWidth * scaleFactor,
                        endLm.y() * imageHeight * scaleFactor,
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
            anglePaint.color = if (abs(angle - ExerciseHelper.getTargetAngleForConnection(currentExercise, setOf(first, mid))) <=
                ExerciseHelper.getMaxDeviation(currentExercise)
            ) Color.GREEN else Color.YELLOW

            canvas.drawText(
                "%.0f°".format(angle),
                m.x() * imageWidth * scaleFactor,
                m.y() * imageHeight * scaleFactor + 50f,
                anglePaint
            )
        }
    }

    private fun drawInstructionBox(
        canvas: Canvas,
        box: InstructionBox,
        text: String
    ) {
        canvas.drawRect(
            box.position.x,
            box.position.y,
            box.position.x + box.width,
            box.position.y + box.height,
            boxPaint
        )
        var y = box.position.y + 50f
        text.split("\n").forEach { line ->
            canvas.drawText(line, box.position.x + 20f, y, instructionPaint)
            y += 45f
        }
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
            val jointName = ExerciseHelper.jointNameForIndex(b)
            val angle = calculateAngle(landmarks[a], landmarks[b], landmarks[c])
            val pos = Offset(
                landmarks[b].x() * imageWidth * scaleFactor,
                landmarks[b].y() * imageHeight * scaleFactor
            )
            Triple(jointName, angle, pos)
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
        val currentTime = System.currentTimeMillis()
        if (currentTime - lastUpdateTime < 1000) return  // skip update if too soon

        lastUpdateTime = currentTime
        this.results = results
        this.imageWidth = imageWidth
        this.imageHeight = imageHeight
        scaleFactor = when (runningMode) {
            RunningMode.IMAGE, RunningMode.VIDEO ->
                min(width.toFloat()/imageWidth, height.toFloat()/imageHeight)
            RunningMode.LIVE_STREAM ->
                max(width.toFloat()/imageWidth, height.toFloat()/imageHeight)
        }
        invalidate()
    }

    companion object {
        private const val LANDMARK_STROKE_WIDTH = 8f
    }
}
