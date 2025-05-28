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
//For the inference
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel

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

    //START For the inference
    private lateinit var tflite: Interpreter
    private val labels = listOf("Bicep Curls", "Pull ups", "Push Ups", "Squats")
    private val means = floatArrayOf(67.7f,106.1f,131.6f,134.3f)
    private val stds = floatArrayOf(60.2f,59.4f,64.3f,58.7f)
    private lateinit var inputArray: Array<FloatArray>
    private lateinit var outputArray: Array<FloatArray>
    //END For the inference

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

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (currentExercise == ExerciseType.WORKOUT) {
            loadTFLiteModel(context)
            inputArray  = Array(1) { FloatArray(4) }           // 1×4 input
            outputArray = Array(1) { FloatArray(labels.size) } // 1×N output
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        results?.landmarks()?.forEach { landmarks ->
            val now = System.currentTimeMillis()

            if (currentExercise == ExerciseType.WORKOUT) {

                // Make sure we’ve initialized our buffers…
                if (!::inputArray.isInitialized || !::outputArray.isInitialized) return

                val requiredIndices = listOf(11, 13, 15, 17, 23, 25, 27, 29)

                if (requiredIndices.any { i ->
                        i >= landmarks.size || landmarks[i].visibility().get() < 0.5f
                    }) {
                    return  // Skip inference
                }

                // 1) Grab raw angles (no array alloc—just locals)
                val rawShoulder = PoseUtils.calculateAngle(landmarks[11], landmarks[13], landmarks[15])
                val rawElbow   = PoseUtils.calculateAngle(landmarks[13], landmarks[15], landmarks[17])
                val rawHip     = PoseUtils.calculateAngle(landmarks[23], landmarks[25], landmarks[27])
                val rawKnee    = PoseUtils.calculateAngle(landmarks[25], landmarks[27], landmarks[29])

                // 2) Normalize directly into our inputArray
                inputArray[0][0] = (rawShoulder - means[0]) / stds[0]
                inputArray[0][1] = (rawElbow   - means[1]) / stds[1]
                inputArray[0][2] = (rawHip     - means[2]) / stds[2]
                inputArray[0][3] = (rawKnee    - means[3]) / stds[3]

                // 3) Run inference
                tflite.run(inputArray, outputArray)

                // 4) Read out the results
                val probs   = outputArray[0]
                val maxIdx  = probs.indices.maxByOrNull { probs[it] } ?: -1
                val predict = labels[maxIdx]
                val conf    = probs[maxIdx]

                // 5) Threshold + debounce
                if (conf > 0.8f) {
                    // Match your displayedInstruction logic…
                    if (predict != displayedInstruction && now - lastInstructionChangeTime > instructionCooldown) {
                        displayedInstruction = predict
                        lastInstructionChangeTime = now
                        handleInstruction("Detected: $predict")
                    }
                }

            } else {
                // --- Fallback to heuristic logic ---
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

    fun loadTFLiteModel(context: Context) {
        val fileDescriptor = context.assets.openFd("exercise_classifier.tflite")
        val inputStream = FileInputStream(fileDescriptor.fileDescriptor)
        val fileChannel = inputStream.channel
        val startOffset = fileDescriptor.startOffset
        val declaredLength = fileDescriptor.declaredLength
        val modelBuffer: MappedByteBuffer = fileChannel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength)

        tflite = Interpreter(modelBuffer)
    }

    companion object {
        private var lastUpdateTime = 0L
    }
}
