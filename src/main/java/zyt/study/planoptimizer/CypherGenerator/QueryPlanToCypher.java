package zyt.study.planoptimizer.CypherGenerator;

import zyt.study.planoptimizer.POJO.*;
import zyt.study.planoptimizer.QueryPlanOptimizer.*;
import zyt.study.planoptimizer.POJO.QueryGraphParser;

import java.io.IOException;
import java.util.*;

public class QueryPlanToCypher {

    public static void generateExecutionPlan(GraphData graphData, double joinCost) throws IOException { // 生成执行计划
        Neo4jQueryPlanOptimizer neo4jQueryPlanOptimizer = new Neo4jQueryPlanOptimizer();
        neo4jQueryPlanOptimizer.PlanOptimizer(graphData, joinCost);
    }

    public static String generateNoDifferentEdgeCypherQuery(GraphData graphData) throws IOException {
        TraversalFiltersHistory traversalFiltersHistory = new TraversalFiltersHistory();
        StringBuilder cypherQuery = new StringBuilder();
        QueryPlanTreeNode root = Neo4jQueryPlanOptimizer.glogue.get(graphData); // 获取执行计划树的根节点
        TreeNodeCollector collector = new TreeNodeCollector(root);
        collector.findLastNode(root);
        List<QueryPlanTreeNode> levelTreeNodeList = collector.getLevelTreeNodeList();
        QueryPlanTreeNode preNode = null;
        for (int t = levelTreeNodeList.size() - 1; t >= 0; t--) {
            QueryPlanTreeNode queryPlanTreeNode = levelTreeNodeList.get(t);
            if (preNode == null || (queryPlanTreeNode.getLeft() != null && queryPlanTreeNode.getLeft().equals(preNode))
                    || (queryPlanTreeNode.getRight() != null && queryPlanTreeNode.getRight().equals(preNode))) {
                cypherQuery.append(generateIntermediateNode(queryPlanTreeNode, preNode, null, traversalFiltersHistory));
                preNode = queryPlanTreeNode;
            }
        }
        return cypherQuery + "RETURN count(*) AS count";
    }

    public static String generateCypherQuery(GraphData graphData) throws IOException {
        if (graphData.countCycles() > 1 || graphData.getVertices().size() > 7) {
            StringBuilder cypherQuery = new StringBuilder(generateCypherQueryWithSplit(graphData));
            List<Edge> edges = new ArrayList<>(graphData.getEdges().values());
            int noEqualIndex = 0;
            for (int i = 0; i < edges.size(); i++) {
                for (int j = i + 1; j < edges.size(); j++) {
                    Edge edge1 = edges.get(i);
                    Edge edge2 = edges.get(j);
                    // 检查起点或终点相同、标签相同，并且 edgeAttributeFilter 为空
                    if ((edge1.getLabel().equals(edge2.getLabel()))
                            && (edge1.getStartVertex().getLabel().equals(edge2.getStartVertex().getLabel())
                            || edge1.getEndVertex().getLabel().equals(edge2.getEndVertex().getLabel()))) {
                        if (noEqualIndex == 0) {
                            cypherQuery.append("WHERE e").append(edge1.getId()).append("<>").append("e").append(edge2.getId());
                        } else {
                            cypherQuery.append(" AND e").append(edge1.getId()).append("<>").append("e").append(edge2.getId());
                        }
                        noEqualIndex++;
                    }
                }
            }
            return cypherQuery + "\nRETURN count(*) AS count";
        } else {
            // 获取执行计划树的根节点
            QueryPlanTreeNode root = Neo4jQueryPlanOptimizer.glogue.get(graphData);
            return generateCypherQueryWithoutSplit(root, null) + "\nRETURN count(*) AS count";
        }
    }

