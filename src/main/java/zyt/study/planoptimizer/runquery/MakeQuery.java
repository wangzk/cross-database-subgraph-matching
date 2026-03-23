package zyt.study.planoptimizer.runquery;

import zyt.study.planoptimizer.CypherGenerator.GraphDataToCypher;
import zyt.study.planoptimizer.CypherGenerator.QueryPlanToCypher;
import zyt.study.planoptimizer.POJO.GraphData;
import zyt.study.planoptimizer.QueryPlanOptimizer.AbstractQueryPlanOptimizer;
import zyt.study.planoptimizer.SQLGenerator.GenerateSQL;
import zyt.study.planoptimizer.POJO.QueryGraphParser;
import zyt.study.planoptimizer.estimateSubgraph.GetDBHitService;
import zyt.study.planoptimizer.estimateSubgraph.GraphEstimator;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Paths;
import java.util.Objects;

public class MakeQuery {
    public static void makeQuery(String port, String scaleFactor, String targetDirPrefix, String cypherOrSQL, String resourceDir) throws IOException {
        // 构建 URI
        String uri = "bolt://localhost:" + port;
        process(uri, scaleFactor, targetDirPrefix, cypherOrSQL, resourceDir);
    }

    public static void process(String uri, String scaleFactor, String targetDirPrefix, String cypherOrSQL, String resourceDir) throws IOException {
        // 确定路径中使用的后缀（SF1 或 SF10）
        String scaleSuffix = "SF" + scaleFactor;
        FilePaths filePaths = new FilePaths(resourceDir, scaleFactor);
        // 读取 Graph Estimator 配置
        GraphEstimator.readGlogue(uri, filePaths.getLevel1Path(), filePaths.getLevel2Path(),
                filePaths.getLevel3Path(), filePaths.getSparseRatioPath());

        // 设置源目录
        String[] sourceDirs = {
                resourceDir + "/QueryGraph/ExpGraph" + scaleSuffix,
                resourceDir + "/QueryGraph/MyExpGraph" + scaleSuffix
        };

        // 设置目标目录
        String[] targetDirs = {
                targetDirPrefix + "/" + cypherOrSQL + "/ExpGraph" + scaleSuffix,
                targetDirPrefix + "/" + cypherOrSQL + "/MyExpGraph" + scaleSuffix
        };

        // 确保目标目录存在
        for (String targetDir : targetDirs) {
            File targetDirectory = new File(targetDir);
            if (!targetDirectory.exists()) {
                targetDirectory.mkdirs();
            }
        }
        if (Objects.equals(cypherOrSQL, "Cypher")) {
            GetDBHitService.loadDbHits("csv/Per_dbhits_sf" + scaleFactor + ".csv");
            cypher(sourceDirs, targetDirs);
        } else {
            sql(sourceDirs, targetDirs);
        }
    }

    private static void cypher(String[] sourceDirs, String[] targetDirs) {
        // 对每个源路径进行处理
        for (int i = 0; i < sourceDirs.length; i++) {
            String sourceDir = sourceDirs[i];
            String targetDir = targetDirs[i];

            // 在每个目标目录下创建 Optimized 和 NotOptimized 文件夹
            File OptimizedDir = new File(targetDir, "Optimized");
            File notOptimizedDir = new File(targetDir, "NotOptimized");
            if (!OptimizedDir.exists()) OptimizedDir.mkdirs();
            if (!notOptimizedDir.exists()) notOptimizedDir.mkdirs();

            // 创建CSV文件记录执行时间
            String generateTime = Paths.get(targetDir, "GenerateTime.csv").toString();

            try (BufferedWriter timeWriter = new BufferedWriter(new FileWriter(generateTime, true))) {
                timeWriter.write("query,makePlanTime,makeStatementTime\n");
                File[] files = new File(sourceDir).listFiles(); // 遍历源目录下的所有文件
                if (files != null) {
                    for (File file : files) {
                        if (file.isFile()) {
                            try {
                                String filePath = file.getPath();
                                System.out.println("正在执行 " + filePath);
                                QueryGraphParser QueryGraphParser = new QueryGraphParser();
                                GraphData graphData = QueryGraphParser.GetQueryGraph(filePath);

                                // 调用 generateExecutionPlan 方法并记录时间
                                AbstractQueryPlanOptimizer.clear();
                                long startTime = System.currentTimeMillis();
                                QueryPlanToCypher.generateExecutionPlan(graphData, 3);
                                long endTime = System.currentTimeMillis();
                                long makePlanTime = endTime - startTime;

                                // 调用普通Cypher生成
                                String cypher = GraphDataToCypher.generateCypherQuery(filePath);
                                String cypherPath = Paths.get(notOptimizedDir.getPath(), file.getName()).toString();
                                try (FileWriter writer = new FileWriter(cypherPath)) {
                                    writer.write(cypher);
                                }
                                System.out.println("生成并存储Cypher查询: " + cypherPath);

                                // 调用优化Cypher生成
                                startTime = System.currentTimeMillis();
                                String withCypher = QueryPlanToCypher.generateCypherQuery(graphData);
                                endTime = System.currentTimeMillis();
                                long makeStatementTime = endTime - startTime;
                                String withCypherPath = Paths.get(OptimizedDir.getPath(), file.getName()).toString();
                                try (FileWriter writer = new FileWriter(withCypherPath)) {
                                    writer.write(withCypher);
                                }
                                System.out.println("生成并存储WithCypher查询: " + withCypherPath);
                                timeWriter.write(file.getName() + "," + makePlanTime + "," + makeStatementTime + "\n");
                            } catch (IOException e) {
                                System.err.println("处理文件失败: " + file.getName());
                                e.printStackTrace();
                            }
                        }
                    }
                } else {
                    System.err.println("源目录未找到或为空: " + sourceDir);
                }
            } catch (IOException e) {
                System.err.println("写入CSV文件失败: " + e.getMessage());
            }
        }
    }

