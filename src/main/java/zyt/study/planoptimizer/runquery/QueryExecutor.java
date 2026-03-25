package zyt.study.planoptimizer.runquery;

import zyt.study.planoptimizer.CypherGenerator.GraphDataToCypher;
import zyt.study.planoptimizer.CypherGenerator.QueryPlanToCypher;
import zyt.study.planoptimizer.POJO.GraphData;
import zyt.study.planoptimizer.POJO.QueryGraphParser;
import zyt.study.planoptimizer.QueryPlanOptimizer.AbstractQueryPlanOptimizer;
import zyt.study.planoptimizer.QueryPlanOptimizer.QueryPlanTreeNode;
import zyt.study.planoptimizer.SQLGenerator.GenerateSQL;
import zyt.study.planoptimizer.estimateSubgraph.GetDBHitService;
import zyt.study.planoptimizer.estimateSubgraph.GraphEstimator;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class QueryExecutor {

    public static void executeQuery(String queryGraphPath, String port, String scaleFactor,
                                    int SQLJoinCost, int CypherJoinCost, String outputDir, String confPath) {
        try {
            Path outputPath = Paths.get(outputDir).toAbsolutePath().normalize();
            Files.createDirectories(outputPath);
            // 解析查询图
            QueryGraphParser queryGraphParser = new QueryGraphParser();
            GraphData graphData = queryGraphParser.GetQueryGraph(queryGraphPath);

            // 读取 Glogue 数据
            String neo4jUrl = "bolt://localhost:" + port;
            FilePaths filePaths = new FilePaths(confPath, scaleFactor);
            GraphEstimator.readGlogue(neo4jUrl, filePaths.getLevel1Path(), filePaths.getLevel2Path(),
                    filePaths.getLevel3Path(), filePaths.getSparseRatioPath());

            // 优化查询计划
            long startTime = System.nanoTime();
            GenerateSQL.generateExecutionPlan(graphData, SQLJoinCost);
            long endTime = System.nanoTime();
            long durationInMillis = (endTime - startTime) / 1_000_000;
            long sqlPlanMs = durationInMillis;

            // 获取并打印查询计划树节点
            QueryPlanTreeNode queryPlanTreeNode = AbstractQueryPlanOptimizer.glogue.get(graphData);
            Double sqlPlanCost = queryPlanTreeNode == null ? null : AbstractQueryPlanOptimizer.planCostMap.get(queryPlanTreeNode);

            String withSql = GenerateSQL.generateWithSQLQuery(graphData);
            String leadingSql = GenerateSQL.generateLeadingSQLQuery(graphData);
            writeText(outputPath.resolve("with_optimized.sql"), withSql);
            writeText(outputPath.resolve("leading.sql"), leadingSql);

            GetDBHitService.loadDbHits("csv/Per_dbhits_sf" + scaleFactor + ".csv");
            AbstractQueryPlanOptimizer.clear();
            startTime = System.currentTimeMillis();
            QueryPlanToCypher.generateExecutionPlan(graphData, CypherJoinCost);
            endTime = System.currentTimeMillis();
            durationInMillis = (endTime - startTime) / 1_000_000;
            long cypherPlanMs = durationInMillis;

            // 获取并打印查询计划树节点
            QueryPlanTreeNode cypherTreeNode = AbstractQueryPlanOptimizer.glogue.get(graphData);
            Double cypherPlanCost = cypherTreeNode == null ? null : AbstractQueryPlanOptimizer.planCostMap.get(cypherTreeNode);

            String cypher = QueryPlanToCypher.generateCypherQuery(graphData);
            writeText(outputPath.resolve("optimized.cypher"), cypher);

            StringBuilder summary = new StringBuilder();
            summary.append("queryGraphPath=").append(queryGraphPath).append("\n");
            summary.append("scaleFactor=").append(scaleFactor).append("\n");
            summary.append("sqlJoinCost=").append(SQLJoinCost).append("\n");
            summary.append("cypherJoinCost=").append(CypherJoinCost).append("\n");
            summary.append("sqlPlanTimeMs=").append(sqlPlanMs).append("\n");
            summary.append("cypherPlanTimeMs=").append(cypherPlanMs).append("\n");
            summary.append("sqlPlanCost=").append(sqlPlanCost == null ? "N/A" : sqlPlanCost).append("\n");
            summary.append("cypherPlanCost=").append(cypherPlanCost == null ? "N/A" : cypherPlanCost).append("\n");
            writeText(outputPath.resolve("summary.txt"), summary.toString());

//            System.out.println("输出已写入目录: " + outputPath);
        } catch (Exception e) {
            System.err.println("执行查询时出错: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void writeText(Path path, String content) throws IOException {
        Files.writeString(path, content);
    }

    public static void execute11And10aQuery(String port, String scaleFactor, String targetDirPrefix,
                                            String resourceDir) throws IOException {
        String uri = "bolt://localhost:" + port;
        String scaleSuffix = "SF" + scaleFactor;
        FilePaths filePaths = new FilePaths(resourceDir, scaleFactor);
        GraphEstimator.readGlogue(uri, filePaths.getLevel1Path(), filePaths.getLevel2Path(),
                filePaths.getLevel3Path(), filePaths.getSparseRatioPath());

        // 设置源目录
        String[] sourceDirs = {
                resourceDir + "/QueryGraph/ExpGraph" + scaleSuffix,
                resourceDir + "/QueryGraph/MyExpGraph" + scaleSuffix
        };

        // 设置目标目录
        String[] targetDirs = {
                targetDirPrefix + "/ExpGraph" + scaleSuffix,
                targetDirPrefix + "/MyExpGraph" + scaleSuffix
        };

        // 确保目标目录存在
        for (String targetDir : targetDirs) {
            File targetDirectory = new File(targetDir);
            if (!targetDirectory.exists()) {
                targetDirectory.mkdirs();
            }
        }
        GetDBHitService.loadDbHits("csv/Per_dbhits_sf" + scaleFactor + ".csv");
        for (int i = 0; i < sourceDirs.length; i++) {
            String sourceDir = sourceDirs[i];
            String targetDir = targetDirs[i];

            File OptimizedDir = new File(targetDir, "Optimized");
            if (!OptimizedDir.exists()) OptimizedDir.mkdirs();

            // 遍历源目录下的所有文件
            File[] files = new File(sourceDir).listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isFile()) {
                        if (file.getName().contains("11") || file.getName().contains("10a")) {
                            try {
                                String filePath = file.getPath();
                                System.out.println("正在执行 " + filePath);
                                QueryGraphParser QueryGraphParser = new QueryGraphParser();
                                GraphData graphData = QueryGraphParser.GetQueryGraph(filePath);

                                AbstractQueryPlanOptimizer.clear();
                                QueryPlanToCypher.generateExecutionPlan(graphData, 3);
                                String withCypher = QueryPlanToCypher.generateNoDifferentEdgeCypherQuery(graphData);
                                String withCypherPath = Paths.get(OptimizedDir.getPath(), file.getName()).toString();
                                try (FileWriter writer = new FileWriter(withCypherPath)) {
                                    writer.write(withCypher);
                                }
                                System.out.println("生成并存储WithCypher查询: " + withCypherPath);
                            } catch (IOException e) {
                                System.err.println("处理文件失败: " + file.getName());
                                e.printStackTrace();
                            }
                        }
                    }
                }
            } else {
                System.err.println("源目录未找到或为空: " + sourceDir);
            }
        }
    }

    public static void makePropertyCypher(String port, String scaleFactor, String targetDirPrefix, String resourceDir) throws IOException {
        String uri = "bolt://localhost:" + port;
        FilePaths filePaths = new FilePaths(resourceDir, scaleFactor);
        GraphEstimator.readGlogue(uri, filePaths.getLevel1Path(), filePaths.getLevel2Path(),
                filePaths.getLevel3Path(), filePaths.getSparseRatioPath());

        // 确保目标目录存在
        File targetDirectory = new File(targetDirPrefix);
        if (!targetDirectory.exists()) {
            targetDirectory.mkdirs();
        }

        GetDBHitService.loadDbHits("csv/Per_dbhits_sf" + scaleFactor + ".csv");
        String sourceDir = resourceDir + "/DifferentPropertyGraph";

        // 在每个目标目录下创建 Optimized 和 NotOptimized 文件夹
        File OptimizedDir = new File(targetDirPrefix, "CypherOptimized");
        File notOptimizedDir = new File(targetDirPrefix, "Cypher");
        if (!OptimizedDir.exists()) OptimizedDir.mkdirs();
        if (!notOptimizedDir.exists()) notOptimizedDir.mkdirs();

        // 遍历源目录下的所有文件
        File[] files = new File(sourceDir).listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.isFile()) {
                    try {
                        String filePath = file.getPath();
                        System.out.println("正在执行 " + filePath);
                        QueryGraphParser QueryGraphParser = new QueryGraphParser();
                        GraphData graphData = QueryGraphParser.GetQueryGraph(filePath);

                        // 调用 generateExecutionPlan 方法
                        AbstractQueryPlanOptimizer.clear();
                        QueryPlanToCypher.generateExecutionPlan(graphData, 3);

                        // 调用普通Cypher生成
                        String cypher = GraphDataToCypher.generateCypherQuery(filePath);
                        String cypherPath = Paths.get(notOptimizedDir.getPath(), file.getName()).toString();
                        try (FileWriter writer = new FileWriter(cypherPath)) {
                            writer.write(cypher);
                        }
                        System.out.println("生成并存储Cypher查询: " + cypherPath);

                        // 调用优化Cypher生成
                        String withCypher = QueryPlanToCypher.generateCypherQuery(graphData);
                        String withCypherPath = Paths.get(OptimizedDir.getPath(), file.getName()).toString();
                        try (FileWriter writer = new FileWriter(withCypherPath)) {
                            writer.write(withCypher);
                        }
                        System.out.println("生成并存储WithCypher查询: " + withCypherPath);
                    } catch (IOException e) {
                        System.err.println("处理文件失败: " + file.getName());
                        e.printStackTrace();
                    }
                }
            }
        } else {
            System.err.println("源目录未找到或为空: " + sourceDir);
        }


        // 在每个目标目录下创建 Optimized 和 NotOptimized 文件夹
        File withOptimizedDir = new File(targetDirPrefix, "SQLOptimized");
        notOptimizedDir = new File(targetDirPrefix, "SQL");
        if (!withOptimizedDir.exists()) withOptimizedDir.mkdirs();
        if (!notOptimizedDir.exists()) notOptimizedDir.mkdirs();

        files = new File(sourceDir).listFiles();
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
                        GenerateSQL.generateExecutionPlan(graphData, 1);

                        // 调用普通SQL生成
                        String sql = GenerateSQL.generateSQLQuery(graphData);
                        String sqlPath = Paths.get(notOptimizedDir.getPath(), file.getName()).toString();
                        try (FileWriter writer = new FileWriter(sqlPath)) {
                            writer.write(sql);
                        }
                        System.out.println("生成并存储SQL查询: " + sqlPath);

                        // 调用WithSQL生成
                        String withSQL = GenerateSQL.generateWithSQLQuery(graphData);
                        String withSQLPath = Paths.get(withOptimizedDir.getPath(), file.getName()).toString();
                        try (FileWriter writer = new FileWriter(withSQLPath)) {
                            writer.write(withSQL);
                        }
                        System.out.println("生成并存储WithSQL查询: " + withSQLPath);
                    } catch (IOException e) {
                        System.err.println("处理文件失败: " + file.getName());
                        e.printStackTrace();
                    }
                }
            }
        } else {
            System.err.println("源目录未找到或为空: " + sourceDir);
        }
    }
}