    public static String generateCypherQueryWithoutSplit(QueryPlanTreeNode queryPlanTreeNode,
                                                         TraversalFiltersHistory traversalFiltersHistory) throws IOException {
        StringBuilder cypherQuery = new StringBuilder(GraphDataToCypher.generateEdgesCypher(queryPlanTreeNode.getGraph()));
        GraphData graphData = queryPlanTreeNode.getGraph();
        // 收集起点和交叉节点
        TreeNodeCollector collector = new TreeNodeCollector(queryPlanTreeNode);
        cypherQuery.append("\n");
        // 执行计划树的叶子节点就用using scan，交叉节点就用using join on
        for (Vertex leaf : collector.getLeafNodes()) {
            cypherQuery.append("USING SCAN v").append(leaf.getId()).append(":").append(leaf.getLabel()).append(" ");
        }
        for (Vertex intermediate : collector.getIntermediateNodes()) {
            cypherQuery.append("USING JOIN ON v").append(intermediate.getId()).append(" ");
        }
        // 顶点属性过滤
        int filterIndex = 0;
        if (graphData.getVertexFilters() != null && !graphData.getVertexFilters().isEmpty()) {
            for (VertexAttributeFilter filter : graphData.getVertexFilters()) {
                if (GraphDataToCypher.shouldSkipFilter(filter, graphData)) continue;
                if (filterIndex == 0) {
                    cypherQuery.append(" WHERE ");
                } else {
                    cypherQuery.append(" AND ");
                }
                cypherQuery.append(String.format("v%s.%s %s", filter.getVertex().getId(), filter.getAttributeName(), filter.getFilterCondition()));
                filterIndex++;
                if (traversalFiltersHistory != null) {
                    traversalFiltersHistory.getVisitedVertexAttributeFilters().add(filter);
                }
            }
        }
        // 边属性过滤和结果
        cypherQuery.append(GraphDataToCypher.generateEdgeAttributeFiltersCypher(graphData, filterIndex));
        if (traversalFiltersHistory != null) {
            traversalFiltersHistory.getVisitedEdgeAttributeFilters().addAll(graphData.getEdgeFilters());
        }
        return cypherQuery.toString();
    }

    public static String generateIntermediateNode(QueryPlanTreeNode queryPlanTreeNode,
                                                  QueryPlanTreeNode leftQueryPlanTreeNode,
                                                  QueryPlanTreeNode rightQueryPlanTreeNode,
                                                  TraversalFiltersHistory traversalFiltersHistory) {
        StringBuilder cypherQuery = new StringBuilder("MATCH ");
        GraphData graphData = queryPlanTreeNode.getGraph();
        GraphData leftGraphData = null;
        GraphData rightGraphData = null;
        if (leftQueryPlanTreeNode != null) {
            leftGraphData = leftQueryPlanTreeNode.getGraph();
        }
        if (rightQueryPlanTreeNode != null) {
            rightGraphData = rightQueryPlanTreeNode.getGraph();
        }
        int edgeIndex = 0;
        for (Map.Entry<String, Edge> entry : graphData.getEdges().entrySet()) {
            if (leftGraphData != null && leftGraphData.getEdges().containsKey(entry.getKey())) continue; // 左孩子处理过
            if (rightGraphData != null && rightGraphData.getEdges().containsKey(entry.getKey())) continue; // 右孩子处理过
            edgeIndex = getEdgeIndex(cypherQuery, edgeIndex, entry);
        }
        if (edgeIndex == 0) return "";
        // 1. 处理顶点属性过滤
        int filterIndex = 0;
        if (graphData.getVertexFilters() != null && !graphData.getVertexFilters().isEmpty()) {
            for (VertexAttributeFilter filter : graphData.getVertexFilters()) {
                if (!traversalFiltersHistory.getVisitedVertexAttributeFilters().contains(filter)) {
                    if (GraphDataToCypher.shouldSkipFilter(filter, graphData))
                        continue;
                    if (filterIndex == 0) {
                        cypherQuery.append(" WHERE ");
                    } else {
                        cypherQuery.append(" AND ");
                    }
                    cypherQuery.append(String.format("v%s.%s %s", filter.getVertex().getId(), filter.getAttributeName(), filter.getFilterCondition()));
                    filterIndex++;
                    traversalFiltersHistory.getVisitedVertexAttributeFilters().add(filter);
                }
            }
        }
        // 2. 边属性过滤和结果
        if (graphData.getEdgeFilters() != null && !graphData.getEdgeFilters().isEmpty()) {
            for (EdgeAttributeFilter filter : graphData.getEdgeFilters()) {
                if (!traversalFiltersHistory.getVisitedEdgeAttributeFilters().contains(filter)) {
                    if (filterIndex == 0) {
                        cypherQuery.append(" WHERE ");
                    } else {
                        cypherQuery.append(" AND ");
                    }
                    cypherQuery.append(String.format("e%s.%s %s", filter.getEdge().getId(), filter.getAttributeName(), filter.getFilterCondition()));
                    filterIndex++;
                    traversalFiltersHistory.getVisitedEdgeAttributeFilters().add(filter);
                }
            }
        }
        cypherQuery.append(generateWithCypher(queryPlanTreeNode.getGraph().getVertices(),
                queryPlanTreeNode.getGraph().getEdges()));
        return cypherQuery.toString();
    }

