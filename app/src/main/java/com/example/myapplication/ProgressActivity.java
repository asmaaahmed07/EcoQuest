package com.example.myapplication;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.text.DecimalFormat;

// My progress: reads everything back from SharedPreferences
public class ProgressActivity extends AppCompatActivity {

    private TextView nameTextView, travelTextView;
    private TextView pointsValueTextView, co2ValueTextView, puzzlesValueTextView;
    private TextView goalTitleTextView, goalPercentTextView, recentTripsTextView;
    private ProgressBar goalProgressBar;

    // Recent trips chart: 5 rows, stored in arrays like the 9 buttons in Lab 5
    private final LinearLayout[] tripRows = new LinearLayout[5];
    private final TextView[] tripLabels = new TextView[5];
    private final TextView[] tripPoints = new TextView[5];
    private final ProgressBar[] tripBars = new ProgressBar[5];

    private final DecimalFormat oneDecimal = new DecimalFormat("0.0");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_progress);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets safeArea = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(safeArea.left, safeArea.top, safeArea.right, safeArea.bottom);
            return insets;
        });

        ImageButton backButton = findViewById(R.id.backButton);
        Button editProfileButton = findViewById(R.id.editProfileButton);
        nameTextView = findViewById(R.id.nameTextView);
        travelTextView = findViewById(R.id.travelTextView);
        pointsValueTextView = findViewById(R.id.pointsValueTextView);
        co2ValueTextView = findViewById(R.id.co2ValueTextView);
        puzzlesValueTextView = findViewById(R.id.puzzlesValueTextView);
        goalTitleTextView = findViewById(R.id.goalTitleTextView);
        goalPercentTextView = findViewById(R.id.goalPercentTextView);
        goalProgressBar = findViewById(R.id.goalProgressBar);
        recentTripsTextView = findViewById(R.id.recentTripsTextView);

        tripRows[0] = findViewById(R.id.tripRow0);
        tripRows[1] = findViewById(R.id.tripRow1);
        tripRows[2] = findViewById(R.id.tripRow2);
        tripRows[3] = findViewById(R.id.tripRow3);
        tripRows[4] = findViewById(R.id.tripRow4);
        tripLabels[0] = findViewById(R.id.tripLabel0);
        tripLabels[1] = findViewById(R.id.tripLabel1);
        tripLabels[2] = findViewById(R.id.tripLabel2);
        tripLabels[3] = findViewById(R.id.tripLabel3);
        tripLabels[4] = findViewById(R.id.tripLabel4);
        tripPoints[0] = findViewById(R.id.tripPoints0);
        tripPoints[1] = findViewById(R.id.tripPoints1);
        tripPoints[2] = findViewById(R.id.tripPoints2);
        tripPoints[3] = findViewById(R.id.tripPoints3);
        tripPoints[4] = findViewById(R.id.tripPoints4);
        tripBars[0] = findViewById(R.id.tripBar0);
        tripBars[1] = findViewById(R.id.tripBar1);
        tripBars[2] = findViewById(R.id.tripBar2);
        tripBars[3] = findViewById(R.id.tripBar3);
        tripBars[4] = findViewById(R.id.tripBar4);

        backButton.setOnClickListener(v -> finish());

        // Reuse the Profile setup screen in "edit mode"
        editProfileButton.setOnClickListener(v -> {
            Intent intent = new Intent(ProgressActivity.this, ProfileSetupActivity.class);
            intent.putExtra("editMode", true);
            startActivity(intent);
        });
    }

    // Refresh every time the screen is shown (e.g. after editing the profile)
    @Override
    protected void onResume() {
        super.onResume();

        SharedPreferences prefs = getSharedPreferences("EcoQuestPrefs", MODE_PRIVATE);
        String name = prefs.getString("name", "Eco hero");
        String travelMode = prefs.getString("travelMode", "bus");
        int points = prefs.getInt("points", 0);
        float co2Saved = prefs.getFloat("co2Saved", 0f);
        int puzzlesSolved = prefs.getInt("puzzlesSolved", 0);
        float weeklyGoal = prefs.getFloat("weeklyGoal", 5f);
        String recentTrips = prefs.getString("recentTrips", "");

        nameTextView.setText(name);
        travelTextView.setText("Usually travels by " + travelMode.toLowerCase());
        pointsValueTextView.setText(String.valueOf(points));
        co2ValueTextView.setText(oneDecimal.format(co2Saved));
        puzzlesValueTextView.setText(String.valueOf(puzzlesSolved));

        // The weekly goal uses this week's saving; the big number above is all-time
        float weekSaved = 0f;
        if (prefs.getInt("goalWeek", 0) == EcoCalculator.currentWeekKey()) {
            weekSaved = prefs.getFloat("weeklySaved", 0f);
        }
        int percent = (int) ((weekSaved / weeklyGoal) * 100);
        if (percent > 100) {
            percent = 100;
        }
        goalTitleTextView.setText("Weekly goal: " + oneDecimal.format(weeklyGoal) + " kg");
        goalPercentTextView.setText(percent + "%");
        goalProgressBar.setProgress(percent);

        showTripChart(recentTrips);
    }

    // Each saved trip looks like: "Bus · 34.0 km   (+15 pts)"
    private void showTripChart(String recentTrips) {
        // Hide all 5 rows first
        for (int i = 0; i < 5; i++) {
            tripRows[i].setVisibility(View.GONE);
        }

        if (recentTrips.isEmpty()) {
            recentTripsTextView.setVisibility(View.VISIBLE);
            recentTripsTextView.setText(R.string.no_trips);
            return;
        }
        recentTripsTextView.setVisibility(View.GONE);

        String[] lines = recentTrips.split("\n");
        double[] distances = new double[lines.length];
        double longest = 0;

        // Read the km out of each line and remember the longest trip
        for (int i = 0; i < lines.length && i < 5; i++) {
            try {
                String kmPart = lines[i].split(" · ")[1].split(" km")[0];
                distances[i] = Double.parseDouble(kmPart);
            } catch (Exception e) {
                distances[i] = 0; // skip a line that is not in the usual format
            }
            if (distances[i] > longest) {
                longest = distances[i];
            }
        }

        // Fill one row per trip: label, points and a bar sized against the longest trip
        for (int i = 0; i < lines.length && i < 5; i++) {
            String mode = lines[i].split(" · ")[0];
            String points = "";
            if (lines[i].contains("(") && lines[i].contains(")")) {
                points = lines[i].substring(lines[i].indexOf("(") + 1, lines[i].indexOf(")"));
            }

            tripLabels[i].setText(mode + " · " + oneDecimal.format(distances[i]) + " km");
            tripPoints[i].setText(points);

            int percent = 0;
            if (longest > 0) {
                percent = (int) ((distances[i] / longest) * 100);
            }
            tripBars[i].setProgress(percent);
            tripRows[i].setVisibility(View.VISIBLE);
        }
    }
}
