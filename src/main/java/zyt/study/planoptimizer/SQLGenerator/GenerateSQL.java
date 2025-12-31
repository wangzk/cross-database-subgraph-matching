package zyt.study.planoptimizer.SQLGenerator;

import zyt.study.planoptimizer.CypherGenerator.TraversalFiltersHistory;
import zyt.study.planoptimizer.POJO.*;
import zyt.study.planoptimizer.QueryPlanOptimizer.PostgreSQLQueryPlanOptimizer;
import zyt.study.planoptimizer.QueryPlanOptimizer.QueryPlanTreeNode;
import zyt.study.planoptimizer.QueryPlanOptimizer.TreeNodeCollector;
import zyt.study.planoptimizer.estimateSubgraph.GraphEstimator;

import java.io.IOException;
import java.util.*;

import static zyt.study.planoptimizer.CypherGenerator.GraphDataToCypher.shouldSkipFilter;

public class GenerateSQL {
    // 生成原始查询语句
    public static String generateSQLQuery(GraphData graphData) throws IOException {
        StringBuilder SQLQuery = new StringBuilder("SELECT count(*) FROM ");
        int edgeSize = graphData.getEdges().size();
        // 1. 处理点
        int vertexIndex = 0;
        for (Map.Entry<String, Vertex> entry : graphData.getVertices().entrySet()) {
            vertexIndex++;
            if (vertexIndex == graphData.getVertices().size() && edgeSize == 0) {
                SQLQuery.append(entry.getValue().getLabel()).append(" v").append(entry.getKey()).append("\nWHERE ");
            } else {
                SQLQuery.append(entry.getValue().getLabel()).append(" v").append(entry.getKey()).append(", ");
            }
        }
        // 2. 处理边
        int edgeIndex = 0;
        for (Map.Entry<String, Edge> entry : graphData.getEdges().entrySet()) {
            edgeIndex++;
            if (edgeIndex == edgeSize) {
                SQLQuery.append(entry.getValue().sqlEdge()).append(" e").append(entry.getKey()).append("\nWHERE ");
            } else {
                SQLQuery.append(entry.getValue().sqlEdge()).append(" e").append(entry.getKey()).append(", ");
            }
        }
        for (Map.Entry<String, Edge> entry : graphData.getEdges().entrySet()) {
            Edge edge = entry.getValue();
            Vertex startVertex = edge.getStartVertex();
            Vertex endVertex = edge.getEndVertex();
            String startLabel = startVertex.getLabel();
            String endLabel = endVertex.getLabel();
            edgeIndex--;
            if (!Objects.equals(startLabel, endLabel)) {
                SQLQuery.append("e").append(entry.getKey()).append(".").append(startLabel).append("id=v").append(startVertex.getId()).append(".id and ");
                SQLQuery.append("e").append(entry.getKey()).append(".").append(endLabel).append("id=v").append(endVertex.getId()).append(".id ");
            } else {
                SQLQuery.append("e").append(entry.getKey()).append(".").append(startLabel).append("1id=v").append(startVertex.getId()).append(".id and ");
                SQLQuery.append("e").append(entry.getKey()).append(".").append(endLabel).append("2id=v").append(endVertex.getId()).append(".id ");
            }
            if (!graphData.getVertexFilters().isEmpty() || !graphData.getEdgeFilters().isEmpty()
                    || edgeIndex != 0) {
                SQLQuery.append("and ");
            }
        }
        // 3. 处理顶点属性过滤
        int vertexFiltersIndex = 0;
        int edgeFiltersIndex = 0;
        int edgeFiltersSize = graphData.getEdgeFilters().size();
        for (VertexAttributeFilter filter : graphData.getVertexFilters()) {
            vertexFiltersIndex++;
            String condition = filter.getFilterCondition().replace("[", "(").replace("]", ")");
            if (vertexFiltersIndex == graphData.getVertexFilters().size() && edgeFiltersSize == 0) {
                SQLQuery.append("v").append(filter.getVertex().getId()).append(".").append(filter.getAttributeName()).append(" ").append(condition);
            } else {
                SQLQuery.append("v").append(filter.getVertex().getId()).append(".").append(filter.getAttributeName()).append(" ").append(condition).append(" and ");
            }
        }

        // 4. 处理边属性过滤
        for (EdgeAttributeFilter filter : graphData.getEdgeFilters()) {
            edgeFiltersIndex++;
            if (edgeFiltersIndex == edgeFiltersSize) {
                SQLQuery.append("e").append(filter.getEdge().getId()).append(".").append(filter.getAttributeName()).append(filter.getFilterCondition());
            } else {
                SQLQuery.append("e").append(filter.getEdge().getId()).append(".").append(filter.getAttributeName()).append(filter.getFilterCondition()).append(" and ");
            }
        }
        List<Edge> edges = new ArrayList<>(graphData.getEdges().values());
        for (int i = 0; i < edges.size(); i++) {
            for (int j = i + 1; j < edges.size(); j++) {
                Edge edge1 = edges.get(i);
                Edge edge2 = edges.get(j);
                // 检查起点或终点相同、标签相同，并且 edgeAttributeFilter 为空
                if ((edge1.getLabel().equals(edge2.getLabel()))
                        && (edge1.getStartVertex().getLabel().equals(edge2.getStartVertex().getLabel())
                        || edge1.getEndVertex().getLabel().equals(edge2.getEndVertex().getLabel()))) {
                    // SQL前面肯定有 where 了
                    SQLQuery.append(" AND e").append(edge1.getId()).append("<>").append("e").append(edge2.getId());
                }
            }
        }
        SQLQuery.append(";");
        return SQLQuery.toString();
    }

