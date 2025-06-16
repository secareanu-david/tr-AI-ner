package com.google.mediapipe.examples.poselandmarker.helpers

import android.content.Context
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import org.json.JSONArray

class ExerciseClassifierHelper private constructor(
    private val interpreter: Interpreter,
    val labels: List<String>
) {
    // Input/output buffers
    private val inputArray = Array(1) { FloatArray(9) }
    private val outputArray = Array(1) { FloatArray(labels.size) }

    companion object {
        fun create(context: Context): ExerciseClassifierHelper {
            // Load TFLite model
            val modelBuffer = loadModelFile(context)
            val interpreter = Interpreter(modelBuffer)

            // Load labels
            val labels = loadLabels(context)

            return ExerciseClassifierHelper(interpreter, labels)
        }

        private fun loadModelFile(context: Context): MappedByteBuffer {
            context.assets.openFd("exercise_classifier.tflite").use { modelFd ->
                FileInputStream(modelFd.fileDescriptor).use { inputStream ->
                    return inputStream.channel.map(
                        FileChannel.MapMode.READ_ONLY,
                        modelFd.startOffset,
                        modelFd.declaredLength
                    )
                }
            }
        }

        private fun loadLabels(context: Context): List<String> {
            context.assets.open("labels.json").use { labelStream ->
                val labelBytes = labelStream.readBytes().toString(Charsets.UTF_8)
                return JSONArray(labelBytes).let { arr ->
                    List(arr.length()) { i -> arr.getString(i) }
                }
            }
        }
    }

    fun classify(
        rightShoulderAngle: Float,
        rightElbowAngle: Float,
        rightHipAngle: Float,
        rightKneeAngle: Float,
        leftShoulderAngle: Float,
        leftElbowAngle: Float,
        leftHipAngle: Float,
        leftKneeAngle: Float,
        isHorizontal: Boolean
    ): ClassificationResult {
        // Prepare input
        inputArray[0][0] = rightShoulderAngle
        inputArray[0][1] = rightElbowAngle
        inputArray[0][2] = rightHipAngle
        inputArray[0][3] = rightKneeAngle
        inputArray[0][4] = leftShoulderAngle
        inputArray[0][5] = leftElbowAngle
        inputArray[0][6] = leftHipAngle
        inputArray[0][7] = leftKneeAngle
        inputArray[0][8] = if (isHorizontal) 1f else 0f

        // Run inference
        interpreter.run(inputArray, outputArray)

        // Process results
        val probs = outputArray[0]
        val maxIdx = probs.indices.maxByOrNull { probs[it] } ?: -1
        val confidence = probs[maxIdx]
        val noneIndex = labels.indexOf("None")
        val noneProb = if (noneIndex != -1) probs[noneIndex] else 0f

        return ClassificationResult(
            label = if (noneProb > 0.5f && confidence < 0.5f) "None" else labels[maxIdx],
            confidence = confidence,
            probabilities = probs.toList()
        )
    }

    fun close() {
        interpreter.close()
    }

    data class ClassificationResult(
        val label: String,
        val confidence: Float,
        val probabilities: List<Float>
    )
}