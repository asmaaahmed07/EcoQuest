package com.example.myapplication;

import android.Manifest;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Build;
import android.os.Bundle;
import android.telephony.TelephonyCallback;
import android.telephony.TelephonyDisplayInfo;
import android.telephony.TelephonyManager;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// "Live air & network": FR10. Shows which mobile network the phone is on (Wi-Fi / 4G / 5G),
// downloads live air quality over that network, and measures the network's latency.
public class NetworkActivity extends AppCompatActivity {

    // Used when location permission has not been given: UWS Paisley campus
    private static final double DEFAULT_LAT = 55.8434;
    private static final double DEFAULT_LNG = -4.4302;
    private static final int LATENCY_REQUESTS = 5;
    private static final int PHONE_STATE_REQUEST = 2;

    private TextView connectionTextView, connectionDetailTextView;
    private TextView aqiTextView, aqiBandTextView, pollutantTextView, airInfoTextView;
    private TextView latencyTextView, refreshRuleTextView;
    private Button refreshButton, latencyButton;

    private ConnectivityManager connectivityManager;
    private ConnectivityManager.NetworkCallback networkCallback;
    private Object displayCallback;          // TelephonyCallback on Android 12+
    private int overrideType = NetworkRules.OVERRIDE_NONE;
    private String lastConnection = "";
    private NetworkStatus status;

    // Network requests must not run on the main thread, so they go to this background thread
    private final ExecutorService background = Executors.newSingleThreadExecutor();
    private boolean busy = false;

