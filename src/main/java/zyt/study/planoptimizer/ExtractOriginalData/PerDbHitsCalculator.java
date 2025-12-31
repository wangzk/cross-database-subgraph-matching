package zyt.study.planoptimizer.ExtractOriginalData;

import java.io.*;
import java.util.HashMap;
import java.util.Map;

public class PerDbHitsCalculator {
    public static void main(String[] args) {
        String dbhitsFilePath = "src/main/resources/csv/dbhits_sf10.csv";
        String sf1Level1FilePath = "src/main/resources/csv/sf10_level1.csv";

        Map<String, Double> sf1Level1Map = new HashMap<>();
        try (BufferedReader br = new BufferedReader(new FileReader(sf1Level1FilePath))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] values = line.split(",");
                String label = values[0];
                Double value = Double.parseDouble(values[1]);
                sf1Level1Map.put(label, value);
            }
        } catch (IOException | NumberFormatException e) {
            e.printStackTrace();
        }

        try (BufferedReader br = new BufferedReader(new FileReader(dbhitsFilePath));
             BufferedWriter bw = new BufferedWriter(new FileWriter("src/main/resources/csv/Per_dbhits_sf10.csv"))) {
            String header = br.readLine();
            if (header != null) {
                bw.write(header + ",perDbHits\n");
            }

            String line;
            while ((line = br.readLine()) != null) {
                String[] values = line.split(",");
                String label1 = values[0];
                double dbHits = Double.parseDouble(values[2]);

                if (sf1Level1Map.containsKey(label1)) {
                    double level1Value = sf1Level1Map.get(label1);
                    double perDbHits = dbHits / level1Value;
                    bw.write(line + "," + perDbHits + "\n");
                } else {
                    bw.write(line + ",N/A\n"); // No match found, set as N/A
                }
            }
        } catch (IOException | NumberFormatException e) {
            e.printStackTrace();
        }
    }
}