    // 生成执行计划
    public static void generateExecutionPlan(GraphData graphData, double joinCost) throws IOException { // 生成执行计划
        PostgreSQLQueryPlanOptimizer postgreSQLQueryPlanOptimizer = new PostgreSQLQueryPlanOptimizer();
        postgreSQLQueryPlanOptimizer.PlanOptimizer(graphData, joinCost);
    }

    // 生成Leading优化查询语句，需要与原始查询语句拼接
    public static String generateLeadingSQLQuery(GraphData graphData) throws IOException {
        StringBuilder leadingSQLQuery = new StringBuilder();
        QueryPlanTreeNode root = PostgreSQLQueryPlanOptimizer.glogue.get(graphData); // 获取执行计划树的根节点
        TreeNodeCollector collector = new TreeNodeCollector(root);
        String leading = collector.collectNodes(root, new TraversalVertex());
        leadingSQLQuery.append("/*+ Leading(").append(leading).append(")*/\n");
        return leadingSQLQuery.toString();
    }

    // 生成With优化查询语句
    public static String generateWithSQLQuery(GraphData graphData) throws IOException {
        TraversalFiltersHistory traversalFiltersHistory = new TraversalFiltersHistory();
        TraversalVertex traversalVertex = new TraversalVertex();
        StringBuilder SQLQuery = new StringBuilder();
        QueryPlanTreeNode root = PostgreSQLQueryPlanOptimizer.glogue.get(graphData); // 获取执行计划树的根节点
        TreeNodeCollector collector = new TreeNodeCollector(root);
        List<QueryPlanTreeNode> queryPlanTreeNodeList = collector.getQueryPlanTreeNodeList();
        QueryPlanTreeNode preNode = collector.findLastNode(root);
        Map<QueryPlanTreeNode, Double> minEstimateNumFromAncestors = collector.getMinEstimateNumFromAncestors();
        int nodeIndex = 0;
        nodeIndex++;
        SQLQuery.append(generateIntermediateSQL(preNode, null, nodeIndex,
                traversalFiltersHistory, traversalVertex, minEstimateNumFromAncestors));
        traversalVertex.getVertices().add(preNode.getGraph().getVertices().values().iterator().next().getId());
        if (queryPlanTreeNodeList.size() > 1) SQLQuery.append("),\n");
        else SQLQuery.append(")\n");
        List<QueryPlanTreeNode> levelTreeNodeList = collector.getLevelTreeNodeList();
        for (int t = levelTreeNodeList.size() - 1; t >= 0; t--) {
            QueryPlanTreeNode queryPlanTreeNode = levelTreeNodeList.get(t);
            // 只要之前遍历节点的父节点
            if ((queryPlanTreeNode.getLeft() != null && queryPlanTreeNode.getLeft().equals(preNode))
                    || (queryPlanTreeNode.getRight() != null && queryPlanTreeNode.getRight().equals(preNode))) {
                nodeIndex++;
                SQLQuery.append(generateIntermediateSQL(queryPlanTreeNode, preNode,
                        nodeIndex, traversalFiltersHistory, traversalVertex, minEstimateNumFromAncestors));
                preNode = queryPlanTreeNode;
                if (queryPlanTreeNode != queryPlanTreeNodeList.get(queryPlanTreeNodeList.size() - 1)) {
                    SQLQuery.append("),\n");
                } else {  // 处理边不等语义问题
                    List<Edge> edges = new ArrayList<>(queryPlanTreeNode.getGraph().getEdges().values());
                    for (int i = 0; i < edges.size(); i++) {
                        for (int j = i + 1; j < edges.size(); j++) {
                            Edge edge1 = edges.get(i);
                            Edge edge2 = edges.get(j);
                            // 检查起点或终点相同、标签相同，并且 edgeAttributeFilter 为空
                            if ((edge1.getLabel().equals(edge2.getLabel()))
                                    && (edge1.getStartVertex().getLabel().equals(edge2.getStartVertex().getLabel())
                                    || edge1.getEndVertex().getLabel().equals(edge2.getEndVertex().getLabel()))) {
                                SQLQuery.append(" and e").append(edge1.getId()).append("<>").append("e").append(edge2.getId());
                            }
                        }
                    }
                    SQLQuery.append(")\n");
                }
            }
        }
        SQLQuery.append("SELECT count(*) FROM newV").append(nodeIndex).append(";\n");
        return SQLQuery.toString();
    }

