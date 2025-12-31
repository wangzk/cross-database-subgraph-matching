package test;

import zyt.study.planoptimizer.POJO.GraphData;
import zyt.study.planoptimizer.POJO.QueryGraphParser;

import java.io.IOException;

public class GraphDataTest {
    public static void main(String[] args) throws IOException {
        /*Level3 level31 = new Level3("Person","in","HAS_MEMBER","Forum","in","CONTAINER_OF","Post");
        Level3 level32 = new Level3("Post","in","CONTAINER_OF","Forum","in","HAS_MEMBER","Person");
        System.out.println(level31.equals(level32));
        Map<Level3, Integer> test = new HashMap<>();
        test.put(level31,6);
        System.out.println(test.get(level32));*/
//        QueryGraphParser QueryGraphParser = new QueryGraphParser();
//        GraphData graphData = QueryGraphParser.GetQueryGraph("src/main/resources/QueryGraph/4");
//        System.out.println(graphData.countCycles());
        QueryGraphParser QueryGraphParser = new QueryGraphParser();
        GraphData graphData = QueryGraphParser.GetQueryGraph("src/main/resources/QueryGraph/ExpGraphSF1/17.2");
        System.out.println(graphData.getAllSubgraphs().size());
        System.out.println(graphData.getAllInducedSubgraphs().size());

    }
}