    private final DecimalFormat oneDecimal = new DecimalFormat("0.0");
    private final SimpleDateFormat clock = new SimpleDateFormat("HH:mm", Locale.UK);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_network);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets safeArea = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(safeArea.left, safeArea.top, safeArea.right, safeArea.bottom);
            return insets;
        });

        ImageButton backButton = findViewById(R.id.backButton);
        connectionTextView = findViewById(R.id.connectionTextView);
        connectionDetailTextView = findViewById(R.id.connectionDetailTextView);
        aqiTextView = findViewById(R.id.aqiTextView);
        aqiBandTextView = findViewById(R.id.aqiBandTextView);
        pollutantTextView = findViewById(R.id.pollutantTextView);
        airInfoTextView = findViewById(R.id.airInfoTextView);
        latencyTextView = findViewById(R.id.latencyTextView);
        refreshRuleTextView = findViewById(R.id.refreshRuleTextView);
        refreshButton = findViewById(R.id.refreshButton);
        latencyButton = findViewById(R.id.latencyButton);

        backButton.setOnClickListener(v -> finish());
        refreshButton.setOnClickListener(v -> fetchAirQuality(true));
        latencyButton.setOnClickListener(v -> runLatencyTest());

        connectivityManager = ContextCompat.getSystemService(this, ConnectivityManager.class);

        // Knowing 4G from 5G needs READ_PHONE_STATE (Lab 6 pattern: ask, never crash if denied)
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_STATE)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.READ_PHONE_STATE}, PHONE_STATE_REQUEST);
        }

        showCachedAirQuality();
    }

    @Override
    protected void onStart() {
        super.onStart();
        showConnection();
        listenForNetworkChanges();
        listenForDisplayInfo();
        fetchAirQuality(false); // only downloads if the saved reading is too old
    }

    @Override
    protected void onStop() {
        // Stop listening when the screen is hidden, to save battery
        if (connectivityManager != null && networkCallback != null) {
            connectivityManager.unregisterNetworkCallback(networkCallback);
            networkCallback = null;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && displayCallback != null) {
            TelephonyManager tm = ContextCompat.getSystemService(this, TelephonyManager.class);
            if (tm != null) {
                tm.unregisterTelephonyCallback((TelephonyCallback) displayCallback);
            }
            displayCallback = null;
        }
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        background.shutdownNow();
        super.onDestroy();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PHONE_STATE_REQUEST) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                listenForDisplayInfo();
            } else {
                Toast.makeText(this, "Without phone-state access EcoQuest cannot tell 4G from 5G",
                        Toast.LENGTH_LONG).show();
            }
            showConnection();
        }
    }

    // ---------- 1. Which network are we on? ----------

    private void showConnection() {
        status = NetworkStatus.read(this, overrideType);
        connectionTextView.setText(status.connection);

        String details;
        if (status.connection.equals("Offline")) {
            details = "No connection. EcoQuest still works offline; live data will refresh"
                    + " when you reconnect.";
        } else {
            details = (status.metered ? "Metered data" : "Unmetered data")
                    + (status.internetWorks ? " · internet verified" : " · checking internet…")
                    + "\nAndroid's link estimate: "
                    + oneDecimal.format(status.downKbps / 1000.0) + " Mbps down, "
                    + oneDecimal.format(status.upKbps / 1000.0) + " Mbps up";
            if (status.cellular) {
                if (status.rsrpDbm != Integer.MAX_VALUE) {
                    details = details + "\nSignal: " + status.rsrpDbm + " dBm ("
                            + NetworkRules.signalQuality(status.rsrpDbm) + ")";
                }
                if (status.bars >= 0) {
                    details = details + " · " + status.bars + " of 4 bars";
                }
                if (status.generationHidden) {
                    details = details + "\nAllow phone-state access to see 4G or 5G";
                }
            }
        }
        connectionDetailTextView.setText(details);

        int minutes = NetworkRules.refreshMinutes(status.connection, status.metered);
        if (minutes < 0) {
            refreshRuleTextView.setText("Auto-refresh paused while offline");
        } else {
            refreshRuleTextView.setText("Auto-refresh at most every " + minutes + " min on "
                    + status.connection + (status.metered ? " (metered)" : ""));
        }

        // Tell the user when the phone moves between networks, e.g. Wi-Fi to 4G
        if (!lastConnection.isEmpty() && !lastConnection.equals(status.connection)) {
            Toast.makeText(this, "Now on " + status.connection, Toast.LENGTH_SHORT).show();
        }
        lastConnection = status.connection;
    }

    // Android calls this when the phone connects, disconnects or changes network
    private void listenForNetworkChanges() {
        if (connectivityManager == null || networkCallback != null) {
            return;
        }
        networkCallback = new ConnectivityManager.NetworkCallback() {
            @Override
            public void onAvailable(@NonNull Network network) {
                runOnUiThread(() -> {
                    showConnection();
                    fetchAirQuality(false); // back online: refresh if the reading is old
                });
            }

            @Override
            public void onLost(@NonNull Network network) {
                runOnUiThread(() -> showConnection());
            }

            @Override
            public void onCapabilitiesChanged(@NonNull Network network,
                                              @NonNull NetworkCapabilities caps) {
                runOnUiThread(() -> showConnection());
            }
        };
        connectivityManager.registerDefaultNetworkCallback(networkCallback);
    }

    // Android 12+: the "display info" says when a 4G anchor cell is using 5G NR (5G NSA)
    private void listenForDisplayInfo() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || displayCallback != null) {
            return;
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_STATE)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        TelephonyManager tm = ContextCompat.getSystemService(this, TelephonyManager.class);
        if (tm == null) {
            return;
        }
        try {
            DisplayListener listener = new DisplayListener();
            tm.registerTelephonyCallback(getMainExecutor(), listener);
            displayCallback = listener;
        } catch (SecurityException e) {
            displayCallback = null;
        }
    }

    @RequiresApi(api = Build.VERSION_CODES.S)
    private class DisplayListener extends TelephonyCallback
            implements TelephonyCallback.DisplayInfoListener {
        @Override
        public void onDisplayInfoChanged(@NonNull TelephonyDisplayInfo info) {
            overrideType = info.getOverrideNetworkType();
            showConnection();
        }
    }

    // ---------- 2. Live air quality over the network (FR10) ----------

    private void fetchAirQuality(boolean userAsked) {
        if (busy) {
            return;
        }
        SharedPreferences prefs = getSharedPreferences("EcoQuestPrefs", MODE_PRIVATE);
        int minutes = NetworkRules.refreshMinutes(status.connection, status.metered);

        if (minutes < 0) {
            if (userAsked) {
                Toast.makeText(this, "You are offline. Showing the last saved reading.",
                        Toast.LENGTH_SHORT).show();
            }
            return;
        }
        // Automatic refresh only when the saved reading is older than this network allows
        if (!userAsked && !NetworkRules.isStale(prefs.getLong("aq_savedAt", 0),
                System.currentTimeMillis(), minutes)) {
            return;
        }

        final double[] place = getPlace();
        final String via = status.connection;
        setBusy(true, "Downloading over " + via + "…");

        background.execute(() -> {
            AirQualityClient.Result result = AirQualityClient.fetch(place[0], place[1]);
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setBusy(false, null);
                if (result.ok) {
                    prefs.edit()
                            .putInt("aq_aqi", result.aqi)
                            .putFloat("aq_pm25", (float) result.pm25)
                            .putFloat("aq_no2", (float) result.no2)
                            .putLong("aq_savedAt", System.currentTimeMillis())
                            .putString("aq_via", via)
                            .putLong("aq_ms", result.elapsedMs)
                            .putInt("aq_bytes", result.bytes)
                            .putString("aq_place", place[2] == 1 ? "near you" : "Paisley (default)")
                            .apply();
                    showCachedAirQuality();
                } else {
                    Toast.makeText(this, result.error, Toast.LENGTH_SHORT).show();
                    showCachedAirQuality();
                }
            });
        });
    }

    // Last known position (cell towers / Wi-Fi first, then GPS); index 2 = 1 if it is real
    private double[] getPlace() {
        boolean allowed = ContextCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        if (allowed) {
            LocationManager lm = ContextCompat.getSystemService(this, LocationManager.class);
            if (lm != null) {
                try {
                    Location location = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
                    if (location == null) {
                        location = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER);
                    }
                    if (location != null) {
                        return new double[]{location.getLatitude(), location.getLongitude(), 1};
                    }
                } catch (SecurityException e) {
                    // fall through to the default place
                }
            }
        }
        return new double[]{DEFAULT_LAT, DEFAULT_LNG, 0};
    }

    private void showCachedAirQuality() {
        SharedPreferences prefs = getSharedPreferences("EcoQuestPrefs", MODE_PRIVATE);
        long savedAt = prefs.getLong("aq_savedAt", 0);
        if (savedAt == 0) {
            aqiTextView.setText("–");
            aqiBandTextView.setText("No reading yet");
            pollutantTextView.setText("");
            airInfoTextView.setText("Connect to Wi-Fi, 4G or 5G and tap Refresh.");
            return;
        }
        int aqi = prefs.getInt("aq_aqi", -1);
        aqiTextView.setText(String.valueOf(aqi));
        aqiBandTextView.setText(NetworkRules.aqiBand(aqi) + " · European AQI, "
                + prefs.getString("aq_place", ""));
        pollutantTextView.setText("PM2.5 " + oneDecimal.format(prefs.getFloat("aq_pm25", 0))
                + " µg/m³ · NO₂ " + oneDecimal.format(prefs.getFloat("aq_no2", 0)) + " µg/m³");
        airInfoTextView.setText("Updated " + clock.format(new Date(savedAt)) + " over "
                + prefs.getString("aq_via", "?") + " · " + prefs.getLong("aq_ms", 0) + " ms · "
                + oneDecimal.format(prefs.getInt("aq_bytes", 0) / 1024.0) + " kB"
                + "\nData: Open-Meteo, CAMS European air-quality forecast");
    }

    // ---------- 3. Latency test: 5 requests in a row ----------

    private void runLatencyTest() {
        if (busy) {
            return;
        }
        if (status.connection.equals("Offline")) {
            Toast.makeText(this, "Connect to a network first", Toast.LENGTH_SHORT).show();
            return;
        }
        final String via = status.connection;
        final double[] place = getPlace();
        setBusy(true, "Testing " + via + "…");

        background.execute(() -> {
            long[] times = new long[LATENCY_REQUESTS];
            int failed = 0;
            for (int i = 0; i < LATENCY_REQUESTS; i++) {
                AirQualityClient.Result r = AirQualityClient.fetch(place[0], place[1]);
                times[i] = r.elapsedMs;
                if (!r.ok) {
                    failed++;
                }
            }
            final int failures = failed;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                setBusy(false, null);
                if (failures == LATENCY_REQUESTS) {
                    latencyTextView.setText("All " + LATENCY_REQUESTS + " requests failed on " + via);
                    return;
                }
                long[] later = new long[LATENCY_REQUESTS - 1]; // requests 2 to 5
                System.arraycopy(times, 1, later, 0, later.length);
                long min = later[0], max = later[0];
                for (long t : later) {
                    min = Math.min(min, t);
                    max = Math.max(max, t);
                }
                latencyTextView.setText(LATENCY_REQUESTS + " requests over " + via
                        + "\nFirst: " + times[0] + " ms (includes radio wake-up, DNS and TLS)"
                        + "\nNext " + later.length + ": median " + NetworkRules.median(later)
                        + " ms, range " + min + "–" + max + " ms"
                        + (failures > 0 ? "\n" + failures + " failed" : ""));
            });
        });
    }

    private void setBusy(boolean isBusy, String message) {
        busy = isBusy;
        refreshButton.setEnabled(!isBusy);
        latencyButton.setEnabled(!isBusy);
        if (isBusy) {
            airInfoTextView.setText(message);
        } else {
            showCachedAirQuality(); // put the normal "Updated ..." line back
        }
    }
}