    private static String generateIntermediateSQL(QueryPlanTreeNode queryPlanTreeNode, QueryPlanTreeNode preNode,
                                                  int nodeIndex, TraversalFiltersHistory traversalFiltersHistory,
                                                  TraversalVertex traversalVertex,
                                                  Map<QueryPlanTreeNode, Double> minEstimateNumFromAncestors) throws IOException {
        StringBuilder SQLQuery = new StringBuilder();
        Set<String> selectVertices = new HashSet<>();
        Set<String> fromVertices = new HashSet<>();
        double estimateNumGraph = GraphEstimator.estimateSubgraphNumber(queryPlanTreeNode.getGraph());
        double minEstimateNum = minEstimateNumFromAncestors.get(queryPlanTreeNode);
        if (preNode == null) {
            SQLQuery.append("WITH ");
        }
        SQLQuery.append("newV").append(nodeIndex).append(" AS (\nSELECT ");
        // 查找过的点存储id，查找过的边直接存储因为要不等
        int vertexIndex = 0;
        for (Vertex vertex : queryPlanTreeNode.getGraph().getVertices().values()) {
            if (vertex.getVertexAttributeFilter() == null && minEstimateNum < estimateNumGraph && !Objects.equals(vertex.getId(), "message1"))
                continue; // 跳过条件：1.没有属性过滤条件 2.应该在后面遍历(用边select)
            if (vertexIndex > 0) SQLQuery.append(", ");
            vertexIndex++;
            selectVertices.add(vertex.getId());
            if (preNode != null && preNode.getGraph().getVertices().containsKey(vertex.getId())) {
                if (vertex.getId().equals("message1") || vertex.getId().equals("message2")) {
                    SQLQuery.append("newV").append(nodeIndex - 1).append(".v").append(vertex.getId())
                            .append("creationDate AS v").append(vertex.getId()).append("creationDate, ");
                }
                SQLQuery.append("newV").append(nodeIndex - 1).append(".v").append(vertex.getId()).append("id AS v")
                        .append(vertex.getId()).append("id");
            } else {
                if (vertex.getId().equals("message1") || vertex.getId().equals("message2")) {// 除了特殊点，其它从边中获取
                    SQLQuery.append("v").append(vertex.getId()).append(".creationDate AS v")
                            .append(vertex.getId()).append("creationDate, ");
                }
                SQLQuery.append("v").append(vertex.getId()).append(".id AS v").append(vertex.getId()).append("id");
            }
        }
        // 在处理新的边时，如果点在preNode匹配过，那么用上一个建的新表的点key+id
        for (Edge edge : queryPlanTreeNode.getGraph().getEdges().values()) {
            String edgeId = edge.getId();
            String startVertex = edge.getStartVertex().getId();
            String endVertex = edge.getEndVertex().getId();
            if (!selectVertices.contains(startVertex)) { // 该点没有被 select
                if (vertexIndex > 0) SQLQuery.append(", ");
                vertexIndex++;
                selectVertices.add(startVertex);
                if (preNode != null && preNode.getGraph().getVertices().containsKey(startVertex)) {
                    SQLQuery.append("newV").append(nodeIndex - 1).append(".v").append(startVertex).append("id AS v")
                            .append(startVertex).append("id");
                    if (startVertex.equals("message1") || startVertex.equals("message2")) {
                        SQLQuery.append(", newV").append(nodeIndex - 1).append(".v").append(startVertex)
                                .append("creationDate AS v").append(startVertex).append("creationDate");
                    }
                } else {
                    SQLQuery.append("e").append(edgeId).append(".").append(edge.getStartVertex().getLabel());
                    if (Objects.equals(edge.getStartVertex().getLabel(), edge.getEndVertex().getLabel())) {
                        SQLQuery.append("1");
                    }
                    SQLQuery.append("id AS v").append(startVertex).append("id");
                }
            }
            if (!selectVertices.contains(endVertex)) { // 该点没有被 select
                if (vertexIndex > 0) SQLQuery.append(", ");
                vertexIndex++;
                selectVertices.add(endVertex);
                if (preNode != null && preNode.getGraph().getVertices().containsKey(endVertex)) {
                    SQLQuery.append("newV").append(nodeIndex - 1).append(".v").append(endVertex).append("id AS v")
                            .append(endVertex).append("id");
                    if (endVertex.equals("message1") || endVertex.equals("message2")) {
                        SQLQuery.append(", newV").append(nodeIndex - 1).append(".v").append(endVertex)
                                .append("creationDate AS v").append(endVertex).append("creationDate");
                    }
                } else {
                    SQLQuery.append("e").append(edgeId).append(".").append(edge.getEndVertex().getLabel());
                    if (Objects.equals(edge.getStartVertex().getLabel(), edge.getEndVertex().getLabel())) {
                        SQLQuery.append("2");
                    }
                    SQLQuery.append("id AS v").append(endVertex).append("id");
                }
            }
            SQLQuery.append(", ");
            if (preNode != null && preNode.getGraph().getEdges().containsKey(edgeId)) {
                SQLQuery.append("newV").append(nodeIndex - 1).append(".e").append(edgeId).append(" AS e").append(edgeId);
            } else {
                SQLQuery.append("e").append(edgeId);
            }
        }
        SQLQuery.append("\nFROM ");
        boolean isComma = false;
        if (nodeIndex > 1) {
            SQLQuery.append("newV").append(nodeIndex - 1);
            isComma = true;
        }
        for (Vertex vertex : queryPlanTreeNode.getGraph().getVertices().values()) { // From
            if ((vertex.getVertexAttributeFilter() == null && !Objects.equals(vertex.getId(), "person3")
                    && !Objects.equals(vertex.getId(), "message1")
                    && minEstimateNum < estimateNumGraph)
                    || traversalVertex.hasVertex(vertex.getId())) continue; // 延迟匹配顶点||已经匹配过顶点
            traversalVertex.getVertices().add(vertex.getId());
            fromVertices.add(vertex.getId());
            if (isComma) SQLQuery.append(", ");
            isComma = true;
            SQLQuery.append(vertex.getLabel()).append(" v").append(vertex.getId());
        }
        Set<Edge> nowEdges = new HashSet<>();
        for (Edge edge : queryPlanTreeNode.getGraph().getEdges().values()) {
            if (preNode != null && preNode.getGraph().getEdges().containsKey(edge.getId())) continue;
            if (isComma) SQLQuery.append(", ");
            isComma = true;
            SQLQuery.append(edge.sqlEdge()).append(" e").append(edge.getId());
            nowEdges.add(edge);
        }
        SQLQuery.append("\n");
        // 连接点表和边表，不通过点表连接边表
        boolean hasWhere = false;
        for (Edge edge : queryPlanTreeNode.getGraph().getEdges().values()) {
            if (preNode != null && preNode.getGraph().getEdges().containsKey(edge.getId())) continue;
            String startVertexId = null;
            if (preNode != null && preNode.getGraph().getVertices().containsKey(edge.getStartVertex().getId())) {
                startVertexId = "newV" + (nodeIndex - 1) + ".v" + edge.getStartVertex().getId() + "id ";
            } else if (traversalVertex.hasVertex(edge.getStartVertex().getId())) { // 如果点在这一步匹配才会通过边表相连，否则通过上一个newV相连
                startVertexId = "v" + edge.getStartVertex().getId() + ".id ";
                fromVertices.remove(edge.getStartVertex().getId());
            }
            String endVertexId = null;
            if (preNode != null && preNode.getGraph().getVertices().containsKey(edge.getEndVertex().getId())) {
                endVertexId = "newV" + (nodeIndex - 1) + ".v" + edge.getEndVertex().getId() + "id ";
            } else if (traversalVertex.hasVertex(edge.getEndVertex().getId())) {
                endVertexId = "v" + edge.getEndVertex().getId() + ".id ";
                fromVertices.remove(edge.getEndVertex().getId());
            }
            if (startVertexId == null && endVertexId == null) continue;
            if (!hasWhere) {
                SQLQuery.append("WHERE ");
                hasWhere = true;
            } else {
                SQLQuery.append(" and ");
            }
            appendEdgeConnect(edge, startVertexId, endVertexId, SQLQuery);
        }
        if (nodeIndex > 1) {
            for (String vertexId : fromVertices) {
                SQLQuery.append(" and v").append(vertexId).append(".id = newV").append(nodeIndex - 1).append(".v").append(vertexId).append("id");
            }
        }
        List<Edge> edgeList = new ArrayList<>(nowEdges);
        for (int i = 0; i < edgeList.size(); i++) {
            Edge edge1 = edgeList.get(i);
            for (int j = i + 1; j < edgeList.size(); j++) {
                Edge edge2 = edgeList.get(j);
                if (edge1.getStartVertex().equals(edge2.getStartVertex())) {
                    SQLQuery.append(" and e").append(edge1.getId()).append(".").append(edge1.getStartVertex().getLabel());
                    if (edge1.getStartVertex().getLabel().equals(edge1.getEndVertex().getLabel())) SQLQuery.append("1");
                    SQLQuery.append("id=e").append(edge2.getId()).append(".").append(edge2.getStartVertex().getLabel());
                    if (edge2.getStartVertex().getLabel().equals(edge2.getEndVertex().getLabel())) SQLQuery.append("1");
                    SQLQuery.append("id ");
                }
                if (edge1.getEndVertex().equals(edge2.getEndVertex())) {
                    SQLQuery.append(" and e").append(edge1.getId()).append(".").append(edge1.getEndVertex().getLabel());
                    if (edge1.getStartVertex().getLabel().equals(edge1.getEndVertex().getLabel())) SQLQuery.append("2");
                    SQLQuery.append("id=e").append(edge2.getId()).append(".").append(edge2.getEndVertex().getLabel());
                    if (edge2.getStartVertex().getLabel().equals(edge2.getEndVertex().getLabel())) SQLQuery.append("2");
                    SQLQuery.append("id ");
                }
                if (edge1.getStartVertex().equals(edge2.getEndVertex())) {
                    SQLQuery.append(" and e").append(edge1.getId()).append(".").append(edge1.getStartVertex().getLabel());
                    if (edge1.getStartVertex().getLabel().equals(edge1.getEndVertex().getLabel())) SQLQuery.append("1");
                    SQLQuery.append("id=e").append(edge2.getId()).append(".").append(edge2.getEndVertex().getLabel());
                    if (edge2.getStartVertex().getLabel().equals(edge2.getEndVertex().getLabel())) SQLQuery.append("2");
                    SQLQuery.append("id ");
                }
                if (edge1.getEndVertex().equals(edge2.getStartVertex())) {
                    SQLQuery.append(" and e").append(edge1.getId()).append(".").append(edge1.getEndVertex().getLabel());
                    if (edge1.getStartVertex().getLabel().equals(edge1.getEndVertex().getLabel())) SQLQuery.append("2");
                    SQLQuery.append("id=e").append(edge2.getId()).append(".").append(edge2.getStartVertex().getLabel());
                    if (edge2.getStartVertex().getLabel().equals(edge2.getEndVertex().getLabel())) SQLQuery.append("1");
                    SQLQuery.append("id ");
                }
            }
        }
        // 处理顶点和边属性过滤
        appendFilter(queryPlanTreeNode.getGraph(), traversalFiltersHistory, hasWhere, SQLQuery, preNode, nodeIndex);
        return SQLQuery.toString();
    }

