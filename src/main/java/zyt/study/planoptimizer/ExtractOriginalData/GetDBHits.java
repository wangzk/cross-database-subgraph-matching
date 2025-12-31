package zyt.study.planoptimizer.ExtractOriginalData;

import java.io.BufferedReader;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.IOException;

public class GetDBHits {
    public static String getCypherQuery(String label1, String relation, String label2, String scanId, String scanLabel) {
        String cypherQuery = String.format("PROFILE MATCH (v1:%s)-[:%s]->(v2:%s) USING SCAN %s:%s RETURN count(*);",
                label1, relation, label2, scanId, scanLabel);
        return cypherQuery;
    }

    public static void main(String[] args) throws IOException {
        BufferedReader reader = new BufferedReader(new FileReader("src/main/resources/csv/sf1_level2.csv"));
        String line = reader.readLine();
        while ((line = reader.readLine()) != null) {
            String[] parts = line.split(",");
            String entity1 = parts[0].trim();
            String relation = parts[1].trim();
            String entity2 = parts[2].trim();

            // 运行第一个查询，以 entity1 扫描，获取 db hits
            System.out.println(getCypherQuery(entity1, relation, entity2,"v1", entity1));

            // 运行第二个查询，以 entity2 扫描，获取 db hits
            System.out.println(getCypherQuery(entity1, relation, entity2,"v2", entity2));
        }
    }
}
