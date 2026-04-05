package fr.example.map.ui;

import java.io.BufferedReader;
import java.io.FileReader;
import java.util.HashMap;
import java.util.Map;

public class CantonCsvLoader {

    private static final String PATH = "resources_ldn/map/cantons/cantons.csv";

    public static Map<Integer, Integer> load() throws Exception {

        Map<Integer, Integer> map = new HashMap<>();

        try (BufferedReader br = new BufferedReader(new FileReader(PATH))) {
            br.readLine(); // header

            String line;
            while ((line = br.readLine()) != null) {
                String[] p = line.split(";");

                int cantonId = Integer.parseInt(p[0]);
                int r = Integer.parseInt(p[1]);
                int g = Integer.parseInt(p[2]);
                int b = Integer.parseInt(p[3]);

                int rgb = (r << 16) | (g << 8) | b;
                map.put(rgb, cantonId);
            }
        }

        return map;
    }
}
