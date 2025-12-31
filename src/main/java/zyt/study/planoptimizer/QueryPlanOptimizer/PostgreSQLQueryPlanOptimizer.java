package zyt.study.planoptimizer.QueryPlanOptimizer;

import zyt.study.planoptimizer.POJO.Edge;
import zyt.study.planoptimizer.POJO.GraphData;
import zyt.study.planoptimizer.estimateSubgraph.GraphEstimator;

import java.io.IOException;
import java.util.List;

public class PostgreSQLQueryPlanOptimizer extends AbstractQueryPlanOptimizer {
    public void SearchPlan(GraphData pattern, double joinFactor, boolean verbose) throws IOException {
        List<GraphData> allSubgraph = pattern.getAllSubgraphs();
        double expandCost;
        for (GraphData subgraph1 : allSubgraph) {
            for (GraphData subgraph2 : allSubgraph) {
                if (subgraph1.hasCommonEdge(subgraph2) // 有子图和当前图相同或两个子图有重合边(不能join)则跳过
                        || subgraph1.getEdges().size() == pattern.getEdges().size()
                        || subgraph2.getEdges().size() == pattern.getEdges().size())
                    continue;
                double esSubgraph1 = GraphEstimator.estimateSubgraphNumber(subgraph1);
                double esSubgraph2 = GraphEstimator.estimateSubgraphNumber(subgraph2);
                if (subgraph1.getEdges().size() == pattern.getEdges().size() - 1) {
                    Edge edge = pattern.removeOneSubgraph(subgraph1);
                    double esJoinEdgeNum = GraphEstimator.stringLevel2DataMap.get(edge.getLabel());
                    if (pattern.countCycles() == subgraph1.countCycles()) {
                        double nestedLoopJoinCost = esSubgraph1 * Math.log(esJoinEdgeNum) / Math.log(100);
                        expandCost = esJoinEdgeNum + nestedLoopJoinCost;
                        ExpandSubgraph(pattern, subgraph1, expandCost);
                    } else {
                        if (subgraph1.getNumberOfVertices() == pattern.getNumberOfVertices()) {
                            expandCost = esSubgraph1 * esSubgraph1 * esJoinEdgeNum;
                            ExpandIntoSubgraph(pattern, subgraph1, expandCost, 0);
                        }
                    }
                }
                if (subgraph1.getEdges().size() + subgraph2.getEdges().size() == pattern.getEdges().size() && pattern.getEdges().size() != 1) {
                    double nestedLoopJoinCost = Math.min(esSubgraph1, esSubgraph2) * Math.log(Math.max(esSubgraph1, esSubgraph2)) / Math.log(100);
                    List<GraphData> intersectionList = subgraph1.getIntersection(subgraph2, true);
                    if (intersectionList.size() == 1) {
                        double joinCost = Math.min(esSubgraph1 + esSubgraph2, nestedLoopJoinCost) * joinFactor;
                        JoinSubgraph(pattern, subgraph1, subgraph2, joinCost, verbose); // 二元连接
                    }
                }
            }
        }
    }
}