    private static void appendFilter(GraphData nodeGraph, TraversalFiltersHistory traversalFiltersHistory,
                                     boolean hasWhere, StringBuilder SQLQuery, QueryPlanTreeNode preNode, int nodeIndex) {
        for (VertexAttributeFilter filter : nodeGraph.getVertexFilters()) {
            if (traversalFiltersHistory.getVisitedVertexAttributeFilters().contains(filter)) continue;
            if (shouldSkipFilter(filter, nodeGraph)) continue; // 联合顶点属性过滤，不包含联合顶点则跳过
            if (!hasWhere) {
                SQLQuery.append("WHERE ");
                hasWhere = true;
            } else {
                SQLQuery.append(" and ");
            }
            if (filter.getFilterCondition().contains("message1")) {
                if (preNode != null && preNode.getGraph().getVertices().containsKey(filter.getVertex().getId())) {
                    SQLQuery.append("newV").append(nodeIndex - 1).append(".v").append(filter.getVertex().getId())
                            .append(filter.getAttributeName());
                } else {
                    SQLQuery.append("v").append(filter.getVertex().getId()).append(".").append(filter.getAttributeName());
                }
                String condition = filter.getFilterCondition();
                if (preNode != null && preNode.getGraph().getVertices().containsKey("message1")) {
                    condition = condition.replace(".", "");
                }
                SQLQuery.append(condition);
            } else if (filter.getFilterCondition().contains("person2") || filter.getFilterCondition().contains("person3")) {
                if (preNode != null && preNode.getGraph().getVertices().containsKey(filter.getVertex().getId())) {
                    SQLQuery.append("newV").append(nodeIndex - 1).append(".v").append(filter.getVertex().getId()).append("id");
                } else {
                    SQLQuery.append("v").append(filter.getVertex().getId()).append(".id");
                }
                String condition = getCondition(preNode, nodeIndex, filter);
                SQLQuery.append(condition);
            } else {
                String condition = filter.getFilterCondition().replace("[", "(").replace("]", ")");
                SQLQuery.append("v").append(filter.getVertex().getId()).append(".").append(filter.getAttributeName()).append(" ").append(condition);
            }
            traversalFiltersHistory.getVisitedVertexAttributeFilters().add(filter);
        }
        for (EdgeAttributeFilter filter : nodeGraph.getEdgeFilters()) {
            if (traversalFiltersHistory.getVisitedEdgeAttributeFilters().contains(filter)) continue;
            if (!hasWhere) {
                SQLQuery.append("WHERE ");
                hasWhere = true;
            } else {
                SQLQuery.append(" and ");
            }
            SQLQuery.append("e").append(filter.getEdge().getId()).append(".").append(filter.getAttributeName()).append(filter.getFilterCondition());
            traversalFiltersHistory.getVisitedEdgeAttributeFilters().add(filter);
        }
    }

