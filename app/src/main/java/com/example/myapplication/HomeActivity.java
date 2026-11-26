package com.example.myapplication;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.text.DecimalFormat;
import java.util.Random;

public class HomeActivity extends AppCompatActivity {

    private TextView greetingTextView, pointsTextView, tipTextView, goalTextView;
    private ProgressBar goalProgressBar;
    private Button newTipButton, progressButton;
    private LinearLayout calculatorTile, puzzleTile, recyclingTile, soundsTile, networkTile;
    private TextView networkTileSubTextView;

    private String[] tips;            // eco tips from strings.xml
    private int lastTipIndex = -1;    // remembers the last tip so it is not repeated
    private final Random random = new Random();
    private final DecimalFormat oneDecimal = new DecimalFormat("0.0"); // Lab 8

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_home);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets safeArea = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(safeArea.left, safeArea.top, safeArea.right, safeArea.bottom);
            return insets;
        });

        // Connect views
        greetingTextView = findViewById(R.id.greetingTextView);
        pointsTextView = findViewById(R.id.pointsTextView);
        tipTextView = findViewById(R.id.tipTextView);
        goalTextView = findViewById(R.id.goalTextView);
        goalProgressBar = findViewById(R.id.goalProgressBar);
        newTipButton = findViewById(R.id.newTipButton);
        progressButton = findViewById(R.id.progressButton);
        calculatorTile = findViewById(R.id.calculatorTile);
        puzzleTile = findViewById(R.id.puzzleTile);
        recyclingTile = findViewById(R.id.recyclingTile);
        soundsTile = findViewById(R.id.soundsTile);
        networkTile = findViewById(R.id.networkTile);
        networkTileSubTextView = findViewById(R.id.networkTileSubTextView);

        // The "userName" Intent extra is only sent by Profile setup.
        // If it is missing, the user came from the splash screen, so welcome them back.
        SharedPreferences prefs = getSharedPreferences("EcoQuestPrefs", MODE_PRIVATE);
        String name = getIntent().getStringExtra("userName");
        if (name == null) {
            name = prefs.getString("name", "Eco hero");
            Toast.makeText(this, "Welcome back, " + name + "!", Toast.LENGTH_SHORT).show();
        }

        // Eco tip of the day (Lab 3: random item from an array)
        tips = getResources().getStringArray(R.array.eco_tips);
        showNewTip();
        newTipButton.setOnClickListener(v -> showNewTip());

        // Feature tiles: each one opens its own Activity with an Intent
        calculatorTile.setOnClickListener(v ->
                startActivity(new Intent(HomeActivity.this, CalculatorActivity.class)));
        puzzleTile.setOnClickListener(v ->
                startActivity(new Intent(HomeActivity.this, PuzzleGalleryActivity.class)));
        recyclingTile.setOnClickListener(v ->
                startActivity(new Intent(HomeActivity.this, RecyclingActivity.class)));
        soundsTile.setOnClickListener(v ->
                startActivity(new Intent(HomeActivity.this, SoundsActivity.class)));
        networkTile.setOnClickListener(v ->
                startActivity(new Intent(HomeActivity.this, NetworkActivity.class)));
        progressButton.setOnClickListener(v ->
                startActivity(new Intent(HomeActivity.this, ProgressActivity.class)));
    }

    // onResume runs every time we come back to Home,
    // so points update after the user uses the calculator
    @Override
    protected void onResume() {
        super.onResume();
        updateStats();
    }

    // Pick a random tip, never the same one twice in a row
    private void showNewTip() {
        int index = random.nextInt(tips.length);
        while (index == lastTipIndex) {
            index = random.nextInt(tips.length);
        }
        lastTipIndex = index;
        tipTextView.setText(tips[index]);
    }

    // Read points and CO2 progress from SharedPreferences and show them
    private void updateStats() {
        SharedPreferences prefs = getSharedPreferences("EcoQuestPrefs", MODE_PRIVATE);
        greetingTextView.setText("Hi, " + prefs.getString("name", "Eco hero"));
        int points = prefs.getInt("points", 0);
        float weeklyGoal = prefs.getFloat("weeklyGoal", 5f);

        // This week's saving only counts if it was saved in the current week
        float weekSaved = 0f;
        if (prefs.getInt("goalWeek", 0) == EcoCalculator.currentWeekKey()) {
            weekSaved = prefs.getFloat("weeklySaved", 0f);
        }

        pointsTextView.setText(points + " eco points");
        goalTextView.setText(oneDecimal.format(weekSaved) + " of "
                + oneDecimal.format(weeklyGoal) + " kg CO₂ saved");

        int percent = (int) ((weekSaved / weeklyGoal) * 100);
        if (percent > 100) {
            percent = 100;
        }
        goalProgressBar.setProgress(percent);

        // Last air-quality reading saved by the Live air & network screen (works offline)
        if (prefs.getLong("aq_savedAt", 0) > 0) {
            int aqi = prefs.getInt("aq_aqi", -1);
            networkTileSubTextView.setText("Air: " + NetworkRules.aqiBand(aqi) + " (AQI " + aqi
                    + ") · via " + prefs.getString("aq_via", "?"));
        }
    }
}
