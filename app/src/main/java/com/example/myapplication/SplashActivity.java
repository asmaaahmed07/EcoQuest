package com.example.myapplication;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class SplashActivity extends AppCompatActivity {

    private static final int SPLASH_DELAY = 2000; // 2 seconds

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_splash);

        // Keep content clear of the status bar and camera cutout (from Lab 6)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets safeArea = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(safeArea.left, safeArea.top, safeArea.right, safeArea.bottom);
            return insets;
        });

        // Wait 2 seconds, then move on
        new Handler(Looper.getMainLooper()).postDelayed(() -> openNextScreen(), SPLASH_DELAY);
    }

    // Decide where to go: Profile setup on first launch, Home after that
    private void openNextScreen() {
        if (isFinishing()) {
            return; // user pressed Back during the splash
        }

        SharedPreferences prefs = getSharedPreferences("EcoQuestPrefs", MODE_PRIVATE);
        boolean hasProfile = prefs.getBoolean("hasProfile", false);

        Intent intent;
        if (hasProfile) {
            intent = new Intent(SplashActivity.this, HomeActivity.class);
        } else {
            intent = new Intent(SplashActivity.this, ProfileSetupActivity.class);
        }
        startActivity(intent);
        finish(); // close the splash so Back does not return to it
    }
}
