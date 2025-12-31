package zyt.study.planoptimizer.estimateSubgraph;

import java.io.*;
import java.util.HashMap;
import java.util.Map;

public class GetDBHitService {
    public static Map<String, Double> dbHitMap = new HashMap<>();

    public static void loadDbHits(String csvFile) {
        try (InputStream inputStream = GetDBHitService.class.getClassLoader().getResourceAsStream(csvFile);
             BufferedReader br = new BufferedReader(new InputStreamReader(inputStream))) {
            if (inputStream == null) {
                throw new FileNotFoundException("Resource not found: " + csvFile);
            }
            String line;
            dbHitMap.clear(); // 清空已有数据
            while ((line = br.readLine()) != null) {
                String[] values = line.split(",");
                String label1 = values[0].trim(); // Label1
                String relationship = values[1].trim(); // Relationship
                double perDbHits = Double.parseDouble(values[3].trim()); // perDbHits

                // 使用 Label1 和 Relationship 作为键，perDbHits 作为值
                String key = label1 + "->" + relationship; // 创建唯一键
                dbHitMap.put(key, perDbHits);
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