    private static String getCondition(QueryPlanTreeNode preNode, int nodeIndex, VertexAttributeFilter filter) {
        String condition = filter.getFilterCondition();
        if (preNode != null && preNode.getGraph().getVertices().containsKey("person2")) {
            condition = filter.getFilterCondition().replace("vperson2.id", "newV" + (nodeIndex - 1) + ".vperson2id");
        } else if (preNode != null && preNode.getGraph().getVertices().containsKey("person3")) {
            condition = filter.getFilterCondition().replace("vperson3.id", "newV" + (nodeIndex - 1) + ".vperson3id");
        }
        return condition;
    }

    public static void appendEdgeConnect(Edge edge, String startVertexId, String endVertexId, StringBuilder SQLQuery) {
        String startLabel = edge.getStartVertex().getLabel();
        String endLabel = edge.getEndVertex().getLabel();
        if (!Objects.equals(startLabel, endLabel)) {
            if (startVertexId != null) {
                SQLQuery.append("e").append(edge.getId()).append(".").append(startLabel).append("id=").append(startVertexId);
            }
            if (endVertexId != null) {
                if (startVertexId != null) SQLQuery.append("and ");
                SQLQuery.append("e").append(edge.getId()).append(".").append(endLabel).append("id=").append(endVertexId);
            }
        } else {
            if (startVertexId != null) {
                SQLQuery.append("e").append(edge.getId()).append(".").append(startLabel).append("1id=").append(startVertexId);
            }
            if (endVertexId != null) {
                if (startVertexId != null) SQLQuery.append("and ");
                SQLQuery.append("e").append(edge.getId()).append(".").append(endLabel).append("2id=").append(endVertexId);
            }
        }
    }
}
