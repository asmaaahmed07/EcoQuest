package com.example.myapplication;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Build;
import android.telephony.CellSignalStrength;
import android.telephony.CellSignalStrengthLte;
import android.telephony.CellSignalStrengthNr;
import android.telephony.SignalStrength;
import android.telephony.TelephonyManager;

import androidx.core.content.ContextCompat;

import java.util.List;

// Reads the phone's current connection: Wi-Fi or mobile, which generation (4G / 5G),
// signal strength, whether data is metered, and Android's bandwidth estimate.
public class NetworkStatus {

    public String connection = "Offline"; // "Wi-Fi", "4G LTE", "5G NSA", "5G SA", "Offline"...
    public boolean cellular = false;
    public boolean metered = true;
    public boolean internetWorks = false;  // Android has checked the internet is reachable
    public int downKbps = 0;               // Android's estimate of link speed
    public int upKbps = 0;
    public int rsrpDbm = Integer.MAX_VALUE; // received signal power (LTE RSRP or 5G SS-RSRP)
    public int bars = -1;                   // 0 to 4, like the status bar
    public boolean generationHidden = false; // READ_PHONE_STATE was not granted

    // overrideType comes from TelephonyDisplayInfo (Android 11+); it tells 5G NSA apart from 4G
    public static NetworkStatus read(Context context, int overrideType) {
        NetworkStatus status = new NetworkStatus();
        ConnectivityManager cm =
                (ContextCompat.getSystemService(context, ConnectivityManager.class));
        if (cm == null) {
            return status;
        }
        Network network = cm.getActiveNetwork();
        NetworkCapabilities caps = (network == null) ? null : cm.getNetworkCapabilities(network);
        if (caps == null) {
            return status; // no connection at all
        }

        status.metered = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED);
        status.internetWorks = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
        status.downKbps = caps.getLinkDownstreamBandwidthKbps();
        status.upKbps = caps.getLinkUpstreamBandwidthKbps();

        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
            status.connection = "Wi-Fi";
        } else if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
            status.cellular = true;
            readCellular(context, status, overrideType);
        } else {
            status.connection = "Other network";
        }
        return status;
    }

    private static void readCellular(Context context, NetworkStatus status, int overrideType) {
        TelephonyManager tm = ContextCompat.getSystemService(context, TelephonyManager.class);
        if (tm == null) {
            status.connection = "Mobile data";
            return;
        }

        // Which radio technology carries our data? Needs READ_PHONE_STATE.
        int networkType = 0;
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE)
                == PackageManager.PERMISSION_GRANTED) {
            try {
                networkType = tm.getDataNetworkType();
            } catch (SecurityException e) {
                status.generationHidden = true;
            }
        } else {
            status.generationHidden = true;
        }
        status.connection = NetworkRules.generationName(networkType, overrideType);

        // Signal strength: no permission needed (Android 10+ gives RSRP per radio)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            SignalStrength signal = tm.getSignalStrength();
            if (signal != null) {
                status.bars = signal.getLevel();
                List<CellSignalStrength> cells = signal.getCellSignalStrengths();
                for (CellSignalStrength cell : cells) {
                    if (cell instanceof CellSignalStrengthNr) {
                        status.rsrpDbm = ((CellSignalStrengthNr) cell).getSsRsrp();
                    } else if (cell instanceof CellSignalStrengthLte
                            && status.rsrpDbm == Integer.MAX_VALUE) {
                        status.rsrpDbm = ((CellSignalStrengthLte) cell).getRsrp();
                    }
                }
            }
        }
    }
}