    static int getEdgeIndex(StringBuilder cypherQuery, int edgeIndex, Map.Entry<String, Edge> entry) {
        if (edgeIndex > 0) {
            cypherQuery.append(", ");
        }
        Edge edge = entry.getValue();
        if (edge.getLabel().contains("knows")) {
            cypherQuery.append(String.format("(v%s: %s)-[e%s:%s]-(v%s: %s)", edge.getStartVertex().getId(),
                    edge.getStartVertex().getLabel(), edge.getId(), edge.getLabel(),
                    edge.getEndVertex().getId(), edge.getEndVertex().getLabel()));
        } else {
            cypherQuery.append(String.format("(v%s: %s)-[e%s:%s]->(v%s: %s)", edge.getStartVertex().getId(),
                    edge.getStartVertex().getLabel(), edge.getId(), edge.getLabel(),
                    edge.getEndVertex().getId(), edge.getEndVertex().getLabel()));
        }
        edgeIndex++;
        return edgeIndex;
    }

    public static String generateWithCypher(Map<String, Vertex> vertices, Map<String, Edge> edges) {
        StringBuilder cypherQuery = new StringBuilder("\nWITH DISTINCT ");
        int index = vertices.size() + edges.size();
        for (String vertexId : vertices.keySet()) {
            cypherQuery.append("v").append(vertexId);
            if (index > 1) {
                cypherQuery.append(", ");
            }
            index--;
        }
        for (String edgeId : edges.keySet()) {
            cypherQuery.append("e").append(edgeId);
            if (index > 1) {
                cypherQuery.append(", ");
            }
            index--;
        }
        return cypherQuery + "\n";
    }

    public static String generateCypherQueryWithSplit(GraphData graphData) throws IOException {
        TraversalFiltersHistory traversalFiltersHistory = new TraversalFiltersHistory();
        StringBuilder cypherQuery;
        QueryPlanTreeNode root = Neo4jQueryPlanOptimizer.glogue.get(graphData); // 获取执行计划树的根节点
        TreeNodeCollector collector = new TreeNodeCollector(root);
        QueryPlanTreeNode firstJoinNode = collector.getFirstJoinNode();
        if (firstJoinNode != null) {
            cypherQuery = new StringBuilder(generateCypherQueryWithoutSplit(firstJoinNode, traversalFiltersHistory));
            cypherQuery.append(generateWithCypher(firstJoinNode.getGraph().getVertices(), firstJoinNode.getGraph().getEdges()));
        } else {
            cypherQuery = new StringBuilder();
        }
        List<QueryPlanTreeNode> queryPlanTreeNodeList = collector.getQueryPlanTreeNodeList();
        boolean twoNode = collector.getFirstJoinNode() == null;
        QueryPlanTreeNode preNode = collector.getFirstJoinNode();
        for (QueryPlanTreeNode queryPlanTreeNode : queryPlanTreeNodeList) {
            if (queryPlanTreeNode.equals(collector.getFirstJoinNode())) {
                twoNode = true;
                continue; // 跳到第一个JOIN节点的后一个节点
            }
            if (twoNode) {
                if (preNode == null || (queryPlanTreeNode.getLeft() != null && queryPlanTreeNode.getLeft().equals(preNode))
                        || (queryPlanTreeNode.getRight() != null && queryPlanTreeNode.getRight().equals(preNode))) {
                    cypherQuery.append(generateIntermediateNode(queryPlanTreeNode, preNode, null, traversalFiltersHistory));
                    preNode = queryPlanTreeNode;
                }
            }
        }
        return cypherQuery.toString();
    }
}
