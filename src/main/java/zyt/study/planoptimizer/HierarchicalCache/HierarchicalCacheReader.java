package zyt.study.planoptimizer.HierarchicalCache;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class HierarchicalCacheReader {

    public static Map<String, Double> readLevel1Map(String csvFile) throws IOException {
        Map<String, Double> level1DoubleMap = new HashMap<>();
        try (BufferedReader br = new BufferedReader(new FileReader(csvFile))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] values = line.split(",");
                level1DoubleMap.put(values[0], Double.parseDouble(values[1]));
            }
        }
        return level1DoubleMap;
    }

    public static Map<String, Double> readLevel2Map(String filePath) throws IOException {
        Map<String, Double> level2DoubleMap = new HashMap<>();
        try (BufferedReader br = new BufferedReader(new FileReader(filePath))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] values = line.split(",");
                level2DoubleMap.put(values[0], Double.parseDouble(values[1]));
            }
        }
        return level2DoubleMap;
    }

    public static Map<Level3, Double> readLevel3Map(String filePath) throws IOException {
        Map<Level3, Double> level3DoubleMap = new HashMap<>();
        try (BufferedReader br = new BufferedReader(new FileReader(filePath))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] values = line.split(",");
                Level3 level3 = new Level3();
                level3.setStartVertexLabel(values[0]);
                level3.setDirectionStartVertexLabel(values[1]);
                level3.setELabelStartAndMid(values[2]);
                level3.setMidVertexLabel(values[3]);
                level3.setDirectionEndVertexLabel(values[4]);
                level3.setELabelEndAndMid(values[5]);
                level3.setEndVertexLabel(values[6]);
                level3DoubleMap.put(level3, Double.parseDouble(values[7]));
            }
        }
        return level3DoubleMap;
    }

    public static Map<String, Double> readStirngMap(String filePath) throws IOException {
        Map<String, Double> stringDoubleMap = new HashMap<>();
        try (BufferedReader br = new BufferedReader(new FileReader(filePath))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] values = line.split(",");
                if (values.length == 2) {
                    stringDoubleMap.put(values[0], Double.parseDouble(values[1]));
                }
            }
        }
        return stringDoubleMap;
    }
}
