package com.google.mediapipe.examples.poselandmarker

import android.content.Context
import android.graphics.Canvas
import android.media.SoundPool
import android.util.AttributeSet
import android.view.View
import com.google.mediapipe.examples.poselandmarker.helpers.DrawingHelper
import com.google.mediapipe.examples.poselandmarker.helpers.ExerciseHelper
import com.google.mediapipe.examples.poselandmarker.helpers.ExerciseHelper.getTorsoOrientation
import com.google.mediapipe.examples.poselandmarker.helpers.TtsHelper
import com.google.mediapipe.examples.poselandmarker.models.ExerciseType
import com.google.mediapipe.examples.poselandmarker.utils.PoseUtils
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarkerResult
import org.json.JSONArray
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
    private lateinit var labels: List<String>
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
            inputArray  = Array(1) { FloatArray(9) }           // 1×9 input
            outputArray = Array(1) { FloatArray(labels.size) } // 1×N output
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val allPoses = results?.landmarks() ?: return
        if (allPoses.isEmpty()) {
            // no person => skip all drawing and inference
            return
        }

        results?.landmarks()?.forEach { landmarks ->
            val now = System.currentTimeMillis()

            if (currentExercise == ExerciseType.WORKOUT) {

                // Make sure we’ve initialized our buffers…
                if (!::inputArray.isInitialized || !::outputArray.isInitialized) return

                val requiredIndices = listOf(11, 12, 13, 14, 15, 16, 23, 24, 25, 26, 27, 28)

                if (requiredIndices.any { idx ->
                        idx >= landmarks.size ||
                                landmarks[idx].visibility().get() < 0.8f ||
                                landmarks[idx].presence().get() < 0.5f
                    }) {
                    return  // go on to the next pose
                }

                // 1) Grab raw angles
                val rightShoulderAngle = PoseUtils.calculateAngle(landmarks[23], landmarks[11], landmarks[13])
                val rightElbowAngle   = PoseUtils.calculateAngle(landmarks[11], landmarks[13], landmarks[15])
                val rightHipAngle     = PoseUtils.calculateAngle(landmarks[11], landmarks[23], landmarks[25])
                val rightKneeAngle    = PoseUtils.calculateAngle(landmarks[23], landmarks[25], landmarks[27])

                val leftShoulderAngle = PoseUtils.calculateAngle(landmarks[24], landmarks[12], landmarks[14])
                val leftElbowAngle   = PoseUtils.calculateAngle(landmarks[12], landmarks[14], landmarks[16])
                val leftHipAngle     = PoseUtils.calculateAngle(landmarks[12], landmarks[24], landmarks[26])
                val leftKneeAngle    = PoseUtils.calculateAngle(landmarks[24], landmarks[26], landmarks[28])

                inputArray[0][0] = rightShoulderAngle
                inputArray[0][1] = rightElbowAngle
                inputArray[0][2] = rightHipAngle
                inputArray[0][3] = rightKneeAngle
                inputArray[0][4] = leftShoulderAngle
                inputArray[0][5] = leftElbowAngle
                inputArray[0][6] = leftHipAngle
                inputArray[0][7] = leftKneeAngle
                inputArray[0][8] = if (getTorsoOrientation(landmarks[23], landmarks[11]) == "HORIZONTAL") 1f else 0f
                // 2) Run inference
                tflite.run(inputArray, outputArray)

                // 3) Read out the results
                val probs   = outputArray[0]
                val maxIdx  = probs.indices.maxByOrNull { probs[it] } ?: -1
                val predict = labels[maxIdx]
                val conf    = probs[maxIdx]

                // 4) Threshold + debounce
                if (conf > 0.90f ) { //&& predict != "NaN"
                    if (predict != displayedInstruction && now - lastInstructionChangeTime > instructionCooldown) {
                        displayedInstruction = predict
                        lastInstructionChangeTime = now
                        handleInstruction("Detected: $predict")
                    }
                }

            } else {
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

    fun loadTFLiteModel(context: Context) {
        val modelFd = context.assets.openFd("exercise_classifier.tflite")
        val inputStream = FileInputStream(modelFd.fileDescriptor)
        val fileChannel = inputStream.channel
        val startOffset = modelFd.startOffset
        val declaredLength = modelFd.declaredLength
        val modelBuffer: MappedByteBuffer = fileChannel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength)

        tflite = Interpreter(modelBuffer)

        val labelStream = context.assets.open("labels.json")
        val labelBytes = labelStream.readBytes().toString(Charsets.UTF_8)
        labels = JSONArray(labelBytes).let { arr ->
            List(arr.length()) { i -> arr.getString(i) }
        }
    }

    companion object {
        private var lastUpdateTime = 0L
    }
}
