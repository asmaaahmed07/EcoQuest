package com.example.myapplication;

import android.Manifest;
import android.app.Service;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.IBinder;
import android.provider.Settings;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

// TrackGPS class from Lab 6, extended: if there is no satellite (GPS) fix, it falls back to
// Android's network location, which works out the position from nearby mobile cells and Wi-Fi.
public class TrackGPS extends Service implements LocationListener {

    private final Context ctxt;                        // Assigned in the constructor
    boolean checkGPS = false;                          // Stores GPS status
    boolean checkNetwork = false;                      // Stores network-location status
    String source = "";                                // "GPS" or "mobile network / Wi-Fi"
    Location mylocation;                               // Location received from Android
    protected LocationManager locationManager;         // Access to location services
    double latitude;                                   // North/south coordinate
    double longitude;                                  // East/west coordinate
    private static final long MINDELAY = 1000 * 60;    // Update interval: 1 minute
    private static final long MINDISTANCE = 10;        // Minimum movement: 10 metres

    public TrackGPS(Context ctxt) {
        this.ctxt = ctxt;
        getLocation();
    }

    private Location getLocation() {
        // Get Android's location service
        locationManager = (LocationManager) ctxt.getSystemService(Context.LOCATION_SERVICE);
        if (locationManager == null) {
            Toast.makeText(ctxt, "Location service unavailable", Toast.LENGTH_SHORT).show();
            return null;
        }

        // Check which location providers are switched on
        checkGPS = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER);
        checkNetwork = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER);
        if (!checkGPS && !checkNetwork) {
            return null; // the Activity will show the "GPS is not enabled" dialog
        }

        // Precise location allows GPS; approximate location still allows network location
        boolean fine = ContextCompat.checkSelfPermission(ctxt, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        boolean coarse = ContextCompat.checkSelfPermission(ctxt, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        if (!fine && !coarse) {
            Toast.makeText(ctxt, "Location permission is required", Toast.LENGTH_SHORT).show();
            return null;
        }

        try {
            // 1. Satellites: most accurate, but can be slow or fail indoors
            if (checkGPS && fine) {
                locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER,
                        MINDELAY, MINDISTANCE, this);
                mylocation = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
                if (mylocation != null) {
                    source = "GPS";
                }
            }
            // 2. No GPS fix yet: use the position from mobile cells and Wi-Fi
            if (mylocation == null && checkNetwork) {
                locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER,
                        MINDELAY, MINDISTANCE, this);
                mylocation = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
                if (mylocation != null) {
                    source = "mobile network / Wi-Fi";
                }
            }
            if (mylocation != null) {
                latitude = mylocation.getLatitude();
                longitude = mylocation.getLongitude();
            }
        } catch (SecurityException e) {
            Toast.makeText(ctxt, "Location permission is unavailable", Toast.LENGTH_SHORT).show();
            return null;
        }
        return mylocation;
    }

    public double getLatitude() {
        if (mylocation != null) {
            return mylocation.getLatitude();
        }
        return latitude;
    }

    public double getLongitude() {
        if (mylocation != null) {
            return mylocation.getLongitude();
        }
        return longitude;
    }

    public boolean canGetLocation() {
        return checkGPS || checkNetwork;
    }
    public void showAlert() {
        AlertDialog.Builder dialog = new AlertDialog.Builder(ctxt);
        dialog.setTitle("GPS is not enabled");
        dialog.setMessage("EcoQuest needs your location to find the nearest recycling point. Do you want to turn on GPS?");

        dialog.setPositiveButton("Open settings", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                Intent intent = new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS);
                ctxt.startActivity(intent);
            }
        });

        dialog.setNegativeButton("Not now", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                dialog.cancel();
            }
        });

        dialog.show();
    }

    // Stop receiving location updates (does not switch off the phone's GPS)
    public void stopGPS() {
        if (locationManager != null) {
            try {
                locationManager.removeUpdates(TrackGPS.this);
            } catch (SecurityException e) {
                Toast.makeText(ctxt, "No permission to access GPS", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onLocationChanged(Location location) {
        mylocation = location;
        source = LocationManager.GPS_PROVIDER.equals(location.getProvider())
                ? "GPS" : "mobile network / Wi-Fi";
        latitude = location.getLatitude();
        longitude = location.getLongitude();
    }
}
