package zyt.study.planoptimizer.QueryPlanOptimizer;

import lombok.Data;
import zyt.study.planoptimizer.POJO.GraphData;
import zyt.study.planoptimizer.estimateSubgraph.GraphEstimator;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

@Data
public abstract class AbstractQueryPlanOptimizer {
    // 用了静态变量表示执行计划，只能执行一次neo4j优化或postgresql优化，不能一起执行
    // 执行计划的成本
    public static Map<QueryPlanTreeNode, Double> planCostMap = new HashMap<>();
    // 某个图对应的执行计划
    public static Map<GraphData, QueryPlanTreeNode> glogue = new HashMap<>();

    // 清空静态变量的方法
    public static void clear() {
        planCostMap.clear(); // 清空执行计划成本 map
        glogue.clear();      // 清空执行计划 map
        GraphEstimator.graphEstimatorMap.clear(); // 清空估计值map
    }

    public void PlanOptimizer(GraphData pattern, double joinCost) throws IOException {
        for (GraphData subgraph : pattern.getAllSubgraphs()) {
            if (subgraph.getNumberOfVertices() == 1) {
                QueryPlanTreeNode leaf = new QueryPlanTreeNode();
                leaf.setGraph(subgraph);
                glogue.put(subgraph, leaf);
                planCostMap.put(leaf, GraphEstimator.estimateSubgraphNumber(subgraph));
            } else {
                SearchPlan(subgraph, joinCost, false);
            }
        }
    }

    public abstract void SearchPlan(GraphData pattern, double joinCost, boolean verbose) throws IOException;

    public void JoinSubgraph(GraphData pattern, GraphData subgraph1, GraphData subgraph2,
                             double joinCost, boolean verbose) throws IOException {
        double cost = Double.MAX_VALUE;
        if (glogue.containsKey(pattern)) {
            cost = planCostMap.get(glogue.get(pattern));
        }
        double tmpCost1 = planCostMap.get(glogue.get(subgraph1)) + planCostMap.get(glogue.get(subgraph2))
                + GraphEstimator.estimateSubgraphNumber(pattern);
        if (tmpCost1 >= cost) return;
        // (子图1数量+子图2数量)*连接成本占比*两个子图交集数量 + 子图1的估计成本 + 子图2的估计成本 + 估计图数量
        double tmpCost2 = joinCost + tmpCost1;
        if (cost > tmpCost2) {
            cost = tmpCost2;
            QueryPlanTreeNode nowNode = new QueryPlanTreeNode();
            nowNode.setGraph(pattern);
            nowNode.setLeft(glogue.get(subgraph1));
            nowNode.setRight(glogue.get(subgraph2));
            nowNode.setOperation("JOIN");
            planCostMap.put(nowNode, cost);
            glogue.put(pattern, nowNode);
        }
    }

    public void ExpandSubgraph(GraphData pattern, GraphData subgraph, double expandCost) throws IOException {
        Double esCostSub = planCostMap.get(glogue.get(subgraph));
        double cost = Double.MAX_VALUE;
        if (glogue.containsKey(pattern)) {
            cost = planCostMap.get(glogue.get(pattern));
        }
        double tmpCost = esCostSub + GraphEstimator.estimateSubgraphNumber(pattern) + expandCost;
        if (cost > tmpCost) {
            // 子图1 expand 出新图总开销 = 子图1的成本 + 估计图的数量 + 扩展开销
            cost = tmpCost;
            QueryPlanTreeNode nowNode = new QueryPlanTreeNode();
            nowNode.setGraph(pattern);
            nowNode.setLeft(glogue.get(subgraph));
            nowNode.setRight(null);
            nowNode.setOperation("EXPAND");
            planCostMap.put(nowNode, cost);
            glogue.put(pattern, nowNode);
        }
        /*if (pattern.getEdges().size()==13 && !subgraph.getEdges().containsKey("10") && subgraph.getEdges().size()==12) {
            System.out.println("大环扩展forum2的成本为："+cost);
            subgraph.printGraph();
        }*/
    }

    public void ExpandIntoSubgraph(GraphData pattern, GraphData subgraph, double expandCost, double expandIntoFactor) throws IOException {
        Double esCostSub = planCostMap.get(glogue.get(subgraph));
        Double esNumSub = GraphEstimator.estimateSubgraphNumber(subgraph);
        double cost = Double.MAX_VALUE;
        if (glogue.containsKey(pattern)) {
            cost = planCostMap.get(glogue.get(pattern));
        }
        double tmpCost = esNumSub * expandIntoFactor + esCostSub + GraphEstimator.estimateSubgraphNumber(pattern) + expandCost;
        if (cost > tmpCost) {
            // 子图1 expand(Into) 出新图总开销 = 子图1的数量 * expand(Into)操作成本因子 + 子图1的成本 + 估计图的数量 + 扩展开销
            // 因为子图1通过该操作连接成环，对于每个连接点1和连接点2的组合，判断他们之间是否存在边
            cost = tmpCost;
            QueryPlanTreeNode nowNode = new QueryPlanTreeNode();
            nowNode.setGraph(pattern);
            nowNode.setLeft(glogue.get(subgraph));
            nowNode.setRight(null);
            nowNode.setOperation("EXPAND(INTO)");
            planCostMap.put(nowNode, cost);
            glogue.put(pattern, nowNode);
            /*if (pattern.getEdges().size() == 5 && !subgraph.getEdges().containsKey("2") && subgraph.getEdges().size() == 4) {
                System.out.println("最优执行计划的成本为：" + cost);
                System.out.println(planCostMap.get(glogue.get(pattern)));
                subgraph.printGraph();
            }*/
        }

    }
}