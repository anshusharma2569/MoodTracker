package com.anshu.moodtracker;

import android.os.Bundle;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.graphics.Color;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.provider.MediaStore;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;


public class MainActivity extends AppCompatActivity {

    private TextView[] moodOptions;
    private String selectedMood = "";
    private EditText journalEntry;
    private TextView moodHistory;
    private TextView moodStats;
    private TextView moodTrend;
    private TextView moodFeedback;
    private MoodDatabase database;
    private EmotionClassifier emotionClassifier;
    private Button detectMoodButton;
    private TextView detectedMoodText;

    private ActivityResultLauncher<String> cameraPermissionLauncher;
    private ActivityResultLauncher<Intent> cameraLauncher;

    private final int selectedColor = Color.rgb(225, 215, 250);
    private final int normalColor = Color.WHITE;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        detectMoodButton = findViewById(R.id.btnDetectMood);
        detectedMoodText = findViewById(R.id.txtDetectedMood);

        cameraPermissionLauncher =
                registerForActivityResult(
                        new ActivityResultContracts.RequestPermission(),
                        granted -> {
                            if (granted) {
                                openCamera();
                            } else {
                                Toast.makeText(this,
                                        "Camera permission is needed.",
                                        Toast.LENGTH_SHORT).show();
                            }
                        });

        cameraLauncher =
                registerForActivityResult(
                        new ActivityResultContracts.StartActivityForResult(),
                        result -> {
                            if (result.getResultCode() == RESULT_OK
                                    && result.getData() != null
                                    && result.getData().getExtras() != null) {

                                Bitmap photo = (Bitmap)
                                        result.getData().getExtras().get("data");

                                if (photo != null) {
                                    if (emotionClassifier != null) {
                                        try {
                                            float[] predictions = emotionClassifier.predict(photo);

                                            int bestIndex = 0;

                                            for (int i = 1; i < predictions.length; i++) {
                                                if (predictions[i] > predictions[bestIndex]) {
                                                    bestIndex = i;
                                                }
                                            }

                                            String[] emotions = {
                                                    "Angry", "Disgust", "Fear",
                                                    "Happy", "Sad", "Surprise", "Neutral"
                                            };

                                            String detectedEmotion = emotions[bestIndex];

                                            String savedMood;

                                            switch (detectedEmotion) {
                                                case "Happy":
                                                case "Surprise":
                                                    savedMood = "Happy";
                                                    break;

                                                case "Neutral":
                                                    savedMood = "Okay";
                                                    break;

                                                case "Angry":
                                                    savedMood = "Angry";
                                                    break;

                                                case "Sad":
                                                case "Fear":
                                                case "Disgust":
                                                    savedMood = "Sad";
                                                    break;

                                                default:
                                                    savedMood = "Okay";
                                                    break;
                                            }

                                            saveEntry(savedMood, "");

                                            detectedMoodText.setText(
                                                    "AI detected: " + detectedEmotion
                                                            + "\nSaved mood: " + savedMood
                                            );

                                            loadHistory();
                                            loadMoodStats();
                                            loadMoodTrend();
                                            loadMoodFeedback();


                                            Toast.makeText(this,
                                                    savedMood + " mood saved automatically!",
                                                    Toast.LENGTH_SHORT).show();

                                        } catch (Exception e) {
                                            detectedMoodText.setText(
                                                    "Analysis failed: " + e.getMessage());
                                        }
                                    } else {
                                        detectedMoodText.setText("AI model could not be loaded.");
                                    }
                                }
                            }
                        });



        detectMoodButton.setOnClickListener(v -> {
            loadEmotionModel();

            if (emotionClassifier == null) {
                return;
            }

            if (ContextCompat.checkSelfPermission(
                    this, Manifest.permission.CAMERA)
                    == PackageManager.PERMISSION_GRANTED) {
                openCamera();
            } else {
                cameraPermissionLauncher.launch(
                        Manifest.permission.CAMERA);
            }
        });
        database = new MoodDatabase(this);


