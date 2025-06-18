package com.trainer.app.helpers

import android.graphics.*
import com.trainer.app.models.ExerciseType
import com.trainer.app.utils.ColorUtils
import com.trainer.app.utils.PoseUtils
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark

object DrawingHelper {
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeWidth = 12f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    private val anglePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 36f
        typeface = Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
    }

    fun drawSmoothConnections(
        canvas: Canvas,
        landmarks: List<NormalizedLandmark>,
        anglesMap: Map<Set<Int>, Float>,
        inStartPhase : Boolean,
        currentExercise: ExerciseType,
        scaleFactor: Float,
        imageWidth: Int,
        imageHeight: Int
    ) {
        val path = Path()
        ExerciseHelper.getRelevantJoints(currentExercise).forEach { (a, b, c) ->
            listOf(setOf(a, b), setOf(b, c)).forEach { conn ->
                val angle = anglesMap[conn] ?: return@forEach
                var target:Float
                if (inStartPhase) {
                    target=ExerciseHelper.getFinishTargetAngleForConnection(currentExercise, conn)
                }
                else {
                    target=ExerciseHelper.getStartTargetAngleForConnection(currentExercise, conn)
                }
                val deviation = kotlin.math.abs(angle - target)
                val ratio = 1f/180f * deviation
                linePaint.color = ColorUtils.blendColors(Color.RED, Color.GREEN, ratio)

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

    fun drawJointAngles(
        canvas: Canvas,
        landmarks: List<NormalizedLandmark>,
        currentExercise: ExerciseType,
        scaleFactor: Float,
        imageWidth: Int,
        imageHeight: Int
    ) {
        ExerciseHelper.getRelevantJoints(currentExercise).forEach { (a, b, c) ->
            val middle = landmarks.getOrNull(b) ?: return@forEach
            val angle = PoseUtils.calculateAngle(landmarks[a], middle, landmarks[c])
            val target = ExerciseHelper.getFinishTargetAngleForConnection(currentExercise, setOf(a, b))
            val deviation = kotlin.math.abs(angle - target)
            val ratio = (deviation / ExerciseHelper.getMaxDeviation(currentExercise)).coerceIn(0f, 1f)
            anglePaint.color = ColorUtils.blendColors(Color.GREEN, Color.YELLOW, ratio)
            canvas.drawText(
                "%.0f°".format(angle),
                middle.x() * imageWidth * scaleFactor,
                middle.y() * imageHeight * scaleFactor - 20f,
                anglePaint
            )
        }
    }
}
