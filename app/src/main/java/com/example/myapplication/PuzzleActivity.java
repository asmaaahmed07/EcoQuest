package com.example.myapplication;

import android.content.SharedPreferences;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.Random;

// Sliding picture puzzle: Lab 5 + the Lab 5 exercise (ImageButtons)
public class PuzzleActivity extends AppCompatActivity {

    private static final int PUZZLE_POINTS = 25; // reward for solving an animal the first time

    ImageButton[] b = new ImageButton[9]; // the 9 tiles (Lab 5)
    int blankPosition = 8;                // where the empty space is now
    int[] board = new int[9];             // board[position] = which piece is there (8 = blank piece)

    private int[] pieces;     // the 9 picture pieces for this animal
    private int fullImage;    // the whole picture
    private int animalIndex;
    private String animalName;
    private String animalFact;

    private int moves = 0;
    private long startTime;               // when this puzzle started (for the time taken)
    private TextView movesTextView;
    private TextView factTextView;        // shows the animal fact after a win (Lab 2: setText)
    private View puzzleGrid;              // the 3 x 3 grid of tiles
    private ImageView fullPictureImageView; // the whole picture, hidden until "Show picture"
    private Button showPictureButton;
    private final Random random = new Random();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_puzzle);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets safeArea = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(safeArea.left, safeArea.top, safeArea.right, safeArea.bottom);
            return insets;
        });

        // Which animal did the user pick in the gallery? (Intent extra)
        animalIndex = getIntent().getIntExtra("animalIndex", 0);
        animalName = getResources().getStringArray(R.array.animal_names)[animalIndex];
        animalFact = getResources().getStringArray(R.array.animal_facts)[animalIndex];
        loadImages(animalIndex);

        TextView titleTextView = findViewById(R.id.puzzleTitleTextView);
        titleTextView.setText(animalName);
        movesTextView = findViewById(R.id.movesTextView);
        factTextView = findViewById(R.id.factTextView);
        puzzleGrid = findViewById(R.id.puzzleGrid);
        fullPictureImageView = findViewById(R.id.fullPictureImageView);
        fullPictureImageView.setImageResource(fullImage);

        ImageButton backButton = findViewById(R.id.backButton);
        Button shuffleButton = findViewById(R.id.shuffleButton);
        showPictureButton = findViewById(R.id.showPictureButton);
        backButton.setOnClickListener(v -> finish());
        shuffleButton.setOnClickListener(v -> startNewGame());
        showPictureButton.setOnClickListener(v -> showPicture());

        // Connect the XML tiles to Java (Lab 5, Task 2 Step 2)
        b[0] = findViewById(R.id.button0);
        b[1] = findViewById(R.id.button1);
        b[2] = findViewById(R.id.button2);
        b[3] = findViewById(R.id.button3);
        b[4] = findViewById(R.id.button4);
        b[5] = findViewById(R.id.button5);
        b[6] = findViewById(R.id.button6);
        b[7] = findViewById(R.id.button7);
        b[8] = findViewById(R.id.button8);

        // Lab 5, Step 3: each tile remembers its fixed position with setTag()
        for (int i = 0; i < 9; i++) {
            b[i].setTag(i);
            b[i].setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    int position = (Integer) v.getTag();
                    moveTile(position);
                    moves++;
                    movesTextView.setText("Moves: " + moves);
                    if (isSolved()) {
                        puzzleSolved();
                    }
                }
            });
        }

        startNewGame();
    }

    // A switch case loads the right set of pictures for the chosen animal
    private void loadImages(int index) {
        switch (index) {
            case 0:
                pieces = new int[]{R.drawable.polarbear_0, R.drawable.polarbear_1, R.drawable.polarbear_2,
                        R.drawable.polarbear_3, R.drawable.polarbear_4, R.drawable.polarbear_5,
                        R.drawable.polarbear_6, R.drawable.polarbear_7, R.drawable.polarbear_8};
                fullImage = R.drawable.polarbear_full;
                break;
            case 1:
                pieces = new int[]{R.drawable.seaturtle_0, R.drawable.seaturtle_1, R.drawable.seaturtle_2,
                        R.drawable.seaturtle_3, R.drawable.seaturtle_4, R.drawable.seaturtle_5,
                        R.drawable.seaturtle_6, R.drawable.seaturtle_7, R.drawable.seaturtle_8};
                fullImage = R.drawable.seaturtle_full;
                break;
            case 2:
                pieces = new int[]{R.drawable.orangutan_0, R.drawable.orangutan_1, R.drawable.orangutan_2,
                        R.drawable.orangutan_3, R.drawable.orangutan_4, R.drawable.orangutan_5,
                        R.drawable.orangutan_6, R.drawable.orangutan_7, R.drawable.orangutan_8};
                fullImage = R.drawable.orangutan_full;
                break;
            case 3:
                pieces = new int[]{R.drawable.tiger_0, R.drawable.tiger_1, R.drawable.tiger_2,
                        R.drawable.tiger_3, R.drawable.tiger_4, R.drawable.tiger_5,
                        R.drawable.tiger_6, R.drawable.tiger_7, R.drawable.tiger_8};
                fullImage = R.drawable.tiger_full;
                break;
            case 4:
                pieces = new int[]{R.drawable.snowleopard_0, R.drawable.snowleopard_1, R.drawable.snowleopard_2,
                        R.drawable.snowleopard_2, R.drawable.snowleopard_4, R.drawable.snowleopard_5,
                        R.drawable.snowleopard_6, R.drawable.snowleopard_7, R.drawable.snowleopard_8};
                fullImage = R.drawable.snowleopard_full;
                break;
            default:
                pieces = new int[]{R.drawable.redpanda_0, R.drawable.redpanda_1, R.drawable.redpanda_2,
                        R.drawable.redpanda_3, R.drawable.redpanda_4, R.drawable.redpanda_5,
                        R.drawable.redpanda_6, R.drawable.redpanda_7, R.drawable.redpanda_8};
                fullImage = R.drawable.redpanda_full;
                break;
        }
    }

    // Put the pieces in order, then shuffle
    private void startNewGame() {
        for (int i = 0; i < 9; i++) {
            board[i] = i;
            b[i].setImageResource(pieces[i]);
        }
        b[8].setImageDrawable(null); // the last tile is the gap
        blankPosition = 8;

        shuffle();

        moves = 0;
        movesTextView.setText("Moves: 0");
        startTime = SystemClock.elapsedRealtime(); // start the clock

        // Hide the fact from the last win and go back to the tiles
        factTextView.setVisibility(View.GONE);
        hidePicture();
    }

    // Shuffle by making 100 random LEGAL moves from the solved puzzle.
    // A completely random arrangement can be impossible to solve,
    // but sliding real tiles backwards always gives a solvable puzzle.
    private void shuffle() {
        do {
            int previousBlank = -1;
            for (int k = 0; k < 100; k++) {
                updateClickables(blankPosition);

                int[] options = new int[4];
                int count = 0;
                for (int i = 0; i < 9; i++) {
                    if (b[i].isClickable() && i != previousBlank) {
                        options[count] = i;
                        count++;
                    }
                }
                previousBlank = blankPosition;
                moveTile(options[random.nextInt(count)]);
            }
        } while (isSolved());
    }

    // Lab 5 Step 4, with pictures instead of numbers:
    // move the clicked piece into the gap, and the gap moves to where it was
    private void moveTile(int position) {
        Drawable picture = b[position].getDrawable();
        b[blankPosition].setImageDrawable(picture);
        b[position].setImageDrawable(null);

        board[blankPosition] = board[position];
        board[position] = 8;

        blankPosition = position;
        updateClickables(blankPosition);
    }

    // Lab 5 Step 5: only tiles next to the gap can be clicked
    public void updateClickables(int blankPosition) {
        // First, make every button unclickable.
        for (int i = 0; i < 9; i++) {
            b[i].setClickable(false);
        }
        // Allow clicks only beside the blank space.
        switch (blankPosition) {
            case 0:
                b[1].setClickable(true);
                b[3].setClickable(true);
                break;
            case 1:
                b[0].setClickable(true);
                b[2].setClickable(true);
                b[4].setClickable(true);
                break;
            case 2:
                b[1].setClickable(true);
                b[5].setClickable(true);
                break;
            case 3:
                b[0].setClickable(true);
                b[4].setClickable(true);
                b[6].setClickable(true);
                break;
            case 4:
                b[1].setClickable(true);
                b[3].setClickable(true);
                b[5].setClickable(true);
                b[7].setClickable(true);
                break;
            case 5:
                b[2].setClickable(true);
                b[4].setClickable(true);
                b[8].setClickable(true);
                break;
            case 6:
                b[3].setClickable(true);
                b[7].setClickable(true);
                break;
            case 7:
                b[4].setClickable(true);
                b[6].setClickable(true);
                b[8].setClickable(true);
                break;
            case 8:
                b[5].setClickable(true);
                b[7].setClickable(true);
                break;
        }
    }

    // Win check: every piece is back in its own position
    private boolean isSolved() {
        for (int i = 0; i < 9; i++) {
            if (board[i] != i) {
                return false;
            }
        }
        return true;
    }

    private void puzzleSolved() {
        b[8].setImageResource(pieces[8]); // fill the gap to show the whole picture
        for (int i = 0; i < 9; i++) {
            b[i].setClickable(false); // the puzzle is finished, so no more moves
        }

        // Give points only the first time this animal is solved
        SharedPreferences prefs = getSharedPreferences("EcoQuestPrefs", MODE_PRIVATE);
        String reward;
        if (!prefs.getBoolean("solved_" + animalIndex, false)) {
            SharedPreferences.Editor editor = prefs.edit();
            editor.putBoolean("solved_" + animalIndex, true);
            editor.putInt("puzzlesSolved", prefs.getInt("puzzlesSolved", 0) + 1);
            editor.putInt("points", prefs.getInt("points", 0) + PUZZLE_POINTS);
            editor.apply();
            reward = "+" + PUZZLE_POINTS + " eco points!";
        } else {
            reward = "Already solved, so no extra points.";
        }

        // Short win message as a Toast (Lab 3 exercise: Toast.LENGTH_LONG)
        long seconds = (SystemClock.elapsedRealtime() - startTime) / 1000; // stop the clock
        Toast.makeText(this, "Well done! Solved in " + moves + " moves and " + seconds
                        + " s. " + reward,
                Toast.LENGTH_LONG).show();

        // A Toast only shows about two lines, so the fact goes in a TextView (Lab 2: setText)
        factTextView.setText("Why the " + animalName.toLowerCase() + " is at risk:\n" + animalFact);
        factTextView.setVisibility(View.VISIBLE);
    }

    // "Show picture" swaps the tiles for the whole picture, tap again to hide it.
    // Same setVisibility() idea as the result cards on the other screens.
    private void showPicture() {
        if (fullPictureImageView.getVisibility() == View.VISIBLE) {
            hidePicture();
        } else {
            puzzleGrid.setVisibility(View.GONE);
            fullPictureImageView.setVisibility(View.VISIBLE);
            showPictureButton.setText(R.string.button_hide_picture);
        }
    }

    private void hidePicture() {
        fullPictureImageView.setVisibility(View.GONE);
        puzzleGrid.setVisibility(View.VISIBLE);
        showPictureButton.setText(R.string.button_show_picture);
    }
}