        moodOptions = new TextView[]{
                findViewById(R.id.moodHappy),
                findViewById(R.id.moodCalm),
                findViewById(R.id.moodSad),


                findViewById(R.id.moodAngry),
                findViewById(R.id.moodNeutral)
        };

        journalEntry = findViewById(R.id.journalEntry);
        moodHistory = findViewById(R.id.moodHistory);
        moodStats = findViewById(R.id.moodStats);
        moodTrend = findViewById(R.id.moodTrend);
        moodFeedback = findViewById(R.id.moodFeedback);

        Button saveMood = findViewById(R.id.btnSaveMood);
        Button saveJournal = findViewById(R.id.btnSaveJournal);

        // Mood selection
        for (TextView option : moodOptions) {
            option.setOnClickListener(v -> {
                selectedMood = option.getText().toString()
                        .split("\n")[1];

                updateMoodSelection(option);
            });
        }

        // Save mood
        saveMood.setOnClickListener(v -> {
            if (selectedMood.isEmpty()) {
                Toast.makeText(this,
                        "Please select a mood first!",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            saveEntry(selectedMood, "");
            Toast.makeText(this,
                    "Mood saved successfully!",
                    Toast.LENGTH_SHORT).show();

            loadHistory();
            loadMoodStats();
            loadMoodTrend();
            loadMoodFeedback();

        });

        // Save journal
        saveJournal.setOnClickListener(v -> {
            String journal = journalEntry.getText().toString().trim();

            if (journal.isEmpty()) {
                Toast.makeText(this,
                        "Please write something first!",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            saveEntry("", journal);
            journalEntry.setText("");

            Toast.makeText(this,
                    "Journal saved successfully!",
                    Toast.LENGTH_SHORT).show();

            loadHistory();
        });

        loadHistory();
        loadMoodStats();
        loadMoodTrend();
        loadMoodFeedback();

    }

    // Highlight selected mood
    private void updateMoodSelection(TextView selected) {
        for (TextView option : moodOptions) {
            option.setBackgroundColor(normalColor);
        }

        selected.setBackgroundColor(selectedColor);
    }

    // Save data in local database
    private void saveEntry(String mood, String journal) {

        SQLiteDatabase db = database.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put("mood", mood);
        values.put("journal", journal);

        String date = new SimpleDateFormat(
                "dd MMM yyyy, hh:mm a",
                Locale.getDefault()
        ).format(new Date());

        values.put("date", date);

        db.insert("entries", null, values);
    }

    // Display saved history
    private void loadHistory() {

        SQLiteDatabase db = database.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT mood, journal, date FROM entries ORDER BY id DESC LIMIT 20",
                null
        );

        StringBuilder history = new StringBuilder();

        while (cursor.moveToNext()) {

            String mood = cursor.getString(0);
            String journal = cursor.getString(1);
            String date = cursor.getString(2);

            history.append("📅 ").append(date).append("\n");

            if (mood != null && !mood.isEmpty()) {
                history.append("Mood: ").append(mood).append("\n");
            }

            if (journal != null && !journal.isEmpty()) {
                history.append("Journal: ").append(journal).append("\n");
            }

            history.append("\n");
        }

        cursor.close();

        if (history.length() == 0) {
            moodHistory.setText("Your saved moods will appear here.");
        } else {
            moodHistory.setText(history.toString());
        }
    }

    // Calculate mood statistics
    private void loadMoodStats() {

        SQLiteDatabase db = database.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT mood, COUNT(*) FROM entries " +
                        "WHERE mood IS NOT NULL AND mood != '' " +
                        "GROUP BY mood",
                null
        );

        int total = 0;
        StringBuilder stats = new StringBuilder();

        while (cursor.moveToNext()) {

            String mood = cursor.getString(0);
            int count = cursor.getInt(1);

            total += count;

            stats.append(mood)
                    .append(": ")
                    .append(count)
                    .append("\n");
        }

        cursor.close();

        stats.insert(0, "Total moods recorded: " + total + "\n\n");

        if (total == 0) {
            moodStats.setText("No mood records yet.");
        } else {
            moodStats.setText(stats.toString());
        }
    }

    // Calculate weekly mood trend
    private void loadMoodTrend() {

        SQLiteDatabase db = database.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT substr(date, 1, 11), COUNT(*) FROM entries " +
                        "WHERE mood IS NOT NULL AND mood != '' " +
                        "GROUP BY substr(date, 1, 11) " +
                        "ORDER BY MAX(id) DESC LIMIT 7",
                null
        );



        StringBuilder trend = new StringBuilder();
        trend.append("Your recent mood records:\n\n");

        while (cursor.moveToNext()) {
            String date = cursor.getString(0);
            int count = cursor.getInt(1);

            trend.append(date)
                    .append(": ")
                    .append(count)
                    .append(" moods\n");
        }

        cursor.close();

        moodTrend.setText(trend.toString());
    }



