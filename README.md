# tr-AI-ner

**An Android personal trainer that watches you exercise through the camera and corrects your form in real time.**

Point the phone at yourself and start moving. The app detects your body pose, recognises which exercise you are doing, compares your joint angles with the target angles for that exercise, and tells you out loud what to fix. It counts your repetitions, plays a sound when you complete one, and saves your progress to your profile.

> B.Sc. thesis project, Applied Computer Science, Transilvania University of Brasov.

<!-- Add screenshots here, for example:
<p align="center"><img src="docs/screenshot-camera.png" width="250"> <img src="docs/screenshot-profile.png" width="250"></p>
-->

## Features

- **Live pose tracking** from the back camera with a skeleton overlay on top of the video
- **Automatic exercise recognition** for push-ups, squats, pull-ups, bicep curls and triceps extensions
- **Form correction:** joint angles are compared with the target start and finish positions of the exercise, and the skeleton is colour-coded to show what is right or wrong
- **Voice coaching:** spoken instructions such as "Bend your elbow" or "Straighten your knee" through text-to-speech
- **Repetition counting** against a target, with a sound when you finish a rep
- **Ready-made workouts:** Easy (bicep curls 12, triceps extensions 15), Advanced (pull-ups 10, push-ups 15, squats 20) and Custom
- **Accounts and progress:** register and log in, and see your workout history as a bar chart on your profile. Progress is stored locally and synced to the cloud when you are online
- **Gallery mode:** run pose detection on an image or a video from your phone
- **Selectable pose model** (lite, full or heavy) and confidence thresholds, to trade speed for accuracy

## How it works

```
Camera frame (CameraX)
   -> MediaPipe Pose Landmarker (body landmarks)
   -> joint angles: shoulders, elbows, hips, knees (left and right) + torso orientation
   -> exercise classifier (custom MLP, TensorFlow Lite): push-up / squat / pull-up / bicep curl / triceps extension / none
   -> angle check against the exercise's target positions
   -> coloured overlay + spoken feedback + repetition count
```

The exercise classifier is a small neural network trained with Keras on joint angles. It takes 9 inputs (8 joint angles and a horizontal-body flag) and outputs one of six classes. It is exported to TensorFlow Lite and runs fully on the device, so recognition works without an internet connection.

## Built with

| Area | Tools |
|---|---|
| Language | Kotlin |
| Platform | Android (min SDK 24, target SDK 35), Gradle, View Binding, Navigation component |
| Camera | CameraX |
| Pose estimation | MediaPipe Tasks Vision (Pose Landmarker) |
| Exercise classifier | Keras MLP converted to TensorFlow Lite, run with LiteRT |
| Voice feedback | Android Text-to-Speech |
| Accounts and sync | Firebase Authentication, Cloud Firestore |
| Local storage | Room (offline use) |
| UI | Material Components, Lottie animations, MPAndroidChart |

## Getting started

**Requirements:** Android Studio and a physical Android device running Android 7.0 (API 24) or later with developer mode enabled. The camera features need a real device.

1. Clone the repository: `git clone https://github.com/secareanu-david/tr-AI-ner.git`
2. Open the project folder in Android Studio and let Gradle sync. The MediaPipe pose models are downloaded automatically by `app/download_tasks.gradle`.
3. Connect your phone and run the app.
4. To use accounts and sync with your own backend, create a Firebase project (Authentication and Firestore) and replace `app/google-services.json` with your own file.

## Project structure

```
app/src/main/
  java/com/trainer/app/
    helpers/      pose detection, exercise classifier, angle logic, text-to-speech, user data
    fragment/     camera and gallery screens
    auth/         login, registration, profile
    models/       exercises, workouts, user entities
    utils/        pose maths, colours, network checks
  assets/         exercise_classifier.tflite, labels.json, MediaPipe pose models
```

## Credits

The pose detection pipeline is adapted from the MediaPipe Pose Landmarker Android example by Google (Apache License 2.0).

## Author

David-Daniel Secareanu, [GitHub](https://github.com/secareanu-david), [LinkedIn](https://linkedin.com/in/david-secareanu339711b7)
