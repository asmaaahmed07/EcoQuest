package com.example.myapplication;

import java.util.Arrays;

// Plain Java rules for the 4G/5G features (no Android code, so JUnit can test them).
// The int codes are the values Android uses in TelephonyManager and TelephonyDisplayInfo.
public class NetworkRules {

    // TelephonyManager.NETWORK_TYPE_... values
    public static final int TYPE_GPRS = 1, TYPE_EDGE = 2, TYPE_UMTS = 3, TYPE_HSDPA = 8,
            TYPE_HSUPA = 9, TYPE_HSPA = 10, TYPE_LTE = 13, TYPE_HSPAP = 15, TYPE_GSM = 16,
            TYPE_IWLAN = 18, TYPE_NR = 20;

    // TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_... values
    public static final int OVERRIDE_NONE = 0, OVERRIDE_LTE_CA = 1, OVERRIDE_LTE_ADVANCED_PRO = 2,
            OVERRIDE_NR_NSA = 3, OVERRIDE_NR_NSA_MMWAVE = 4, OVERRIDE_NR_ADVANCED = 5;

    // Which mobile generation is carrying our data?
    // NR as the data network type means 5G standalone (5G radio + 5G core).
    // 5G non-standalone reports LTE as the data type, so the display "override" is checked first.
    public static String generationName(int networkType, int overrideType) {
        if (overrideType == OVERRIDE_NR_NSA || overrideType == OVERRIDE_NR_NSA_MMWAVE
                || overrideType == OVERRIDE_NR_ADVANCED) {
            return "5G NSA";
        }
        switch (networkType) {
            case TYPE_NR:
                return "5G SA";
            case TYPE_LTE:
                if (overrideType == OVERRIDE_LTE_CA || overrideType == OVERRIDE_LTE_ADVANCED_PRO) {
                    return "4G+ (LTE-A)";
                }
                return "4G LTE";
            case TYPE_UMTS:
            case TYPE_HSDPA:
            case TYPE_HSUPA:
            case TYPE_HSPA:
            case TYPE_HSPAP:
                return "3G";
            case TYPE_GPRS:
            case TYPE_EDGE:
            case TYPE_GSM:
                return "2G";
            case TYPE_IWLAN:
                return "Wi-Fi calling (IWLAN)";
            default:
                return "Mobile data";
        }
    }

    // How often live air quality may be refreshed (minutes).
    // Unmetered (Wi-Fi) and 5G refresh often; slower or metered links refresh less,
    // so the app is kind to the user's data allowance. -1 means "do not fetch".
    public static int refreshMinutes(String connection, boolean metered) {
        if (connection.equals("Offline")) {
            return -1;
        }
        if (!metered || connection.startsWith("5G")) {
            return 15;
        }
        if (connection.startsWith("4G")) {
            return 30;
        }
        return 60; // 3G, 2G or unknown mobile data
    }

    // Is the cached reading too old to show without refreshing?
    public static boolean isStale(long savedAtMillis, long nowMillis, int maxMinutes) {
        if (savedAtMillis <= 0) {
            return true; // nothing saved yet
        }
        return nowMillis - savedAtMillis >= maxMinutes * 60_000L;
    }

    // European Air Quality Index bands (European Environment Agency, used by Open-Meteo)
    public static String aqiBand(int aqi) {
        if (aqi < 0) {
            return "Unknown";
        } else if (aqi <= 20) {
            return "Good";
        } else if (aqi <= 40) {
            return "Fair";
        } else if (aqi <= 60) {
            return "Moderate";
        } else if (aqi <= 80) {
            return "Poor";
        } else if (aqi <= 100) {
            return "Very poor";
        } else {
            return "Extremely poor";
        }
    }

    // Common rule-of-thumb bands for LTE RSRP / 5G SS-RSRP (dBm)
    public static String signalQuality(int rsrpDbm) {
        if (rsrpDbm == Integer.MAX_VALUE || rsrpDbm > -40 || rsrpDbm < -140) {
            return "Unknown"; // Android uses Integer.MAX_VALUE for "not available"
        } else if (rsrpDbm >= -80) {
            return "Excellent";
        } else if (rsrpDbm >= -90) {
            return "Good";
        } else if (rsrpDbm >= -100) {
            return "Fair";
        } else {
            return "Poor";
        }
    }

    // Median of the latency test results (middle value once sorted)
    public static long median(long[] values) {
        long[] sorted = Arrays.copyOf(values, values.length);
        Arrays.sort(sorted);
        int middle = sorted.length / 2;
        if (sorted.length % 2 == 1) {
            return sorted[middle];
        }
        return (sorted[middle - 1] + sorted[middle]) / 2;
    }
}
