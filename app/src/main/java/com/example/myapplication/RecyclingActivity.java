package com.example.myapplication;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.text.DecimalFormat;

public class RecyclingActivity extends AppCompatActivity {

    // Renfrewshire Council household waste recycling centres (renfrewshire.gov.uk).
    // Coordinates are approximate: check each one on Google Maps before your demo.
    private final String[] siteNames = {
            "Paisley Recycling Centre",
            "Linwood Recycling Centre",
            "Johnstone Recycling Centre",
            "Renfrew Recycling Centre",
            "Erskine Recycling Centre"
    };
    private final String[] siteAddresses = {
            "Underwood Road, Paisley, PA3 1TL",
            "Middleton Road, Linwood, PA3 3DP",
            "Miller Street, Johnstone, PA5 8HP",
            "Haining Road, Renfrew, PA4 0AJ",
            "Barrhill Road, Erskine, PA8 6BU"
    };
    private final double[] siteLatitudes = {55.8510, 55.8470, 55.8330, 55.8800, 55.9010};
    private final double[] siteLongitudes = {-4.4380, -4.4920, -4.5110, -4.3880, -4.4510};

    private TextView locationTextView;

    // One card per centre, stored in arrays like the 9 buttons in Lab 5
    private final LinearLayout[] siteCards = new LinearLayout[5];
    private final TextView[] siteDistances = new TextView[5];
    private final TextView[] nearestTags = new TextView[5];
    private TrackGPS gps;
    private int nearestSite = -1;

    private final DecimalFormat oneDecimal = new DecimalFormat("0.0");
    private final DecimalFormat fourDecimals = new DecimalFormat("0.0000");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_recycling);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets safeArea = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(safeArea.left, safeArea.top, safeArea.right, safeArea.bottom);
            return insets;
        });

        ImageButton backButton = findViewById(R.id.backButton);
        Button findButton = findViewById(R.id.findButton);
        locationTextView = findViewById(R.id.locationTextView);

        siteCards[0] = findViewById(R.id.siteCard0);
        siteCards[1] = findViewById(R.id.siteCard1);
        siteCards[2] = findViewById(R.id.siteCard2);
        siteCards[3] = findViewById(R.id.siteCard3);
        siteCards[4] = findViewById(R.id.siteCard4);
        siteDistances[0] = findViewById(R.id.siteDistance0);
        siteDistances[1] = findViewById(R.id.siteDistance1);
        siteDistances[2] = findViewById(R.id.siteDistance2);
        siteDistances[3] = findViewById(R.id.siteDistance3);
        siteDistances[4] = findViewById(R.id.siteDistance4);
        nearestTags[0] = findViewById(R.id.nearestTag0);
        nearestTags[1] = findViewById(R.id.nearestTag1);
        nearestTags[2] = findViewById(R.id.nearestTag2);
        nearestTags[3] = findViewById(R.id.nearestTag3);
        nearestTags[4] = findViewById(R.id.nearestTag4);

        backButton.setOnClickListener(v -> finish());

        // Tapping any centre opens directions to that centre.
        // setTag stores the card's position, like Lab 5's puzzle buttons.
        for (int i = 0; i < 5; i++) {
            siteCards[i].setTag(i);
            siteCards[i].setOnClickListener(v -> openDirections((Integer) v.getTag()));
        }

        // Lab 6 Task 4 + Step 5: permission check, then TrackGPS
        findButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Ask for location permission if we have neither precise nor approximate
                if (ContextCompat.checkSelfPermission(RecyclingActivity.this,
                        Manifest.permission.ACCESS_FINE_LOCATION)
                        != PackageManager.PERMISSION_GRANTED
                        && ContextCompat.checkSelfPermission(RecyclingActivity.this,
                        Manifest.permission.ACCESS_COARSE_LOCATION)
                        != PackageManager.PERMISSION_GRANTED) {
                    ActivityCompat.requestPermissions(RecyclingActivity.this,
                            new String[]{
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                            }, 1);
                    return; // Lab 6: wait for permission, then the user taps again
                }

                if (gps != null) {
                    gps.stopGPS(); // stop the previous location listener
                }
                gps = new TrackGPS(RecyclingActivity.this);

                if (gps.canGetLocation()) {
                    if (gps.mylocation != null) {
                        double lat = gps.getLatitude();
                        double lng = gps.getLongitude();
                        locationTextView.setText("Lat " + fourDecimals.format(lat)
                                + " · Long " + fourDecimals.format(lng)
                                + "\nvia " + gps.source);
                        findNearest(lat, lng);
                    } else {
                        locationTextView.setText("Location not available yet");
                        Toast.makeText(RecyclingActivity.this,
                                "Finding your location... tap again in a few seconds",
                                Toast.LENGTH_SHORT).show();
                    }
                } else {
                    gps.showAlert(); // GPS is off: offer to open settings
                }
            }
        });
    }

    // Work out the distance to every centre, show it on each card,
    // and highlight the closest one (loop + if, like Lab 5)
    private void findNearest(double userLat, double userLng) {
        float[] result = new float[1];
        float shortestDistance = Float.MAX_VALUE;

        for (int i = 0; i < siteNames.length; i++) {
            // Android's built-in distance method (answer in metres)
            Location.distanceBetween(userLat, userLng, siteLatitudes[i], siteLongitudes[i], result);
            siteDistances[i].setText(oneDecimal.format(result[0] / 1000) + " km");

            if (result[0] < shortestDistance) {
                shortestDistance = result[0];
                nearestSite = i;
            }
        }

        // Reset every card, then highlight the nearest one
        for (int i = 0; i < siteNames.length; i++) {
            siteCards[i].setBackgroundResource(R.drawable.bg_outline_grey);
            nearestTags[i].setVisibility(View.GONE);
        }
        siteCards[nearestSite].setBackgroundResource(R.drawable.bg_option_selected);
        nearestTags[nearestSite].setVisibility(View.VISIBLE);

        Toast.makeText(this, "Nearest: " + siteNames[nearestSite], Toast.LENGTH_SHORT).show();
    }

    // Open Google Maps (app or browser) with directions to the chosen centre
    private void openDirections(int site) {
        Uri mapUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination="
                + siteLatitudes[site] + "," + siteLongitudes[site]);
        Intent intent = new Intent(Intent.ACTION_VIEW, mapUri);
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "No maps app or browser found", Toast.LENGTH_SHORT).show();
        }
    }

    // Lab 6: stop location updates when the screen closes
    @Override
    protected void onDestroy() {
        if (gps != null) {
            gps.stopGPS();
        }
        super.onDestroy();
    }
}
