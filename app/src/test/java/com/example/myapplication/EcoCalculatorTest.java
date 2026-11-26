package com.example.myapplication;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class EcoCalculatorTest {

    private static final double DELTA = 0.0001;

    @Test
    public void factorsMatchDesnz2025() {
        assertEquals(0.16, EcoCalculator.getFactor("Car"), DELTA);
        assertEquals(0.12525, EcoCalculator.getFactor("Bus"), DELTA);
        assertEquals(0.03546, EcoCalculator.getFactor("Train"), DELTA);
        assertEquals(0.0, EcoCalculator.getFactor("Bike/Walk"), DELTA);
    }

    @Test
    public void busTripOf12Km() {
        assertEquals(1.503, EcoCalculator.tripCO2(12, "Bus"), DELTA);
        assertEquals(0.417, EcoCalculator.co2Saved(12, "Bus"), DELTA);
    }

    @Test
    public void carTripOf12KmSavesNothing() {
        assertEquals(1.92, EcoCalculator.tripCO2(12, "Car"), DELTA);
        assertEquals(0.0, EcoCalculator.co2Saved(12, "Car"), DELTA);
    }

    @Test
    public void bikeTripOf12KmSavesTheWholeCarTrip() {
        assertEquals(0.0, EcoCalculator.tripCO2(12, "Bike/Walk"), DELTA);
        assertEquals(1.92, EcoCalculator.co2Saved(12, "Bike/Walk"), DELTA);
    }

    @Test
    public void pointsPerMode() {
        assertEquals(0, EcoCalculator.getPoints("Car"));
        assertEquals(15, EcoCalculator.getPoints("Bus"));
        assertEquals(15, EcoCalculator.getPoints("Train"));
        assertEquals(20, EcoCalculator.getPoints("Bike/Walk"));
    }

    // 6-9. Input validation (equivalence partitions and boundary values)
    @Test
    public void emptyInputIsRejected() {
        assertNotNull(EcoCalculator.checkDistance(""));
        assertNotNull(EcoCalculator.checkDistance("   "));
    }

    @Test
    public void textInputIsRejected() {
        assertEquals("Numbers only, e.g. 12", EcoCalculator.checkDistance("twelve"));
    }

    @Test
    public void zeroAndNegativeAreRejected() {
        assertNotNull(EcoCalculator.checkDistance("0"));
        assertNotNull(EcoCalculator.checkDistance("-5"));
    }

    @Test
    public void boundaryValues() {
        assertNull(EcoCalculator.checkDistance("0.1"));
        assertNull(EcoCalculator.checkDistance("1000"));
        assertNotNull(EcoCalculator.checkDistance("1000.1"));
    }

    // 10-12. Weekly goal reset (ISO weeks start on Monday)
    @Test
    public void mondayToSundayIsOneWeek() {
        int monday = EcoCalculator.weekKey(2026, 11, 23);
        assertEquals(202648, monday);
        assertEquals(monday, EcoCalculator.weekKey(2026, 11, 29)); // Sunday
    }

    @Test
    public void nextMondayStartsANewWeek() {
        assertNotEquals(EcoCalculator.weekKey(2026, 11, 29), EcoCalculator.weekKey(2026, 11, 30));
        assertEquals(202649, EcoCalculator.weekKey(2026, 11, 30));
    }

    @Test
    public void weekAcrossNewYearIsNotSplit() {
        // 29 Dec 2025 (Mon) to 4 Jan 2026 (Sun) is ISO week 1 of 2026
        assertEquals(EcoCalculator.weekKey(2025, 12, 31), EcoCalculator.weekKey(2026, 1, 2));
        assertEquals(202601, EcoCalculator.weekKey(2025, 12, 29));
    }
}
