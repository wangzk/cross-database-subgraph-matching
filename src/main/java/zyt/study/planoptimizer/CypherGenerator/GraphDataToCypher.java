package zyt.study.planoptimizer.CypherGenerator;

import zyt.study.planoptimizer.POJO.*;
import zyt.study.planoptimizer.POJO.QueryGraphParser;

import java.io.IOException;
import java.util.Map;
import java.util.Set;

public class GraphDataToCypher {
    // 特定关键字集合，用于检查 filterCondition
    private static final Set<String> KEYWORDS = Set.of("message1", "person2", "person3");

    public static String generateCypherQuery(String filePath) throws IOException {
        QueryGraphParser QueryGraphParser = new QueryGraphParser();
        GraphData graphData = QueryGraphParser.GetQueryGraph(filePath);

        return generateCypherQuery(graphData);
    }

    // 生成点过滤部分cypher
    public static int generateVertexFiltersCypher(GraphData graphData, StringBuilder cypherQuery) {
        // StringBuilder cypherQuery = new StringBuilder();
        int filterIndex = 0;
        if (graphData.getVertexFilters() != null && !graphData.getVertexFilters().isEmpty()) {
            for (VertexAttributeFilter filter : graphData.getVertexFilters()) {
                if (shouldSkipFilter(filter, graphData)) {
                    continue;
                }
                if (filterIndex == 0) {
                    cypherQuery.append(" WHERE ");
                } else {
                    cypherQuery.append(" AND ");
                }
                cypherQuery.append(String.format("v%s.%s %s", filter.getVertex().getId(), filter.getAttributeName(), filter.getFilterCondition()));
                filterIndex++;
            }
        }
        return filterIndex;
    }

    // 检查是否应该跳过当前的过滤器
    public static boolean shouldSkipFilter(VertexAttributeFilter filter, GraphData graphData) {
        for (String keyword : KEYWORDS) {
            if (filter.getFilterCondition().contains(keyword) && !graphData.getVertices().containsKey(keyword)) {
                return true;
            }
        }
        return false;
    }

    // 生成边过滤部分cypher，以及最后一部分返回结果
    public static String generateEdgeAttributeFiltersCypher(GraphData graphData, int filterIndex) {
        StringBuilder cypherQuery = new StringBuilder();
        if (graphData.getEdgeFilters() != null && !graphData.getEdgeFilters().isEmpty()) {
            for (EdgeAttributeFilter filter : graphData.getEdgeFilters()) {
                if (filterIndex == 0) {
                    cypherQuery.append(" WHERE ");
                } else {
                    cypherQuery.append(" AND ");
                }
                cypherQuery.append(String.format("e%s.%s %s", filter.getEdge().getId(), filter.getAttributeName(), filter.getFilterCondition()));
                filterIndex++;
            }
        }
        // cypherQuery.append(" RETURN count(*) AS count");
        return cypherQuery.toString();
    }

    // 生成带有边的图的cypher查询的边匹配部分
    public static String generateEdgesCypher(GraphData graphData) {
        StringBuilder cypherQuery = new StringBuilder("MATCH ");
        int edgeIndex = 0;
        for (Map.Entry<String, Edge> entry : graphData.getEdges().entrySet()) {
            edgeIndex = QueryPlanToCypher.getEdgeIndex(cypherQuery, edgeIndex, entry);
        }
        return cypherQuery.toString();
    }

    public static String generateCypherQuery(GraphData graphData, Boolean isOnlyVertex) {
        if (isOnlyVertex) {
            StringBuilder cypherQuery = new StringBuilder("MATCH ");
            // 1. 处理点
            int vertexIndex = 0;
            for (Map.Entry<String, Vertex> entry : graphData.getVertices().entrySet()) {
                if (vertexIndex > 0) {
                    cypherQuery.append(", ");
                }
                Vertex vertex = entry.getValue();
                cypherQuery.append(String.format("(v%s: %s)", vertex.getId(), vertex.getLabel()));
                vertexIndex++;
            }
            // 2. 处理顶点属性过滤
            generateVertexFiltersCypher(graphData, cypherQuery);
            // 3. 返回查询结果
            cypherQuery.append(" RETURN count(*) AS count");

            return cypherQuery.toString();
        } else {
            StringBuilder cypherQuery = new StringBuilder(generateEdgesCypher(graphData));
            int filterIndex = generateVertexFiltersCypher(graphData, cypherQuery);
            cypherQuery.append(generateEdgeAttributeFiltersCypher(graphData, filterIndex));
            return cypherQuery + " RETURN count(*) AS count";
        }

    }

    public static String generateCypherQuery(GraphData graphData) {
        if (graphData.getEdges() != null && !graphData.getEdges().isEmpty()) {
            return generateCypherQuery(graphData, false);
        } else {
            return generateCypherQuery(graphData, true);
        }
    }

    public static String generateCypherQuery(VertexAttributeFilter vertexAttributeFilter) {
        GraphData graphData = new GraphData();
        graphData.getVertices().put(vertexAttributeFilter.getVertex().getId(), vertexAttributeFilter.getVertex());
        graphData.getVertexFilters().add(vertexAttributeFilter);
        // 返回查询语句
        return generateCypherQuery(graphData);
    }

    public static String generateCypherQuery(EdgeAttributeFilter edgeAttributeFilter) {
        GraphData graphData = new GraphData();
        graphData.getVertices().put(edgeAttributeFilter.getEdge().getStartVertex().getId(), edgeAttributeFilter.getEdge().getStartVertex());
        graphData.getVertices().put(edgeAttributeFilter.getEdge().getEndVertex().getId(), edgeAttributeFilter.getEdge().getEndVertex());
        graphData.getEdges().put(edgeAttributeFilter.getEdge().getId(), edgeAttributeFilter.getEdge());
        graphData.getEdgeFilters().add(edgeAttributeFilter);
        // 返回查询语句
        return generateCypherQuery(graphData);
    }
}
