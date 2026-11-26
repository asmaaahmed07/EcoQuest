package com.example.myapplication;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

// Puzzle rewards gallery: points unlock new animals
public class PuzzleGalleryActivity extends AppCompatActivity {

    // The 6 cards in the layout, in the same order as animal_names in strings.xml
    private final int[] cardIds = {R.id.card0, R.id.card1, R.id.card2, R.id.card3, R.id.card4, R.id.card5};
    private final int[] imageIds = {R.id.cardImage0, R.id.cardImage1, R.id.cardImage2,
            R.id.cardImage3, R.id.cardImage4, R.id.cardImage5};
    private final int[] nameIds = {R.id.cardName0, R.id.cardName1, R.id.cardName2,
            R.id.cardName3, R.id.cardName4, R.id.cardName5};
    private final int[] statusIds = {R.id.cardStatus0, R.id.cardStatus1, R.id.cardStatus2,
            R.id.cardStatus3, R.id.cardStatus4, R.id.cardStatus5};
    private final int[] fullImages = {R.drawable.polarbear_full, R.drawable.seaturtle_full,
            R.drawable.orangutan_full, R.drawable.tiger_full, R.drawable.snowleopard_full,
            R.drawable.redpanda_full};

    private String[] animalNames;
    private int[] unlockPoints;

    private TextView galleryPointsTextView, nextUnlockTextView;
    private ProgressBar unlockProgressBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_puzzle_gallery);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets safeArea = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(safeArea.left, safeArea.top, safeArea.right, safeArea.bottom);
            return insets;
        });

        ImageButton backButton = findViewById(R.id.backButton);
        backButton.setOnClickListener(v -> finish());

        galleryPointsTextView = findViewById(R.id.galleryPointsTextView);
        nextUnlockTextView = findViewById(R.id.nextUnlockTextView);
        unlockProgressBar = findViewById(R.id.unlockProgressBar);

        animalNames = getResources().getStringArray(R.array.animal_names);
        unlockPoints = getResources().getIntArray(R.array.animal_unlock_points);

        // Set up each card: picture, name and what happens on tap
        for (int i = 0; i < 6; i++) {
            ImageView image = findViewById(imageIds[i]);
            TextView name = findViewById(nameIds[i]);
            LinearLayout card = findViewById(cardIds[i]);

            image.setImageResource(fullImages[i]);
            name.setText(animalNames[i]);

            final int index = i;
            card.setOnClickListener(v -> openPuzzle(index));
        }
    }

    // onResume so cards update after solving a puzzle or earning points
    @Override
    protected void onResume() {
        super.onResume();
        updateCards();
    }

    private void openPuzzle(int index) {
        int points = getPoints();
        if (points >= unlockPoints[index]) {
            Intent intent = new Intent(PuzzleGalleryActivity.this, PuzzleActivity.class);
            intent.putExtra("animalIndex", index);
            startActivity(intent);
        } else {
            int needed = unlockPoints[index] - points;
            Toast.makeText(this, "Earn " + needed + " more points to unlock the "
                    + animalNames[index].toLowerCase(), Toast.LENGTH_SHORT).show();
        }
    }

    private void updateCards() {
        SharedPreferences prefs = getSharedPreferences("EcoQuestPrefs", MODE_PRIVATE);
        int points = getPoints();
        galleryPointsTextView.setText(points + " eco points");

        for (int i = 0; i < 6; i++) {
            ImageView image = findViewById(imageIds[i]);
            TextView status = findViewById(statusIds[i]);

            if (points >= unlockPoints[i]) {
                image.setAlpha(1f);
                if (prefs.getBoolean("solved_" + i, false)) {
                    status.setText("Solved ✓");
                } else {
                    status.setText("Play now");
                }
                status.setTextColor(ContextCompat.getColor(this, R.color.eco_green));
            } else {
                image.setAlpha(0.25f); // greyed out = locked
                status.setText("🔒 Unlocks at " + unlockPoints[i] + " pts");
                status.setTextColor(ContextCompat.getColor(this, R.color.text_grey));
            }
        }

        // Find the next animal that is still locked
        int nextUnlock = -1;
        for (int i = 0; i < 6; i++) {
            if (unlockPoints[i] > points) {
                nextUnlock = unlockPoints[i];
                break;
            }
        }

        if (nextUnlock == -1) {
            nextUnlockTextView.setText("All animals unlocked!");
            unlockProgressBar.setProgress(100);
        } else {
            nextUnlockTextView.setText("Next unlock at " + nextUnlock);
            unlockProgressBar.setProgress(points * 100 / nextUnlock);
        }
    }

    private int getPoints() {
        SharedPreferences prefs = getSharedPreferences("EcoQuestPrefs", MODE_PRIVATE);
        return prefs.getInt("points", 0);
    }
}
