package com.example.myapplication;

import java.util.Calendar;

public class EcoCalculator {

    // CO2 factors in kg CO2e per km (per passenger km for bus and rail).
    // Source: UK Government GHG conversion factors 2025 (DESNZ).
    public static final double CAR_FACTOR = 0.16;      // average petrol car (0.163, rounded)
    public static final double BUS_FACTOR = 0.12525;   // local bus, not London
    public static final double TRAIN_FACTOR = 0.03546; // national rail
    public static final double BIKE_FACTOR = 0.0;      // bike / walk: no direct emissions

    public static final double MAX_DISTANCE = 1000;    // longest believable single trip (km)

    // if-else per travel mode, like the °C / °F choice in Lab 8
    public static double getFactor(String mode) {
        if (mode.equals("Car")) {
            return CAR_FACTOR;
        } else if (mode.equals("Bus")) {
            return BUS_FACTOR;
        } else if (mode.equals("Train")) {
            return TRAIN_FACTOR;
        } else {
            return BIKE_FACTOR;
        }
    }

    public static double tripCO2(double distance, String mode) {
        return distance * getFactor(mode);
    }

    // CO2 saved compared with making the same trip by car (never negative)
    public static double co2Saved(double distance, String mode) {
        double saved = distance * CAR_FACTOR - tripCO2(distance, mode);
        if (saved < 0) {
            return 0;
        }
        return saved;
    }

    // Greener choices earn more points
    public static int getPoints(String mode) {
        if (mode.equals("Bike/Walk")) {
            return 20;
        } else if (mode.equals("Train") || mode.equals("Bus")) {
            return 15;
        } else {
            return 0; // car
        }
    }

    // Lab 8 validation. Returns an error message, or null if the text is a valid distance.
    public static String checkDistance(String text) {
        if (text == null || text.trim().isEmpty()) {
            return "Please enter a distance";
        }
        double distance;
        try {
            distance = Double.parseDouble(text.trim());
        } catch (NumberFormatException e) {
            return "Numbers only, e.g. 12";
        }
        if (distance <= 0) {
            return "Please enter a valid distance";
        }
        if (distance > MAX_DISTANCE) {
            return "That is very far for one trip. Please enter up to 1000 km";
        }
        return null;
    }

    // Week number used to restart the weekly goal, e.g. 202648 = week 48 of 2026.
    // ISO weeks: they start on Monday, and the week that spans New Year is not split.
    public static int weekKey(int year, int month, int day) {
        Calendar calendar = Calendar.getInstance();
        calendar.setFirstDayOfWeek(Calendar.MONDAY);
        calendar.setMinimalDaysInFirstWeek(4);
        calendar.clear();
        calendar.set(year, month - 1, day); // Calendar months start at 0
        return calendar.getWeekYear() * 100 + calendar.get(Calendar.WEEK_OF_YEAR);
    }

    public static int currentWeekKey() {
        Calendar now = Calendar.getInstance();
        return weekKey(now.get(Calendar.YEAR), now.get(Calendar.MONTH) + 1,
                now.get(Calendar.DAY_OF_MONTH));
    }
}
