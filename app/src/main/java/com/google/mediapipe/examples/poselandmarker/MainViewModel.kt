package com.google.mediapipe.examples.poselandmarker

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.google.mediapipe.examples.poselandmarker.helpers.PoseLandmarkerHelper
import com.google.mediapipe.examples.poselandmarker.models.ExerciseEntry
import com.google.mediapipe.examples.poselandmarker.models.ExerciseType

class MainViewModel : ViewModel() {

    private var _model = PoseLandmarkerHelper.MODEL_POSE_LANDMARKER_LITE
    private var _delegate: Int = PoseLandmarkerHelper.DELEGATE_GPU
    private var _minPoseDetectionConfidence: Float =
        PoseLandmarkerHelper.DEFAULT_POSE_DETECTION_CONFIDENCE
    private var _minPoseTrackingConfidence: Float = PoseLandmarkerHelper
        .DEFAULT_POSE_TRACKING_CONFIDENCE
    private var _minPosePresenceConfidence: Float = PoseLandmarkerHelper
        .DEFAULT_POSE_PRESENCE_CONFIDENCE

    val currentDelegate: Int get() = _delegate
    val currentMinPoseDetectionConfidence: Float
        get() =
            _minPoseDetectionConfidence
    val currentMinPoseTrackingConfidence: Float
        get() =
            _minPoseTrackingConfidence
    val currentMinPosePresenceConfidence: Float
        get() =
            _minPosePresenceConfidence

    private val _currentExercise = MutableLiveData<ExerciseType>(ExerciseType.PUSH_UPS)
    val currentExercise: LiveData<ExerciseType> get() = _currentExercise

    private val _exerciseList = MutableLiveData<List<ExerciseEntry>>(emptyList())
    val exerciseList: LiveData<List<ExerciseEntry>> = _exerciseList

    private val _currentInstruction = MutableLiveData<String>("")
    val currentInstruction: LiveData<String> get() = _currentInstruction



    fun setExerciseType(exerciseType: ExerciseType) {
        _currentExercise.value = exerciseType
    }

    fun setExerciseList(list: List<ExerciseEntry>) {
        _exerciseList.value = list
    }

    fun setCurrentInstruction(instruction: String) {
        _currentInstruction.value = instruction
    }
}