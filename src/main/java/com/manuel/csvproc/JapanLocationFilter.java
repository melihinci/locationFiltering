package com.manuel.csvproc;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.opencsv.CSVReader;
import com.opencsv.CSVWriter;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

import java.io.*;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class JapanLocationFilter {

    private static final String API_KEY = "AIzaSyDvYveUMfGVs4M7HG-xmKHgSGKyghwLGf8";
    private static final double LAT_MIN = 24.0, LAT_MAX = 46.0;
    private static final double LON_MIN = 122.0, LON_MAX = 146.0;

    private static final OkHttpClient client = new OkHttpClient();
    private static final ObjectMapper mapper = new ObjectMapper();

    public static void main(String[] args) throws Exception {
        String inputPath = "Gitmek_istedigim_yerler.csv";
        String outputPath = "JAPONYA_KONUM_FILTERELENMIS.csv";

        try (
                CSVReader reader = new CSVReader(new InputStreamReader(new FileInputStream(inputPath), StandardCharsets.UTF_8));
                CSVWriter writer = new CSVWriter(new OutputStreamWriter(new FileOutputStream(outputPath), StandardCharsets.UTF_8))
        ) {
            List<String[]> allRows = reader.readAll();
            writer.writeNext(allRows.get(0)); // header

            for (int i = 1; i < allRows.size(); i++) {
                String[] row = allRows.get(i);
                String url = row[2];
                String place = extractPlaceName(url);

                if (place != null) {
                    double[] coords = getCoordinates(place);
                    if (coords != null && isInJapan(coords[0], coords[1])) {
                        writer.writeNext(row);
                    }
                    Thread.sleep(200); // API rate limit
                }
            }

            System.out.println("Tamamlandı. Filtrelenmiş dosya: " + outputPath);
        }
    }

    private static String extractPlaceName(String url) {
        try {
            if (url == null) return null;
            url = URLDecoder.decode(url, "UTF-8");
            String[] parts = url.split("/place/|/search/");
            if (parts.length > 1) {
                return parts[1].split("/")[0].replace("+", " ");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    private static double[] getCoordinates(String place) {
        try {
            String query = "https://maps.googleapis.com/maps/api/geocode/json?address=" +
                    java.net.URLEncoder.encode(place, "UTF-8") +
                    "&key=" + API_KEY;

            Request request = new Request.Builder().url(query).build();
            try (Response response = client.newCall(request).execute()) {
                if (response.body() == null) return null;
                String body = response.body().string();
                JsonNode root = mapper.readTree(body);
                if ("OK".equals(root.path("status").asText())) {
                    JsonNode location = root.path("results").get(0).path("geometry").path("location");
                    double lat = location.path("lat").asDouble();
                    double lng = location.path("lng").asDouble();
                    return new double[]{lat, lng};
                }
            }
        } catch (Exception e) {
            System.err.println("Hata (place: " + place + "): " + e.getMessage());
        }
        return null;
    }

    private static boolean isInJapan(double lat, double lon) {
        return lat >= LAT_MIN && lat <= LAT_MAX && lon >= LON_MIN && lon <= LON_MAX;
    }
}