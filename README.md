# MoodTracker

An Android app (Java) that helps you track your moods, see how they change over time, and get suggestions to feel better. It can also detect your mood from a selfie using an on-device AI model.

## Features
- **Choose your mood manually:** Happy, Calm, Sad, Angry or Neutral
- **AI mood detection:** take a photo with the camera and the app detects your facial emotion (Angry, Disgust, Fear, Happy, Sad, Surprise, Neutral) and saves the matching mood automatically
- **Journal:** write and save notes about your day
- **Mood history:** shows your last 20 saved entries with date and time
- **Mood statistics:** shows the total number of recorded moods and how many times each mood was recorded
- **Mood trend:** shows how many moods you recorded on each of your recent days
- **Personal insight:** gives a suggestion based on the mood you recorded most often

## How AI mood detection works
1. Tap the detect mood button. The app asks for camera permission the first time.
2. Take a photo of your face.
3. The photo is resized to 224 x 224 pixels and passed to an ONNX model that runs on the phone with ONNX Runtime.
4. The model picks the most likely of 7 emotions, which is mapped to a saved mood:

| Detected emotion | Saved mood |
|---|---|
| Happy, Surprise | Happy |
| Neutral | Okay |
| Angry | Angry |
| Sad, Fear, Disgust | Sad |

The photo is not saved. Only the mood and the time are stored.

## Screenshots
![Home screen](screenshots/home.jpeg)

![Mood detection](screenshots/detect1.jpeg)

![Mood detection result](screenshots/detect2.jpeg)

## Tech used
- Java
- Android Studio ( Gradle)
- SQLite (local database, table `entries`)
- ONNX Runtime for Android
- Android camera (`MediaStore`) and the Activity Result API
- XML layouts

## Project structure
- `MainActivity.java`: the main screen, mood saving, journal, history, statistics, trend and insights
- `EmotionClassifier.java`: loads the ONNX model and predicts the emotion from an image
- `activity_main.xml`: the layout of the main screen
- `app/src/main/assets/`: where `model.onnx` goes (not included in this repo)

## Model file (required for AI mood detection)
The AI mood detection needs an ONNX face emotion model named `model.onnx`. It is not included in this repo because the file is 327 MB, which is too large for GitHub.

Model I used: `onnx-community/face-emotion-detection-ONNX` from Hugging Face, downloaded on 29 Oct 2026. The original page is no longer available, so I don't know its license and I can't share the file.

To use AI mood detection, put an ONNX model that matches this in `app/src/main/assets/model.onnx`:
- Input: an image named `pixel_values`, 224 x 224, normalised with mean 0.5 and standard deviation 0.5
- Output: 7 scores in this order: Angry, Disgust, Fear, Happy, Sad, Surprise, Neutral

The rest of the app (manual moods, journal, history, statistics and insights) works without the model.
## How to run
1. Clone the repo: `git clone https://github.com/anshusharma2569/MoodTracker.git`
2. Download the model file (see above) and place it in `app/src/main/assets/`
3. Open the folder in Android Studio and wait for Gradle sync to finish
4. Run the app on an emulator or a connected Android phone

## What I learned
- How to store data on the phone with SQLite and show it as history, statistics and trends.
- How to run an AI model (ONNX) on an Android phone and use its output in my app, by mapping 7 detected emotions to 5 moods.
- How to ask for camera permission and take a photo from inside the app.
- GitHub can't hold files over 100 MB, so I kept the 327 MB model out of the repo with .gitignore and shared a download link instead.

## Future ideas
- Use the full-resolution camera photo instead of the small preview image
- Add mood charts
- Let users edit or delete entries
- Make the model smaller so the app is lighter