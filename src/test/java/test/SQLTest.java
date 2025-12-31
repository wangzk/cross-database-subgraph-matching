package test;

import zyt.study.planoptimizer.POJO.GraphData;
import zyt.study.planoptimizer.QueryPlanOptimizer.AbstractQueryPlanOptimizer;
import zyt.study.planoptimizer.QueryPlanOptimizer.PostgreSQLQueryPlanOptimizer;
import zyt.study.planoptimizer.QueryPlanOptimizer.QueryPlanTreeNode;
import zyt.study.planoptimizer.POJO.QueryGraphParser;
import zyt.study.planoptimizer.SQLGenerator.GenerateSQL;
import zyt.study.planoptimizer.estimateSubgraph.GraphEstimator;

import java.io.IOException;

public class SQLTest {
    public static void main(String[] args) throws IOException {
        //System.out.println(GenerateSQL.generateSQLQuery("src/main/resources/QueryGraph/MyExpGraphSF1/11.2"));
        QueryGraphParser QueryGraphParser = new QueryGraphParser();
        GraphData graphData = QueryGraphParser.GetQueryGraph("src/main/resources/QueryGraph/ExpGraphSF1/4.2");
        GraphEstimator.readGlogue("bolt://localhost:8888", "src/main/resources/csv/sf1_level1.csv",
                "src/main/resources/csv/sf1_level2.csv", "src/main/resources/csv/sf1_level3.csv",
                "src/main/resources/csv/SF1_SparseRatio.csv");
        AbstractQueryPlanOptimizer postgreSQLQueryPlanOptimizer = new PostgreSQLQueryPlanOptimizer();
        postgreSQLQueryPlanOptimizer.PlanOptimizer(graphData, 1);
        QueryPlanTreeNode queryPlanTreeNode = PostgreSQLQueryPlanOptimizer.glogue.get(graphData);
        queryPlanTreeNode.printPostOrder(queryPlanTreeNode);
        long startTime = System.nanoTime();
        System.out.println(GenerateSQL.generateWithSQLQuery(graphData));
        long endTime = System.nanoTime();
        long durationInMillis = (endTime - startTime) / 1_000_000;
        System.out.println("执行计划计算时间: " + durationInMillis + " ms");
    }
}
