package test;

import zyt.study.planoptimizer.CypherGenerator.QueryPlanToCypher;
import zyt.study.planoptimizer.POJO.GraphData;
import zyt.study.planoptimizer.QueryPlanOptimizer.AbstractQueryPlanOptimizer;
import zyt.study.planoptimizer.QueryPlanOptimizer.Neo4jQueryPlanOptimizer;
import zyt.study.planoptimizer.QueryPlanOptimizer.QueryPlanTreeNode;
import zyt.study.planoptimizer.POJO.QueryGraphParser;
import zyt.study.planoptimizer.estimateSubgraph.GetDBHitService;
import zyt.study.planoptimizer.estimateSubgraph.GraphEstimator;

import java.io.IOException;

public class QueryPlanTest {
    public static void main(String[] args) throws IOException {
        long startTime = System.nanoTime();
        //System.out.println(GraphDataToCypher.generateCypherQuery("src/main/resources/QueryGraph/17"));
        QueryGraphParser QueryGraphParser = new QueryGraphParser();
        GetDBHitService.loadDbHits("csv/Per_dbhits_sf10.csv");

        GraphData graphData = QueryGraphParser.GetQueryGraph("src/main/resources/QueryGraph/ExpGraphSF10/11.1");
        GraphEstimator.readGlogue("bolt://localhost:8889", "src/main/resources/csv/sf10_level1.csv", "src/main/resources/csv/sf1_level2.csv", "src/main/resources/csv/sf10_level3.csv", "src/main/resources/csv/SF10_SparseRatio.csv");
        //GraphData graphData = QueryGraphParser.GetQueryGraph("src/main/resources/QueryGraph/test/11");
        // 估计执行计划中所有子图数量
        /*for (GraphData i : graphData.getAllSubgraphs()) {
            i.printGraph();
            System.out.println("当前图的估计值为" + String.format("%.2f", GraphEstimator.estimateSubgraphNumber(i)));
            System.out.println();
        }*/
        AbstractQueryPlanOptimizer neo4jQueryPlanOptimizer = new Neo4jQueryPlanOptimizer();
        neo4jQueryPlanOptimizer.PlanOptimizer(graphData, 3);
        QueryPlanTreeNode queryPlanTreeNode = Neo4jQueryPlanOptimizer.glogue.get(graphData);
        queryPlanTreeNode.printPostOrder(queryPlanTreeNode);

        long endTime = System.nanoTime();
        long durationInMillis = (endTime - startTime) / 1_000_000;
        System.out.println(QueryPlanToCypher.generateNoDifferentEdgeCypherQuery(graphData));

        //System.out.println(QueryPlanToCypher.generateCypherQuery("src/main/resources/QueryGraph/ExpGraphSF1/17.1", 3));
        //System.out.println(QueryPlanToCypher.generateCypherQuery("src/main/resources/QueryGraph/test/11",3));
        /*QueryGraphParser QueryGraphParser = new QueryGraphParser();
        GraphData graphData = QueryGraphParser.GetQueryGraph("src/main/resources/QueryGraph/17");
        List<GraphData> graphDataList = graphData.getAllInducedSubgraphs();
        List<GraphData> graphDataList2 = graphData.getAllSubgraphs();*/
        //int index = 1;
        /*for (int index = 0; index < graphDataList2.size(); index++) {
            GraphData graphData2 = graphDataList2.get(index);
            System.out.println("Index: " + index);
            graphData2.printGraph();
        }*/
        /*Neo4jQueryService neo4jQueryService = new Neo4jQueryService();
        for (GraphData graphData1 : graphDataList) {
            System.out.println("第"+(index++)+"个子图");
            System.out.println(GraphDataToCypher.generateCypherQuery(graphData1));
            System.out.println("顶点数：" + graphData1.getNumberOfVertices());
            System.out.println(neo4jQueryService.executeCypherQuery(graphData1));
        }
        neo4jQueryService.close();*/
        /*for (GraphData graphData1 : graphDataList) {
            System.out.println();
            graphData1.printGraph();
            Double estimateNumber = GraphEstimator.estimateSubgraphNumber(graphData1);
            System.out.println(String.format("%.2f", estimateNumber));
            System.out.println();
        }*/
        //GraphEstimator.neo4jQueryService.close();
    }
}
