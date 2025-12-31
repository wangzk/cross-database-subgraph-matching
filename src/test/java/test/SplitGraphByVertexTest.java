package test;

import zyt.study.planoptimizer.CypherGenerator.GraphDataToCypher;
import zyt.study.planoptimizer.POJO.GraphData;
import zyt.study.planoptimizer.POJO.Vertex;
import zyt.study.planoptimizer.POJO.QueryGraphParser;

import java.io.IOException;
import java.util.List;

public class SplitGraphByVertexTest {
    public static void main(String[] args) throws IOException {
        System.out.println(GraphDataToCypher.generateCypherQuery("src/main/resources/QueryGraph/17"));
        QueryGraphParser QueryGraphParser = new QueryGraphParser();
        GraphData graphData = QueryGraphParser.GetQueryGraph("src/main/resources/QueryGraph/17");
        Vertex v = graphData.getVertices().values().iterator().next();
        List<GraphData> graphDataList = graphData.splitGraph(v);
        System.out.println(v.getId()+" "+v.getLabel());
        System.out.println();
        for (GraphData graphData1 : graphDataList) {
            graphData1.printGraph();
        }
    }
}
