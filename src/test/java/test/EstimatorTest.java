package test;

import zyt.study.planoptimizer.CypherGenerator.QueryPlanToCypher;
import zyt.study.planoptimizer.POJO.Edge;
import zyt.study.planoptimizer.POJO.GraphData;
import zyt.study.planoptimizer.estimateSubgraph.GraphEstimator;
import zyt.study.planoptimizer.POJO.QueryGraphParser;

import java.io.IOException;
import java.util.List;

public class EstimatorTest {
    public static void main(String[] args) throws IOException {
        /*System.out.println(QueryPlanToCypher.generateCypherQuery("src/main/resources/QueryGraph/14",0.5));
        QueryGraphParser QueryGraphParser = new QueryGraphParser();
        GraphData graphData = QueryGraphParser.GetQueryGraph("src/main/resources/QueryGraph/14");
        for (Edge edge:graphData.getEdges().values()) {
            System.out.println(edge.sqlEdge());
        }
        List<GraphData> graphDataList = graphData.getAllInducedSubgraphs();
        List<GraphData> graphDataList2 = graphData.getAllSubgraphs();*/
        /*for (int index = 0; index < graphDataList2.size(); index++) {
            GraphData graphData2 = graphDataList2.get(index);
            System.out.println("Index: " + index);
            graphData2.printGraph();
        }*/
        /*int index = 1;
        Neo4jQueryService neo4jQueryService = new Neo4jQueryService();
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
        }
        GraphEstimator.neo4jQueryService.close();*/
    }
}
