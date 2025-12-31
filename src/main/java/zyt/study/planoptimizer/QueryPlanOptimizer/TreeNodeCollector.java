package zyt.study.planoptimizer.QueryPlanOptimizer;

import lombok.Data;
import zyt.study.planoptimizer.POJO.GraphData;
import zyt.study.planoptimizer.POJO.Vertex;
import zyt.study.planoptimizer.SQLGenerator.TraversalVertex;
import zyt.study.planoptimizer.estimateSubgraph.GraphEstimator;

import java.io.IOException;
import java.util.*;

@Data
public class TreeNodeCollector {
    private Set<Vertex> leafNodes = new HashSet<>();
    private Set<Vertex> intermediateNodes = new HashSet<>();
    private QueryPlanTreeNode firstJoinNode;
    private List<QueryPlanTreeNode> queryPlanTreeNodeList = new ArrayList<>();
    private List<QueryPlanTreeNode> levelTreeNodeList = new ArrayList<>();
    private Map<QueryPlanTreeNode, Double> minEstimateNumFromAncestors = new HashMap<>();

    public TreeNodeCollector(QueryPlanTreeNode root) throws IOException {
        collectNodes(root, new TraversalVertex());
    }

    public QueryPlanTreeNode findLastNode(QueryPlanTreeNode root) {
        if (root == null) return null;
        Queue<QueryPlanTreeNode> queue = new LinkedList<>();
        queue.offer(root);
        QueryPlanTreeNode lastNode = null;
        while (!queue.isEmpty()) {
            lastNode = queue.poll();
            levelTreeNodeList.add(lastNode);
            if (lastNode.getLeft() != null) {
                queue.offer(lastNode.getLeft());
            }
            if (lastNode.getRight() != null) {
                queue.offer(lastNode.getRight());
            }
        }
        return lastNode; // 最后一个访问的节点
    }

    /**
     * 后序遍历树并收集叶子节点、中间交叉节点、带环图列表、leading顺序
     *
     * @param node 当前节点。
     */
    public String collectNodes(QueryPlanTreeNode node, TraversalVertex traversalVertex) throws IOException {
        if (node == null) return null;
        // 当前节点估计值 先序，根左右
        double estimateNum = GraphEstimator.estimateSubgraphNumber(node.getGraph());
        if (!minEstimateNumFromAncestors.containsKey(node) || minEstimateNumFromAncestors.get(node) > estimateNum) {
            minEstimateNumFromAncestors.put(node, estimateNum);
        }
        if (node.getLeft() != null) minEstimateNumFromAncestors.put(node.getLeft(), estimateNum);
        if (node.getRight() != null) minEstimateNumFromAncestors.put(node.getRight(), estimateNum);
        // 递归遍历左右子节点
        String left = collectNodes(node.getLeft(), traversalVertex);
        String right = collectNodes(node.getRight(), traversalVertex);
        queryPlanTreeNodeList.add(node);
        // 检查是否为叶子节点（没有左右子节点）
        if (node.getLeft() == null && node.getRight() == null) {
            leafNodes.add(node.getGraph().getVertices().values().iterator().next());
        }
        // 检查是否为中间交叉节点（有两个子节点）
        if (node.getLeft() != null && node.getRight() != null) {
            if (firstJoinNode == null) firstJoinNode = node;
            GraphData intersectionGraph = node.getLeft().getGraph();
            QueryPlanTreeNode otherChild = node.getRight();
            // 计算左右子节点的交集
            if (!intersectionGraph.equals(otherChild.getGraph())) {
                intersectionGraph = intersectionGraph.getIntersection(otherChild.getGraph());
            }
            // 将交集拆分为连通分量并存储顶点作为交叉节点
            for (GraphData g : intersectionGraph.splitIntoConnectedComponents()) {
                intermediateNodes.add(g.getVertices().values().iterator().next());
            }
        }
        String leading;
        if (left == null) {
            traversalVertex.getVertices().add(node.getGraph().getVertices().values().iterator().next().getId());
            return "v" + node.getGraph().getVertices().values().iterator().next().getId();
        } else if (right == null) {
            String value = node.getGraph().removeOneSubgraph(node.getLeft().getGraph()).getId();
            leading = "(" + left + " e" + value + ")";
        } else {
            leading = "(" + left + " " + right + ")";
        }
        for (String vertexId : node.getGraph().getVertices().keySet()) {
            if (traversalVertex.hasVertex(vertexId) || minEstimateNumFromAncestors.get(node) < estimateNum) continue;
            traversalVertex.getVertices().add(vertexId);
            leading = "(" + leading + " v" + vertexId + ")";
        }
        return leading;
    }
}