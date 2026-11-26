package com.example.myapplication;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;

// Downloads live air quality over HTTPS (Wi-Fi, 4G or 5G) from the free Open-Meteo API.
// Data: Copernicus Atmosphere Monitoring Service (CAMS) European air-quality forecast.
// IMPORTANT: call fetch() on a background thread, never on the main (UI) thread.
public class AirQualityClient {

    private static final int TIMEOUT_MS = 8000; // give up after 8 s on a weak signal

    // One reading plus how the network performed while fetching it
    public static class Result {
        public boolean ok = false;
        public String error = "";
        public int aqi = -1;         // European AQI
        public double pm25 = -1;     // µg/m³
        public double no2 = -1;      // µg/m³
        public String time = "";     // time of the model reading (UTC)
        public long elapsedMs = 0;   // request round trip, including DNS and TLS set-up
        public int bytes = 0;        // size of the reply
    }

    public static Result fetch(double latitude, double longitude) {
        Result result = new Result();
        // Privacy: the position is rounded to 2 decimal places (about 1 km) before it is sent;
        // the air-quality model grid is coarser than that, so no accuracy is lost.
        String address = String.format(Locale.UK,
                "https://air-quality-api.open-meteo.com/v1/air-quality"
                        + "?latitude=%.2f&longitude=%.2f"
                        + "&current=european_aqi,pm2_5,nitrogen_dioxide",
                latitude, longitude);

        HttpURLConnection connection = null;
        long start = System.currentTimeMillis();
        try {
            connection = (HttpURLConnection) new URL(address).openConnection();
            connection.setConnectTimeout(TIMEOUT_MS);
            connection.setReadTimeout(TIMEOUT_MS);

            int code = connection.getResponseCode();
            if (code != HttpURLConnection.HTTP_OK) {
                result.error = "Server replied " + code;
                return result;
            }

            // Read the whole JSON reply into one String
            StringBuilder body = new StringBuilder();
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(connection.getInputStream(), "UTF-8"));
            String line;
            while ((line = reader.readLine()) != null) {
                body.append(line);
            }
            reader.close();
            result.elapsedMs = System.currentTimeMillis() - start;
            result.bytes = body.toString().getBytes("UTF-8").length;

            // {"current":{"time":"2026-11-25T13:00","european_aqi":18,"pm2_5":4.1,...}}
            JSONObject current = new JSONObject(body.toString()).getJSONObject("current");
            result.aqi = (int) Math.round(current.optDouble("european_aqi", -1));
            result.pm25 = current.optDouble("pm2_5", -1);
            result.no2 = current.optDouble("nitrogen_dioxide", -1);
            result.time = current.optString("time", "");
            result.ok = true;
        } catch (IOException e) {
            result.error = "No connection or the request timed out";
        } catch (Exception e) {
            result.error = "Could not read the air-quality data";
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
        if (result.elapsedMs == 0) {
            result.elapsedMs = System.currentTimeMillis() - start;
        }
        return result;
    }
}