    // Generate personal mood feedback

    private void loadMoodFeedback() {

        SQLiteDatabase db = database.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT mood, COUNT(*) AS total FROM entries " +
                        "WHERE mood IS NOT NULL AND mood != '' " +
                        "GROUP BY mood ORDER BY total DESC LIMIT 1",
                null
        );

        if (cursor.moveToFirst()) {

            String mood = cursor.getString(0);
            int count = cursor.getInt(1);

            String suggestion = "";

            switch (mood.toLowerCase()) {

                case "happy":
                    suggestion = "You have been feeling happy! 💜 " +
                            "That's wonderful. Keep doing the things you love, " +
                            "spend time with people who make you smile, " +
                            "and continue this positive routine.";
                    break;

                case "sad":
                    suggestion = "You seem to have experienced some sad moments. 💜 " +
                            "Try talking to a close friend or family member " +
                            "about how you feel. You can also write your thoughts " +
                            "in your journal or take some time for yourself.";
                    break;

                case "angry":
                    suggestion = "You have recorded feelings of anger. 💜 " +
                            "Try taking a short break, practising slow breathing, " +
                            "or going for a peaceful walk. When you feel ready, " +
                            "express what is bothering you calmly.";
                    break;

                case "calm":
                    suggestion = "You have been feeling calm. 💜 " +
                            "Keep making time for activities that help you relax. " +
                            "Continue maintaining a peaceful routine.";
                    break;

                case "okay":
                case "neutral":
                    suggestion = "Your mood has been mostly okay. 💜 " +
                            "Keep checking in with yourself, enjoy small moments, " +
                            "and make time for activities you enjoy.";
                    break;

                default:
                    suggestion = "Take some time to understand your feelings. 💜 " +
                            "Writing in your journal or talking to someone you trust " +
                            "may help.";
                    break;
            }

            moodFeedback.setText(
                    "💜 Personal Insight\n\n" +
                            suggestion +
                            "\n\nMost recorded mood: " + mood +
                            " (" + count + " times)"
            );

        } else {

            moodFeedback.setText(
                    "💜 Personal Insight\n\n" +
                            "Start recording your moods to receive personal suggestions!"
            );
        }

        cursor.close();
    }

    // Local SQLite database
    private static class



    MoodDatabase extends SQLiteOpenHelper {

        private static final String DATABASE_NAME = "MoodTracker.db";
        private static final int DATABASE_VERSION = 1;

        MoodDatabase(MainActivity context) {
            super(context, DATABASE_NAME, null, DATABASE_VERSION);
        }

        @Override
        public void onCreate(SQLiteDatabase db) {

            String query = "CREATE TABLE entries (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "mood TEXT, " +
                    "journal TEXT, " +
                    "date TEXT)";

            db.execSQL(query);
        }

        @Override
        public void onUpgrade(SQLiteDatabase db,
                              int oldVersion, int newVersion) {
            // Future database upgrades will go here.
        }
    }
    private void loadEmotionModel() {
        if (emotionClassifier == null) {
            try {
                emotionClassifier = new EmotionClassifier(this);
            } catch (Exception e) {
                Toast.makeText(this,
                        "Could not load AI model: " + e.getMessage(),
                        Toast.LENGTH_LONG).show();
            }
        }
    }
    private void openCamera() {
        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);

        try {
            cameraLauncher.launch(intent);
        } catch (Exception e) {
            Toast.makeText(this,
                    "Unable to open camera: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }
}
