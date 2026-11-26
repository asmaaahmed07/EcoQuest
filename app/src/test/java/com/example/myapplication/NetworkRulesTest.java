package com.example.myapplication;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

// Local unit tests for the 4G/5G rules used by the Live air & network screen.
public class NetworkRulesTest {

    // 1. Radio technology codes map to the right generation
    @Test
    public void networkTypeToGeneration() {
        int none = NetworkRules.OVERRIDE_NONE;
        assertEquals("4G LTE", NetworkRules.generationName(NetworkRules.TYPE_LTE, none));
        assertEquals("5G SA", NetworkRules.generationName(NetworkRules.TYPE_NR, none));
        assertEquals("3G", NetworkRules.generationName(NetworkRules.TYPE_HSPAP, none));
        assertEquals("2G", NetworkRules.generationName(NetworkRules.TYPE_EDGE, none));
    }

    @Test
    public void lteAnchorWithNrOverrideIs5gNsa() {
        assertEquals("5G NSA", NetworkRules.generationName(NetworkRules.TYPE_LTE,
                NetworkRules.OVERRIDE_NR_NSA));
        assertEquals("5G NSA", NetworkRules.generationName(NetworkRules.TYPE_LTE,
                NetworkRules.OVERRIDE_NR_ADVANCED));
        assertEquals("4G+ (LTE-A)", NetworkRules.generationName(NetworkRules.TYPE_LTE,
                NetworkRules.OVERRIDE_LTE_CA));
    }

    @Test
    public void refreshAdaptsToNetwork() {
        assertEquals(15, NetworkRules.refreshMinutes("Wi-Fi", false));
        assertEquals(15, NetworkRules.refreshMinutes("5G SA", true));
        assertEquals(15, NetworkRules.refreshMinutes("5G NSA", true));
        assertEquals(30, NetworkRules.refreshMinutes("4G LTE", true));
        assertEquals(60, NetworkRules.refreshMinutes("3G", true));
        assertEquals(-1, NetworkRules.refreshMinutes("Offline", true));
    }

    // 4. Cache: nothing saved, fresh, and exactly at the limit
    @Test
    public void cacheStaleness() {
        long now = 10_000_000L;
        assertTrue(NetworkRules.isStale(0, now, 30));
        assertFalse(NetworkRules.isStale(now - 29 * 60_000L, now, 30));
        assertTrue(NetworkRules.isStale(now - 30 * 60_000L, now, 30));
    }

    // 5. European AQI band edges
    @Test
    public void aqiBands() {
        assertEquals("Good", NetworkRules.aqiBand(0));
        assertEquals("Good", NetworkRules.aqiBand(20));
        assertEquals("Fair", NetworkRules.aqiBand(21));
        assertEquals("Moderate", NetworkRules.aqiBand(60));
        assertEquals("Poor", NetworkRules.aqiBand(61));
        assertEquals("Very poor", NetworkRules.aqiBand(100));
        assertEquals("Extremely poor", NetworkRules.aqiBand(101));
        assertEquals("Unknown", NetworkRules.aqiBand(-1));
    }

    // 6. Signal quality from RSRP, including Android's "unavailable" value
    @Test
    public void signalQualityFromRsrp() {
        assertEquals("Excellent", NetworkRules.signalQuality(-75));
        assertEquals("Good", NetworkRules.signalQuality(-90));
        assertEquals("Fair", NetworkRules.signalQuality(-100));
        assertEquals("Poor", NetworkRules.signalQuality(-115));
        assertEquals("Unknown", NetworkRules.signalQuality(Integer.MAX_VALUE));
    }

    // 7. Median latency, odd and even counts, unsorted input left unchanged
    @Test
    public void medianLatency() {
        long[] four = {120, 95, 300, 101};
        assertEquals(110, NetworkRules.median(four));
        assertEquals(120, four[0]); // the original array is not sorted in place
        assertEquals(101, NetworkRules.median(new long[]{101, 95, 300}));
    }
}
