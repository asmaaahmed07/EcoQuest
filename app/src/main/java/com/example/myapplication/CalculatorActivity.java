package com.example.myapplication;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.text.DecimalFormat;

// Carbon calculator: built on Lab 8 (Temperature Converter)
public class CalculatorActivity extends AppCompatActivity {

    private EditText distanceEditText;
    private Button carButton, busButton, trainButton, bikeButton, calculateButton;
    private LinearLayout resultCard;
    private TextView resultTripTextView, resultSavedTextView, resultPointsTextView;

    private String selectedMode = "";
    private final DecimalFormat twoDecimals = new DecimalFormat("0.00"); // Lab 8
    private final DecimalFormat oneDecimal = new DecimalFormat("0.#");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_calculator);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets safeArea = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout()
                    | WindowInsetsCompat.Type.ime());
            v.setPadding(safeArea.left, safeArea.top, safeArea.right, safeArea.bottom);
            return insets;
        });

        ImageButton backButton = findViewById(R.id.backButton);
        distanceEditText = findViewById(R.id.distanceEditText);
        carButton = findViewById(R.id.carButton);
        busButton = findViewById(R.id.busButton);
        trainButton = findViewById(R.id.trainButton);
        bikeButton = findViewById(R.id.bikeButton);
        calculateButton = findViewById(R.id.calculateButton);
        resultCard = findViewById(R.id.resultCard);
        resultTripTextView = findViewById(R.id.resultTripTextView);
        resultSavedTextView = findViewById(R.id.resultSavedTextView);
        resultPointsTextView = findViewById(R.id.resultPointsTextView);

        backButton.setOnClickListener(v -> finish());

        carButton.setOnClickListener(v -> selectMode(carButton, "Car"));
        busButton.setOnClickListener(v -> selectMode(busButton, "Bus"));
        trainButton.setOnClickListener(v -> selectMode(trainButton, "Train"));
        bikeButton.setOnClickListener(v -> selectMode(bikeButton, "Bike/Walk"));

        // Start with the user's usual travel mode selected
        SharedPreferences prefs = getSharedPreferences("EcoQuestPrefs", MODE_PRIVATE);
        String usualMode = prefs.getString("travelMode", "Bus");
        if (usualMode.equals("Car")) {
            selectMode(carButton, "Car");
        } else if (usualMode.equals("Train")) {
            selectMode(trainButton, "Train");
        } else if (usualMode.equals("Bike/Walk")) {
            selectMode(bikeButton, "Bike/Walk");
        } else {
            selectMode(busButton, "Bus");
        }

        calculateButton.setOnClickListener(v -> calculateTrip());
    }

    // Highlight the chosen mode (same idea as Profile setup)
    private void selectMode(Button chosenButton, String mode) {
        Button[] modeButtons = {carButton, busButton, trainButton, bikeButton};
        for (Button button : modeButtons) {
            button.setBackgroundResource(R.drawable.bg_outline_grey);
            button.setTextColor(ContextCompat.getColor(this, R.color.text_dark));
        }
        chosenButton.setBackgroundResource(R.drawable.bg_option_selected);
        chosenButton.setTextColor(ContextCompat.getColor(this, R.color.eco_green));
        selectedMode = mode;
    }

    // Main method: check input -> calculate -> show result -> save.
    // The screen only coordinates; every rule is in EcoCalculator.
    private void calculateTrip() {
        String distanceText = distanceEditText.getText().toString().trim();

        String error = EcoCalculator.checkDistance(distanceText);
        if (error != null) {
            distanceEditText.setError(error);
            return;
        }
        double distance = Double.parseDouble(distanceText);
        double tripCO2 = EcoCalculator.tripCO2(distance, selectedMode);
        double co2Saved = EcoCalculator.co2Saved(distance, selectedMode);
        int points = EcoCalculator.getPoints(selectedMode);

        showResult(tripCO2, co2Saved, points);
        saveTrip(distance, co2Saved, points);
    }

    private void showResult(double tripCO2, double co2Saved, int points) {
        resultCard.setVisibility(View.VISIBLE);
        resultTripTextView.setText(selectedMode + " trip: " + twoDecimals.format(tripCO2) + " kg CO₂");

        if (co2Saved > 0) {
            resultSavedTextView.setText("You saved " + twoDecimals.format(co2Saved)
                    + " kg compared with driving!");
        } else {
            resultSavedTextView.setText("Driving has the highest emissions. Try the bus, train or bike next time!");
        }

        if (points > 0) {
            resultPointsTextView.setText("+" + points + " eco points");
            Toast.makeText(this, "+" + points + " eco points!", Toast.LENGTH_SHORT).show();
        } else {
            resultPointsTextView.setText("No points this time");
        }
    }

    // Save points, CO2 saved and the trip history to SharedPreferences
    private void saveTrip(double distance, double co2Saved, int points) {
        SharedPreferences prefs = getSharedPreferences("EcoQuestPrefs", MODE_PRIVATE);

        int totalPoints = prefs.getInt("points", 0) + points;
        float totalSaved = prefs.getFloat("co2Saved", 0f) + (float) co2Saved;

        // Weekly goal: start again from zero when a trip is saved in a new week
        int thisWeek = EcoCalculator.currentWeekKey();
        float weeklySaved = 0f;
        if (prefs.getInt("goalWeek", 0) == thisWeek) {
            weeklySaved = prefs.getFloat("weeklySaved", 0f);
        }
        weeklySaved = weeklySaved + (float) co2Saved;

        // Add the new trip at the top of the list, keep the latest 5
        String newTrip = selectedMode + " · " + oneDecimal.format(distance) + " km   (+" + points + " pts)";
        String oldTrips = prefs.getString("recentTrips", "");
        String allTrips = oldTrips.isEmpty() ? newTrip : newTrip + "\n" + oldTrips;

        String[] lines = allTrips.split("\n");
        String recentTrips = "";
        for (int i = 0; i < lines.length && i < 5; i++) {
            if (i > 0) {
                recentTrips = recentTrips + "\n";
            }
            recentTrips = recentTrips + lines[i];
        }

        SharedPreferences.Editor editor = prefs.edit();
        editor.putInt("points", totalPoints);
        editor.putFloat("co2Saved", totalSaved);
        editor.putFloat("weeklySaved", weeklySaved);
        editor.putInt("goalWeek", thisWeek);
        editor.putString("recentTrips", recentTrips);
        editor.apply();
    }
}
