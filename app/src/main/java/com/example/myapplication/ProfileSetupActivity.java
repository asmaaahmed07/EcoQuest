package com.example.myapplication;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class ProfileSetupActivity extends AppCompatActivity {

    private EditText nameEditText;
    private EditText goalEditText;
    private Button carButton, busButton, trainButton, bikeButton;
    private Button startButton;

    private String selectedMode = ""; // stays empty until the user picks a travel mode
    private boolean editMode;          // true when opened from "Edit profile and goal"

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_profile_setup);

        // Same insets as Lab 6, plus ime() so the keyboard pushes the form up
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets safeArea = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout()
                    | WindowInsetsCompat.Type.ime());
            v.setPadding(safeArea.left, safeArea.top, safeArea.right, safeArea.bottom);
            return insets;
        });

        // Connect Java variables to the XML views (Lab 4)
        nameEditText = findViewById(R.id.nameEditText);
        goalEditText = findViewById(R.id.goalEditText);
        carButton = findViewById(R.id.carButton);
        busButton = findViewById(R.id.busButton);
        trainButton = findViewById(R.id.trainButton);
        bikeButton = findViewById(R.id.bikeButton);
        startButton = findViewById(R.id.startButton);

        // Travel mode buttons
        carButton.setOnClickListener(v -> selectMode(carButton, "Car"));
        busButton.setOnClickListener(v -> selectMode(busButton, "Bus"));
        trainButton.setOnClickListener(v -> selectMode(trainButton, "Train"));
        bikeButton.setOnClickListener(v -> selectMode(bikeButton, "Bike/Walk"));

        // Start button
        startButton.setOnClickListener(v -> saveProfile());

        // Edit mode: fill the form with the saved profile
        editMode = getIntent().getBooleanExtra("editMode", false);
        if (editMode) {
            fillSavedProfile();
        }
    }

    private void fillSavedProfile() {
        SharedPreferences prefs = getSharedPreferences("EcoQuestPrefs", MODE_PRIVATE);
        nameEditText.setText(prefs.getString("name", ""));
        goalEditText.setText(String.valueOf(prefs.getFloat("weeklyGoal", 5f)));
        startButton.setText("Save changes");

        String savedMode = prefs.getString("travelMode", "");
        if (savedMode.equals("Car")) {
            selectMode(carButton, "Car");
        } else if (savedMode.equals("Bus")) {
            selectMode(busButton, "Bus");
        } else if (savedMode.equals("Train")) {
            selectMode(trainButton, "Train");
        } else if (savedMode.equals("Bike/Walk")) {
            selectMode(bikeButton, "Bike/Walk");
        }
    }

    // Highlight the chosen travel mode and un-highlight the other three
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

    // Check the form, save it, then open Home
    private void saveProfile() {
        String name = nameEditText.getText().toString().trim();
        String goalText = goalEditText.getText().toString().trim();

        // 1. Name must not be empty
        if (name.isEmpty()) {
            nameEditText.setError("Please enter your name");
            return;
        }

        // 2. A travel mode must be chosen
        if (selectedMode.isEmpty()) {
            Toast.makeText(this, "Please choose how you usually travel", Toast.LENGTH_SHORT).show();
            return;
        }

        // 3. Goal must not be empty (Lab 8 "no value entered" check)
        if (goalText.isEmpty()) {
            goalEditText.setError("Please enter a weekly goal");
            return;
        }

        // 4. Goal must be a number (Lab 8 exercise: try/catch around parsing)
        double goal;
        try {
            goal = Double.parseDouble(goalText);
        } catch (NumberFormatException e) {
            goalEditText.setError("Numbers only, e.g. 5");
            return;
        }

        // 5. Goal must be positive
        if (goal <= 0) {
            goalEditText.setError("Goal must be more than 0");
            return;
        }

        // Everything is valid: save to SharedPreferences
        SharedPreferences prefs = getSharedPreferences("EcoQuestPrefs", MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString("name", name);
        editor.putString("travelMode", selectedMode);
        editor.putFloat("weeklyGoal", (float) goal);
        editor.putBoolean("hasProfile", true);

        // Only start points and CO2 at zero the first time,
        // so editing the profile later does not wipe progress
        if (!prefs.contains("points")) {
            editor.putInt("points", 0);
            editor.putFloat("co2Saved", 0f);
        }
        editor.apply();

        // Editing: just go back to My progress
        if (editMode) {
            Toast.makeText(this, "Profile updated", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        Toast.makeText(this, "Welcome to EcoQuest, " + name + "!", Toast.LENGTH_SHORT).show();

        // Open Home and pass the name with an Intent extra
        Intent intent = new Intent(ProfileSetupActivity.this, HomeActivity.class);
        intent.putExtra("userName", name);
        startActivity(intent);
        finish(); // Back from Home should not return to the setup form
    }
}
