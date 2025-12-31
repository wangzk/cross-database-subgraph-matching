package zyt.study.planoptimizer.QueryPlanOptimizer;

import zyt.study.planoptimizer.POJO.Edge;
import zyt.study.planoptimizer.POJO.GraphData;
import zyt.study.planoptimizer.POJO.Vertex;
import zyt.study.planoptimizer.estimateSubgraph.GetDBHitService;
import zyt.study.planoptimizer.estimateSubgraph.GraphEstimator;

import java.io.IOException;
import java.util.List;

public class Neo4jQueryPlanOptimizer extends AbstractQueryPlanOptimizer {
    public void SearchPlan(GraphData pattern, double joinFactor, boolean verbose) throws IOException {
        // expandInto 因子设为 1
        SearchPlan(pattern, joinFactor, verbose, 1);
    }

    public void SearchPlan(GraphData pattern, double joinFactor, boolean verbose, double expandIntoFactor) throws IOException {
        List<GraphData> allSubgraph = pattern.getAllSubgraphs();
        for (GraphData subgraph1 : allSubgraph) {
            for (GraphData subgraph2 : allSubgraph) {
                if (subgraph1.hasCommonEdge(subgraph2) // 如果两个子图中有一个和现在图相同或者两个子图有重合边则跳过
                        || subgraph1.getEdges().size() == pattern.getEdges().size()
                        || subgraph2.getEdges().size() == pattern.getEdges().size()) continue;
                if (subgraph1.getEdges().size() == pattern.getEdges().size() - 1) {
                    Edge edge = pattern.removeOneSubgraph(subgraph1);
                    Vertex vertex; // 找到扩展的顶点
                    if (subgraph1.getVertices().containsKey(edge.getStartVertex().getId())) {
                        vertex = edge.getStartVertex();
                    } else {
                        vertex = edge.getEndVertex();
                    }
                    String dbHitKey = vertex.getLabel() + "->" + edge.getLabel();
                    double expandCost = GetDBHitService.dbHitMap.get(dbHitKey) * GraphEstimator.estimateSubgraphNumber(subgraph1);
                    if (pattern.countCycles() == subgraph1.countCycles()) {
                        ExpandSubgraph(pattern, subgraph1, expandCost);
                    } else {
                        if (subgraph1.getNumberOfVertices() == pattern.getNumberOfVertices()) {
                            ExpandIntoSubgraph(pattern, subgraph1, expandCost, expandIntoFactor);
                        }
                    }
                }
                if (subgraph1.getEdges().size() + subgraph2.getEdges().size()
                        == pattern.getEdges().size() && pattern.getEdges().size() != 1) {
                    List<GraphData> intersectionList = subgraph1.getIntersection(subgraph2, true);
                    double joinCost = joinFactor * intersectionList.size() *
                            (GraphEstimator.estimateSubgraphNumber(subgraph1) + GraphEstimator.estimateSubgraphNumber(subgraph2));
                    JoinSubgraph(pattern, subgraph1, subgraph2, joinCost, verbose); // 二元连接
                }
            }
        }
    }
}