    private static void sql(String[] sourceDirs, String[] targetDirs) {
        for (int i = 0; i < sourceDirs.length; i++) {
            String sourceDir = sourceDirs[i];
            String targetDir = targetDirs[i];

            // 在每个目标目录下创建 Optimized 和 NotOptimized 文件夹
            File withOptimizedDir = new File(targetDir, "WithOptimized");
            // File leadingOptimizedDir = new File(targetDir, "LeadingOptimized");
            File notOptimizedDir = new File(targetDir, "NotOptimized");
            if (!withOptimizedDir.exists()) withOptimizedDir.mkdirs();
            // if (!leadingOptimizedDir.exists()) leadingOptimizedDir.mkdirs();
            if (!notOptimizedDir.exists()) notOptimizedDir.mkdirs();

            // 创建CSV文件记录执行时间
            String timeCsv = Paths.get(targetDir, "GenerateTime.csv").toString();

            try (BufferedWriter timeWriter = new BufferedWriter(new FileWriter(timeCsv, true))) {
                timeWriter.write("query,makePlanTime,makeStatementTime\n");
                File[] files = new File(sourceDir).listFiles(); // 遍历源目录下的所有文件
                if (files != null) {
                    for (File file : files) {
                        if (file.isFile()) {
                            try {
                                String filePath = file.getPath();
                                System.out.println("正在执行 " + filePath);
                                QueryGraphParser QueryGraphParser = new QueryGraphParser();
                                GraphData graphData = QueryGraphParser.GetQueryGraph(filePath);

                                // 调用 generateExecutionPlan 方法并记录时间
                                AbstractQueryPlanOptimizer.clear();
                                long startTime = System.currentTimeMillis();
                                GenerateSQL.generateExecutionPlan(graphData, 1);
                                long endTime = System.currentTimeMillis();
                                long makePlanTime = endTime - startTime;

                                // 调用普通SQL生成
                                String sql = GenerateSQL.generateSQLQuery(graphData);
                                String sqlPath = Paths.get(notOptimizedDir.getPath(), file.getName()).toString();
                                try (FileWriter writer = new FileWriter(sqlPath)) {
                                    writer.write(sql);
                                }
                                System.out.println("生成并存储SQL查询: " + sqlPath);

                                // 调用WithSQL生成
                                startTime = System.currentTimeMillis();
                                String withSQL = GenerateSQL.generateWithSQLQuery(graphData);
                                endTime = System.currentTimeMillis();
                                long makeStatementTime = endTime - startTime;
                                String withSQLPath = Paths.get(withOptimizedDir.getPath(), file.getName()).toString();
                                try (FileWriter writer = new FileWriter(withSQLPath)) {
                                    writer.write(withSQL);
                                }
                                System.out.println("生成并存储WithSQL查询: " + withSQLPath);
                                timeWriter.write(file.getName() + "," + makePlanTime + "," + makeStatementTime + "\n");

                                // 调用leadingSQL生成
                                /*startTime = System.currentTimeMillis();
                                StringBuilder leadingSQL = new StringBuilder(GenerateSQL.generateLeadingSQLQuery(graphData));
                                leadingSQL.append(sql);
                                endTime = System.currentTimeMillis();
                                executionTime = endTime - startTime;
                                String leadingSqlPath = Paths.get(leadingOptimizedDir.getPath(), file.getName()).toString();
                                try (FileWriter writer = new FileWriter(leadingSqlPath)) {
                                    writer.write(leadingSQL.toString());
                                }
                                System.out.println("生成并存储leadingSQL查询: " + leadingSqlPath);
                                leadingSqlTimeWriter.write(file.getName() + "," + executionTime + "\n");*/
                            } catch (IOException e) {
                                System.err.println("处理文件失败: " + file.getName());
                                e.printStackTrace();
                            }
                        }
                    }
                } else {
                    System.err.println("源目录未找到或为空: " + sourceDir);
                }

            } catch (IOException e) {
                System.err.println("写入CSV文件失败: " + e.getMessage());
            }
        }
    }
}
