package com.example.myapplication;

import android.media.MediaPlayer;
import android.os.Bundle;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

// Nature sounds: built on Lab 7 (MediaPlayer + Play/Pause toggle)
public class SoundsActivity extends AppCompatActivity {

    private final int[] soundFiles = {R.raw.rain, R.raw.forest, R.raw.ocean};
    private final int[] soundImages = {R.drawable.sound_rain, R.drawable.sound_forest, R.drawable.sound_ocean};
    private final String[] soundNames = {"Rain", "Forest birds", "Ocean waves"};

    private MediaPlayer mediaPlayer;
    private Button playPauseButton;
    private Button[] soundButtons;
    private ImageView soundImageView;
    private TextView nowPlayingTextView;
    private CheckBox loopCheckBox;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_sounds);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets safeArea = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(safeArea.left, safeArea.top, safeArea.right, safeArea.bottom);
            return insets;
        });

        ImageButton backButton = findViewById(R.id.backButton);
        playPauseButton = findViewById(R.id.playPauseButton);
        soundImageView = findViewById(R.id.soundImageView);
        nowPlayingTextView = findViewById(R.id.nowPlayingTextView);
        loopCheckBox = findViewById(R.id.loopCheckBox);
        soundButtons = new Button[]{
                findViewById(R.id.rainButton),
                findViewById(R.id.forestButton),
                findViewById(R.id.oceanButton)
        };

        backButton.setOnClickListener(v -> finish());

        // Choosing a sound loads it and starts playing
        for (int i = 0; i < soundButtons.length; i++) {
            final int index = i;
            soundButtons[i].setOnClickListener(v -> selectSound(index, true));
        }

        // Lab 7: toggle between Play and Pause using isPlaying()
        playPauseButton.setOnClickListener(v -> {
            if (mediaPlayer == null) {
                Toast.makeText(SoundsActivity.this, "Unable to load the audio file.",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            if (mediaPlayer.isPlaying()) {
                pauseSound();
            } else {
                startSound();
            }
        });

        // Turn looping on or off for the current sound
        loopCheckBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (mediaPlayer != null) {
                mediaPlayer.setLooping(isChecked);
            }
        });

        selectSound(0, false); // load Rain, but wait for the user to press Play
    }

    private void selectSound(int index, boolean playNow) {
        // Stop and release the old sound before loading a new one
        if (mediaPlayer != null) {
            mediaPlayer.release();
            mediaPlayer = null;
        }

        mediaPlayer = MediaPlayer.create(this, soundFiles[index]);
        playPauseButton.setText("Play");
        if (mediaPlayer == null) {
            Toast.makeText(this, "Unable to load the audio file.", Toast.LENGTH_SHORT).show();
            return;
        }

        mediaPlayer.setLooping(loopCheckBox.isChecked());

        // Lab 7 exercise: when the sound ends, the button goes back to "Play"
        mediaPlayer.setOnCompletionListener(mp -> playPauseButton.setText("Play"));

        soundImageView.setImageResource(soundImages[index]);
        nowPlayingTextView.setText(soundNames[index]);

        // Highlight the chosen sound in the list
        for (int i = 0; i < soundButtons.length; i++) {
            if (i == index) {
                soundButtons[i].setBackgroundResource(R.drawable.bg_option_selected);
                soundButtons[i].setTextColor(ContextCompat.getColor(this, R.color.eco_green));
            } else {
                soundButtons[i].setBackgroundResource(R.drawable.bg_outline_grey);
                soundButtons[i].setTextColor(ContextCompat.getColor(this, R.color.text_dark));
            }
        }

        if (playNow) {
            startSound();
        }
    }

    public void startSound() {
        if (mediaPlayer != null) {
            mediaPlayer.start();
            playPauseButton.setText("Pause");
        }
    }

    public void pauseSound() {
        if (mediaPlayer != null && mediaPlayer.isPlaying()) {
            mediaPlayer.pause();
        }
        playPauseButton.setText("Play");
    }

    // Pause when the user leaves the screen (e.g. presses Home)
    @Override
    protected void onPause() {
        super.onPause();
        pauseSound();
    }

    // Lab 7: release the MediaPlayer when the activity is destroyed
    @Override
    protected void onDestroy() {
        if (mediaPlayer != null) {
            mediaPlayer.release();
            mediaPlayer = null;
        }
        super.onDestroy();
    }
}
