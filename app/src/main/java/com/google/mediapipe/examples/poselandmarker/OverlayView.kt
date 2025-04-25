package com.google.mediapipe.examples.poselandmarker

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.google.mediapipe.examples.poselandmarker.models.ExerciseType
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarkerResult
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

class OverlayView(context: Context?, attrs: AttributeSet?) :
    View(context, attrs) {

    private var results: PoseLandmarkerResult? = null
    private var pointPaint = Paint()
    private var linePaint = Paint()
    private var scaleFactor: Float = 1f
    private var imageWidth: Int = 1
    private var imageHeight: Int = 1

    private val anglePaint = Paint().apply {
        color = Color.YELLOW
        textSize = 40f
        typeface = Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
    }
    private var originalLineColor: Int = Color.RED

    var currentExercise: ExerciseType = ExerciseType.PUSH_UPS
        set(value) {
            field = value
            invalidate() // Redraw when exercise changes
        }
    private var exerciseHelper =
        com.google.mediapipe.examples.poselandmarker.helpers.ExerciseHelper

    init {
        initPaints()
    }

    fun clear() {
        results = null
        pointPaint.reset()
        linePaint.reset()
        invalidate()
        initPaints()
    }

    private fun initPaints() {
        linePaint.color = originalLineColor
        linePaint.strokeWidth = LANDMARK_STROKE_WIDTH
        linePaint.style = Paint.Style.STROKE

        pointPaint.color = Color.YELLOW
        pointPaint.strokeWidth = LANDMARK_STROKE_WIDTH
        pointPaint.style = Paint.Style.FILL
    }

    fun setExerciseType(exerciseType: ExerciseType) {
        currentExercise = exerciseType
        invalidate()
    }

    override fun draw(canvas: Canvas) {
        super.draw(canvas)
        results?.let { poseLandmarkerResult ->
            for (poseLandmarks in poseLandmarkerResult.landmarks()) {
                // Calculate all angles first
                val angles = calculateAllAngles(poseLandmarks)

                // Draw landmarks
                for (normalizedLandmark in poseLandmarks) {
                    canvas.drawPoint(
                        normalizedLandmark.x() * imageWidth * scaleFactor,
                        normalizedLandmark.y() * imageHeight * scaleFactor,
                        pointPaint
                    )
                }

                // Draw connections with dynamic colors
                PoseLandmarker.POSE_LANDMARKS.forEach { connection ->
                    connection?.let {
                        val startIdx = it.start()
                        val endIdx = it.end()
                        val connectionKey = setOf(startIdx, endIdx)

                        val angle = angles[connectionKey]
                        linePaint.color = angle?.let { a ->
                            getColorForAngle(a, connectionKey)
                        } ?: originalLineColor

                        // Draw the connection
                        val startLandmark = poseLandmarks.getOrNull(startIdx)
                        val endLandmark = poseLandmarks.getOrNull(endIdx)
                        if (startLandmark != null && endLandmark != null) {
                            canvas.drawLine(
                                startLandmark.x() * imageWidth * scaleFactor,
                                startLandmark.y() * imageHeight * scaleFactor,
                                endLandmark.x() * imageWidth * scaleFactor,
                                endLandmark.y() * imageHeight * scaleFactor,
                                linePaint
                            )
                        }
                    }
                }

                // Draw angle text
                drawJointAngles(canvas, poseLandmarks)
            }
        }
    }

    private fun calculateAllAngles(landmarks: List<NormalizedLandmark>): Map<Set<Int>, Float> {
        val angles = mutableMapOf<Set<Int>, Float>()
        val joints = exerciseHelper.getRelevantJoints(currentExercise)

        joints.forEach { (first, mid, end) ->
            landmarks.getOrNull(first)?.let { f ->
                landmarks.getOrNull(mid)?.let { m ->
                    landmarks.getOrNull(end)?.let { e ->
                        val angle = calculateAngle(f, m, e)
                        angles[setOf(first, mid)] = angle
                        angles[setOf(mid, end)] = angle
                    }
                }
            }
        }
        return angles
    }

    private fun getColorForAngle(angle: Float, connection: Set<Int>): Int {
        val targetAngle = exerciseHelper.getTargetAngleForConnection(currentExercise, connection)
        val maxDeviation = exerciseHelper.getMaxDeviation(currentExercise, connection)

        // Calculate proximity based on acceptable deviation range
        val deviation = abs(angle - targetAngle)
        val proximity = 1 - (deviation / maxDeviation).coerceIn(0f, 1f)

        return interpolateColor(originalLineColor, Color.GREEN, proximity)
    }

    private fun interpolateColor(startColor: Int, endColor: Int, ratio: Float): Int {
        val startA = Color.alpha(startColor)
        val startR = Color.red(startColor)
        val startG = Color.green(startColor)
        val startB = Color.blue(startColor)

        val endA = Color.alpha(endColor)
        val endR = Color.red(endColor)
        val endG = Color.green(endColor)
        val endB = Color.blue(endColor)

        return Color.argb(
            (startA + (endA - startA) * ratio).toInt(),
            (startR + (endR - startR) * ratio).toInt(),
            (startG + (endG - startG) * ratio).toInt(),
            (startB + (endB - startB) * ratio).toInt()
        )
    }

    private fun drawJointAngles(canvas: Canvas, landmarks: List<NormalizedLandmark>) {
        exerciseHelper.getRelevantJoints(currentExercise).forEach { (firstIdx, midIdx, endIdx) ->
            val first = landmarks.getOrNull(firstIdx)
            val mid = landmarks.getOrNull(midIdx)
            val end = landmarks.getOrNull(endIdx)

            if (first != null && mid != null && end != null) {
                val angle = calculateAngle(first, mid, end)
                val target = exerciseHelper.getTargetAngleForJoint(currentExercise, midIdx)
                val x = mid.x() * imageWidth * scaleFactor
                val y = mid.y() * imageHeight * scaleFactor

                // Change text color based on accuracy
                anglePaint.color = if (abs(angle - target) <= 10) Color.GREEN else Color.YELLOW
                canvas.drawText("%.0f°".format(angle), x, y + 50, anglePaint)
            }
        }
    }

    private fun calculateAngle(
        first: NormalizedLandmark,
        middle: NormalizedLandmark,
        end: NormalizedLandmark
    ): Float {
        val v1x = first.x() - middle.x()
        val v1y = first.y() - middle.y()
        val v2x = end.x() - middle.x()
        val v2y = end.y() - middle.y()

        val dotProduct = v1x * v2x + v1y * v2y
        val mag1 = sqrt(v1x.pow(2) + v1y.pow(2))
        val mag2 = sqrt(v2x.pow(2) + v2y.pow(2))

        if (mag1 < 1e-3 || mag2 < 1e-3) return 0f

        return Math.toDegrees(acos(dotProduct / (mag1 * mag2)).toDouble()).toFloat()
    }

    fun setResults(
        poseLandmarkerResults: PoseLandmarkerResult,
        imageHeight: Int,
        imageWidth: Int,
        runningMode: RunningMode = RunningMode.IMAGE
    ) {
        results = poseLandmarkerResults

        this.imageHeight = imageHeight
        this.imageWidth = imageWidth

        scaleFactor = when (runningMode) {
            RunningMode.IMAGE,
            RunningMode.VIDEO -> {
                min(width * 1f / imageWidth, height * 1f / imageHeight)
            }
            RunningMode.LIVE_STREAM -> {
                // PreviewView is in FILL_START mode. So we need to scale up the
                // landmarks to match with the size that the captured images will be
                // displayed.
                max(width * 1f / imageWidth, height * 1f / imageHeight)
            }
        }
        invalidate()
    }

    companion object {
        private const val LANDMARK_STROKE_WIDTH = 12F
    }
}