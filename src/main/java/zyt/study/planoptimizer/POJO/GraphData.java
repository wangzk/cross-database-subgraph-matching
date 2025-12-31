package zyt.study.planoptimizer.POJO;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import zyt.study.planoptimizer.CypherGenerator.GraphDataToCypher;
import zyt.study.planoptimizer.estimateSubgraph.ManyToOneEdgeUtil;

import java.util.*;

@Getter
@Setter
@AllArgsConstructor
public class GraphData {
    private Map<String, Vertex> vertices;
    private Map<String, Edge> edges;
    private Set<VertexAttributeFilter> vertexFilters;
    private Set<EdgeAttributeFilter> edgeFilters;

    public GraphData() {
        this.vertices = new HashMap<>();
        this.edges = new HashMap<>();
        this.vertexFilters = new HashSet<>();
        this.edgeFilters = new HashSet<>();
    }

    public GraphData(GraphData other) {
        this.vertices = new HashMap<>();
        for (Map.Entry<String, Vertex> entry : other.vertices.entrySet()) {
            this.vertices.put(entry.getKey(), new Vertex(entry.getValue()));
        }
        this.edges = new HashMap<>();
        for (Map.Entry<String, Edge> entry : other.edges.entrySet()) {
            this.edges.put(entry.getKey(), new Edge(entry.getValue()));
        }
        this.vertexFilters = new HashSet<>();
        for (VertexAttributeFilter filter : other.vertexFilters) {
            this.vertexFilters.add(new VertexAttributeFilter(filter));
        }
        this.edgeFilters = new HashSet<>();
        for (EdgeAttributeFilter filter : other.edgeFilters) {
            this.edgeFilters.add(new EdgeAttributeFilter(filter));
        }
    }

    // 检查某个顶点是否有顶点过滤条件
    public boolean vertexFiltersContainsVertex(Vertex targetVertex) {
        if (this.vertexFilters == null || targetVertex == null) {
            return false;
        }
        return vertexFilters.stream().anyMatch(filter -> filter.getVertex().equals(targetVertex));
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        GraphData graphData = (GraphData) o;
        if (!Objects.equals(vertices, graphData.vertices)) return false;
        if (!Objects.equals(edges, graphData.edges)) return false;
        if (!Objects.equals(vertexFilters, graphData.vertexFilters)) return false;
        return Objects.equals(edgeFilters, graphData.edgeFilters);
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        // 遍历 vertices Map 并输出每个顶点
        for (Map.Entry<String, Vertex> entry : vertices.entrySet()) {
            sb.append("v").append(entry.getKey())
                    .append(" ").append(entry.getValue().getLabel())
                    .append("   ");
        }

        return sb.toString();
    }

    public int getNumberOfVertices() {
        return vertices.size();
    }

    @Override
    public int hashCode() {
        return Objects.hash(vertices, edges, vertexFilters, edgeFilters);
    }

    public void printGraph() {
        System.out.print("该图包含的顶点有" + this.vertices.size() + "个：");
        for (Vertex vertex : this.vertices.values()) {
            System.out.print("v" + vertex.getId() + "-" + vertex.getLabel() + " ");
        }
        System.out.println();
        System.out.println(GraphDataToCypher.generateCypherQuery(this));
    }

    // 获取所有连通且非空的诱导子图
    public List<GraphData> getAllInducedSubgraphs() {
        List<GraphData> inducedSubgraphs = new ArrayList<>();
        Set<Set<String>> allVertexSubsets = getAllVertexSubsets(new ArrayList<>(vertices.keySet()));

        for (Set<String> vertexSubset : allVertexSubsets) {
            if (!vertexSubset.isEmpty()) {
                GraphData subgraph = createInducedSubgraph(vertexSubset);
                if (isConnected(subgraph)) {
                    //filterAttributeConditions(subgraph);
                    inducedSubgraphs.add(subgraph);
                }
            }
        }
        inducedSubgraphs.sort((g1, g2) -> Integer.compare(g1.getVertices().size(), g2.getVertices().size()));
        return inducedSubgraphs;
    }

    // 获取所有顶点子集
    private Set<Set<String>> getAllVertexSubsets(List<String> vertices) {
        Set<Set<String>> subsets = new HashSet<>();
        int n = vertices.size();
        for (int i = 0; i < (1 << n); i++) {
            Set<String> subset = new HashSet<>();
            for (int j = 0; j < n; j++) {
                if ((i & (1 << j)) != 0) {
                    subset.add(vertices.get(j));
                }
            }
            subsets.add(subset);
        }
        return subsets;
    }

    // 创建诱导子图
    private GraphData createInducedSubgraph(Set<String> vertexSubset) {
        GraphData subgraph = new GraphData();
        subgraph.vertices = new HashMap<>();
        subgraph.edges = new HashMap<>();
        subgraph.vertexFilters = new HashSet<>();
        subgraph.edgeFilters = new HashSet<>();

        // 添加顶点
        for (String vertexId : vertexSubset) {
            subgraph.vertices.put(vertexId, vertices.get(vertexId));
        }

        // 添加边
        for (Edge edge : edges.values()) {
            if (vertexSubset.contains(edge.getStartVertex().getId()) && vertexSubset.contains(edge.getEndVertex().getId())) {
                subgraph.edges.put(edge.getId(), edge);
            }
        }

        // 保留子图中的过滤条件
        if (vertexFilters != null) {
            for (VertexAttributeFilter filter : vertexFilters) {
                if (subgraph.vertices.containsKey(filter.getVertex().getId())) {
                    subgraph.vertexFilters.add(filter);
                }
            }
        }
        if (edgeFilters != null) {
            for (EdgeAttributeFilter filter : edgeFilters) {
                if (subgraph.edges.containsKey(filter.getEdge().getId())) {
                    subgraph.edgeFilters.add(filter);
                }
            }
        }

        return subgraph;
    }

    // 检查子图是否连通
    private boolean isConnected(GraphData subgraph) {
        if (subgraph.vertices.isEmpty()) {
            return false;
        }

        Set<String> visited = new HashSet<>();
        Queue<String> queue = new LinkedList<>();
        String startVertex = subgraph.vertices.keySet().iterator().next();
        queue.add(startVertex);
        visited.add(startVertex);

        while (!queue.isEmpty()) {
            String vertexId = queue.poll();
            for (Edge edge : subgraph.edges.values()) {
                if (edge.getStartVertex().getId().equals(vertexId) && visited.add(edge.getEndVertex().getId())) {
                    queue.add(edge.getEndVertex().getId());
                }
                if (edge.getEndVertex().getId().equals(vertexId) && visited.add(edge.getStartVertex().getId())) {
                    queue.add(edge.getStartVertex().getId());
                }
            }
        }

        return visited.size() == subgraph.vertices.size();
    }

    //判断连通图是否存在环路
    public boolean hasCycleBFS() {
        return vertices.size() <= edges.size();
    }

    // 获得所有邻接边
    private Set<Edge> getAdjacentEdges(String vertexId) {
        Set<Edge> adjacentEdges = new HashSet<>();
        for (Edge edge : edges.values()) {
            if (edge.getStartVertex().getId().equals(vertexId) || edge.getEndVertex().getId().equals(vertexId)) {
                adjacentEdges.add(edge);
            }
        }
        return adjacentEdges;
    }

    // 折叠子图为一个新顶点
    public GraphData collapseSubgraph(GraphData subgraph, String newVertexId, Set<Vertex> joinVerteices) {
        if (newVertexId == null) return this;
        GraphData modifiedGraph = new GraphData();
        // 新的顶点，表示被折叠的子图，新顶点标签和id相同
        Vertex newVertex = new Vertex(newVertexId, newVertexId);
        modifiedGraph.vertices.put(newVertexId, newVertex);
        // 原始图中的剩余顶点和边
        for (Map.Entry<String, Edge> entry : this.edges.entrySet()) {
            String edgeId = entry.getKey();
            Edge edge = entry.getValue();

            // 处理不属于子图的边
            if (!subgraph.edges.containsKey(edgeId)) {
                // 如果边的两个端点中有一个在子图内，则替换为新顶点
                Vertex startVertex = edge.getStartVertex();
                Vertex endVertex = edge.getEndVertex();
                if (subgraph.vertices.containsKey(startVertex.getId())) {
                    Vertex startNewVertex = new Vertex(newVertexId, startVertex.getId());
                    joinVerteices.add(startVertex);
                    startVertex = new Vertex(newVertexId, newVertexId);
                    edge.setStartVertex(startNewVertex);
                }
                if (subgraph.vertices.containsKey(endVertex.getId())) {
                    Vertex endNewVertex = new Vertex(newVertexId, endVertex.getId());
                    joinVerteices.add(endVertex);
                    endVertex = new Vertex(newVertexId, newVertexId);
                    edge.setEndVertex(endNewVertex);
                }

                // 保留替换后的边、顶点
                modifiedGraph.edges.put(edgeId, edge);
                modifiedGraph.vertices.put(startVertex.getId(), startVertex);
                modifiedGraph.vertices.put(endVertex.getId(), endVertex);
            }
        }

        // 仅保留新图中存在的顶点和边过滤条件
        if (this.vertexFilters != null) {
            for (VertexAttributeFilter filter : this.vertexFilters) {
                if (modifiedGraph.vertices.containsKey(filter.getVertex().getId())) {
                    modifiedGraph.vertexFilters.add(filter);
                }
            }
        }
        if (this.edgeFilters != null) {
            for (EdgeAttributeFilter filter : this.edgeFilters) {
                if (modifiedGraph.edges.containsKey(filter.getEdge().getId())) {
                    modifiedGraph.edgeFilters.add(filter);
                }
            }
        }
        //modifiedGraph.printGraph();
        return modifiedGraph;
    }

    // 移除某个子图获得一条边
    public Edge removeOneSubgraph(GraphData subgraph) {
        for (Edge edge : this.edges.values()) {
            if (!subgraph.edges.containsKey(edge.getId())) return edge;
        }
        return null;
    }

    // 移除某个边获得一个子图
    public GraphData removeOneEdge(Edge edgeToRemove) {
        Map<String, Vertex> newVertices = new HashMap<>();
        Map<String, Edge> newEdges = new HashMap<>();
        Set<VertexAttributeFilter> newVertexFilters = new HashSet<>(this.vertexFilters);
        Set<EdgeAttributeFilter> newEdgeFilters = new HashSet<>(this.edgeFilters);
        for (Edge edge : this.edges.values()) {
            if (edge.equals(edgeToRemove)) continue;
            newEdges.put(edge.getId(), edge);
            newVertices.put(edge.getStartVertex().getId(), edge.getStartVertex());
            newVertices.put(edge.getEndVertex().getId(), edge.getEndVertex());
        }
        for (VertexAttributeFilter filter : newVertexFilters) {
            if (!newVertices.containsKey(filter.getVertex().getId())) return null;
        }
        for (EdgeAttributeFilter filter : newEdgeFilters) {
            if (!newEdges.containsKey(filter.getEdge().getId())) return null;
        }
        // 返回新的子图
        return new GraphData(newVertices, newEdges, newVertexFilters, newEdgeFilters);
    }

    // 求两个子图的交集（不连通图）
    public GraphData getIntersection(GraphData anthorGraph) {
        GraphData intersectionGraph = new GraphData();
        // 初始化交集图的顶点、边和过滤条件集
        Map<String, Vertex> intersectionVertices = new HashMap<>();
        Map<String, Edge> intersectionEdges = new HashMap<>();

        // 计算顶点的交集
        for (Map.Entry<String, Vertex> entry : anthorGraph.vertices.entrySet()) {
            String vertexId = entry.getKey();
            Vertex vertex = entry.getValue();
            if (this.vertices.containsKey(vertexId)) {
                intersectionVertices.put(vertexId, vertex);
            }
        }
        // 计算边的交集
        for (Map.Entry<String, Edge> entry : anthorGraph.edges.entrySet()) {
            String edgeId = entry.getKey();
            Edge edge = entry.getValue();
            if (this.edges.containsKey(edgeId)) {
                intersectionEdges.put(edgeId, edge);
            }
        }

        // 将计算出的顶点、边及过滤条件添加到交集图
        intersectionGraph.vertices = intersectionVertices;
        intersectionGraph.edges = intersectionEdges;
        if (anthorGraph.getVertexFilters() != null) {
            for (VertexAttributeFilter filter : anthorGraph.getVertexFilters()) {
                if (intersectionGraph.vertices.containsKey(filter.getVertex().getId())) {
                    intersectionGraph.vertexFilters.add(filter);
                }
            }
        }
        if (anthorGraph.getEdgeFilters() != null) {
            for (EdgeAttributeFilter filter : anthorGraph.getEdgeFilters()) {
                if (intersectionGraph.edges.containsKey(filter.getEdge().getId())) {
                    intersectionGraph.edgeFilters.add(filter);
                }
            }
        }

        return intersectionGraph;
    }

    // 把一个不连通的图拆分成多个连通子图
    public List<GraphData> splitIntoConnectedComponents() {
        List<GraphData> connectedComponents = new ArrayList<>();
        Set<String> visited = new HashSet<>();
        for (String vertexId : vertices.keySet()) {
            if (!visited.contains(vertexId)) {
                GraphData subgraph = new GraphData();
                exploreConnectedComponent(vertexId, visited, subgraph);
                if (vertexFilters != null) {
                    for (VertexAttributeFilter filter : vertexFilters) {
                        if (subgraph.vertices.containsKey(filter.getVertex().getId())) {
                            subgraph.vertexFilters.add(filter);
                        }
                    }
                }
                if (edgeFilters != null) {
                    for (EdgeAttributeFilter filter : edgeFilters) {
                        if (subgraph.edges.containsKey(filter.getEdge().getId())) {
                            subgraph.edgeFilters.add(filter);
                        }
                    }
                }
                connectedComponents.add(subgraph);
            }
        }
        return connectedComponents;
    }

    // 求两个子图的交集（多个连通图）
    public List<GraphData> getIntersection(GraphData anthorGraph, boolean isList) {
        GraphData intersectionGraph = getIntersection(anthorGraph);
        return intersectionGraph.splitIntoConnectedComponents();
    }

    // 深度优先搜索 (DFS) 遍历连通组件
    private void exploreConnectedComponent(String vertexId, Set<String> visited, GraphData subgraph) {
        Stack<String> stack = new Stack<>();
        stack.push(vertexId);
        while (!stack.isEmpty()) {
            String currentVertexId = stack.pop();
            if (!visited.contains(currentVertexId)) {
                visited.add(currentVertexId);
                // 添加顶点到子图
                Vertex vertex = vertices.get(currentVertexId);
                subgraph.vertices.put(currentVertexId, vertex);
                // 添加相关边到子图
                for (Edge edge : edges.values()) {
                    if (edge.getStartVertex().getId().equals(currentVertexId) ||
                            edge.getEndVertex().getId().equals(currentVertexId)) {
                        String neighborId = edge.getStartVertex().getId().equals(currentVertexId)
                                ? edge.getEndVertex().getId()
                                : edge.getStartVertex().getId();
                        if (!visited.contains(neighborId)) {
                            stack.push(neighborId);
                        }
                        // 添加边和连接的顶点到子图
                        subgraph.edges.put(edge.getId(), edge);
                        subgraph.vertices.putIfAbsent(neighborId, vertices.get(neighborId));
                    }
                }
            }
        }
    }

    // 从一个顶点分割图
    public List<GraphData> splitGraph(Vertex splitVertex) {
        List<GraphData> subgraphs = new ArrayList<>();
        //System.out.println("开始分割顶点v" + splitVertex.getId() + "，该顶点标签为：" + splitVertex.getLabel());
        // 获取连接到分割点的边
        Set<Edge> edgesConnected = new HashSet<>();
        for (Edge edge : edges.values()) {
            if (edge.getStartVertex().equals(splitVertex) || edge.getEndVertex().equals(splitVertex)) {
                edgesConnected.add(edge);
            }
        }
        //System.out.println("已获取与分割顶点v" + splitVertex.getId() + "相连的边");
        // 基于每个连接边创建子图
        Set<Edge> visitedEdges = new HashSet<>();
        Set<Vertex> visitedVertex = new HashSet<>();
        for (Edge edge : edgesConnected) {
            if (!visitedEdges.contains(edge)) {
                GraphData subgraph = new GraphData();
                // 增加分割边的2个顶点和边
                subgraph.vertices.put(edge.getStartVertex().getId(), edge.getStartVertex());
                subgraph.vertices.put(edge.getEndVertex().getId(), edge.getEndVertex());
                subgraph.edges.put(edge.getId(), edge);

                Queue<Edge> queue = new LinkedList<>();
                queue.add(edge);
                visitedEdges.add(edge); // 该边已经被访问
                visitedVertex.add(splitVertex); // 该顶点的邻接边已经被加入队列

                while (!queue.isEmpty()) {
                    Edge currentEdge = queue.poll();
                    Set<Edge> adjacentEdges;
                    // 增加现在访问的边的邻接边
                    if (!visitedVertex.contains(currentEdge.getStartVertex())) {
                        adjacentEdges = getAdjacentEdges(currentEdge.getStartVertex().getId());
                        visitedVertex.add(currentEdge.getStartVertex());
                    } else {
                        adjacentEdges = getAdjacentEdges(currentEdge.getEndVertex().getId());
                        visitedVertex.add(currentEdge.getEndVertex());
                    }
                    for (Edge adjacentEdge : adjacentEdges) {
                        // 如果该边没有被访问过，则把该边添加到子图里面并且入队
                        if (!visitedEdges.contains(adjacentEdge)) {
                            subgraph.vertices.put(adjacentEdge.getStartVertex().getId(), adjacentEdge.getStartVertex());
                            subgraph.edges.put(adjacentEdge.getId(), adjacentEdge);
                            subgraph.vertices.put(adjacentEdge.getEndVertex().getId(), adjacentEdge.getEndVertex());
                            visitedEdges.add(adjacentEdge);
                            queue.add(adjacentEdge);
                        }
                    }
                }

                for (VertexAttributeFilter filter : vertexFilters) {
                    if (subgraph.vertices.containsKey(filter.getVertex().getId())) {
                        subgraph.getVertexFilters().add(filter);
                    }
                }
                for (EdgeAttributeFilter filter : edgeFilters) {
                    if (subgraph.edges.containsKey(filter.getEdge().getId())) {
                        subgraph.getEdgeFilters().add(filter);
                    }
                }
                subgraphs.add(subgraph);
            }
        }
        //System.out.println("已获取分割顶点v" + splitVertex.getId() + "分割出来的子图集合");
        //System.out.println("分割顶点v" + splitVertex.getId() + "，该顶点标签为：" + splitVertex.getLabel() + " 分割出来的子图数" + subgraphs.size());
        //for (GraphData subgraph : subgraphs) {
        //    subgraph.printGraph();
        //}
        //System.out.println("------------------------------------");
        return subgraphs;
    }

    // 获取所有子图
    public List<GraphData> getAllSubgraphs() {
        List<GraphData> allSubgraphs = new ArrayList<>();
        Set<Set<String>> allVertexSubsets = getAllVertexSubsets(new ArrayList<>(vertices.keySet()));

        for (Set<String> vertexSubset : allVertexSubsets) {
            if (!vertexSubset.isEmpty()) {
                List<Edge> allEdges = new ArrayList<>();
                for (Edge edge : this.edges.values()) {
                    if (vertexSubset.contains(edge.getStartVertex().getId()) && vertexSubset.contains(edge.getEndVertex().getId())) {
                        allEdges.add(edge);
                    }
                }
                Set<Set<Edge>> allEdgeSubsets = getAllEdgeSubsets(allEdges);
                for (Set<Edge> edgeSubset : allEdgeSubsets) {
                    if (edgeSubset.size() < vertexSubset.size() - 1) {
                        continue;
                    }
                    GraphData subgraph = createSubgraph(vertexSubset, edgeSubset);
                    if (isConnected(subgraph)) {
                        // 过滤子图中的属性条件
                        allSubgraphs.add(subgraph);
                    }
                }
            }
        }
        allSubgraphs.sort(Comparator.comparingInt((GraphData g) -> g.getVertices().size())
                .thenComparingInt(g -> g.getEdges().size()));
        return allSubgraphs;
    }

    // 获取所有边的子集
    private Set<Set<Edge>> getAllEdgeSubsets(List<Edge> edges) {
        Set<Set<Edge>> subsets = new HashSet<>();
        int n = edges.size();
        for (int i = 0; i < (1 << n); i++) {
            Set<Edge> subset = new HashSet<>();
            for (int j = 0; j < n; j++) {
                if ((i & (1 << j)) != 0) {
                    subset.add(edges.get(j));
                }
            }
            subsets.add(subset);
        }
        return subsets;
    }

    // 创建非诱导子图
    private GraphData createSubgraph(Set<String> vertexSubset, Set<Edge> edgeSubset) {
        GraphData subgraph = new GraphData();
        subgraph.vertices = new HashMap<>();
        subgraph.edges = new HashMap<>();
        subgraph.vertexFilters = new HashSet<>();
        subgraph.edgeFilters = new HashSet<>();

        // 添加顶点
        for (String vertexId : vertexSubset) {
            if (vertices.containsKey(vertexId)) {
                subgraph.vertices.put(vertexId, vertices.get(vertexId));
            }
        }

        // 添加边
        for (Edge edge : edgeSubset) {
            if (vertexSubset.contains(edge.getStartVertex().getId()) && vertexSubset.contains(edge.getEndVertex().getId())) {
                subgraph.edges.put(edge.getId(), edge);
            }
        }

        // 保留子图中的顶点和边的过滤条件
        if (vertexFilters != null) {
            for (VertexAttributeFilter filter : vertexFilters) {
                if (subgraph.vertices.containsKey(filter.getVertex().getId())) {
                    subgraph.vertexFilters.add(filter);
                }
            }
        }
        if (edgeFilters != null) {
            for (EdgeAttributeFilter filter : edgeFilters) {
                if (subgraph.edges.containsKey(filter.getEdge().getId())) {
                    subgraph.edgeFilters.add(filter);
                }
            }
        }

        return subgraph;
    }

    // 计算度数为1的顶点
    public Set<Vertex> getVerticesWithDegreeOne() {
        Map<String, Integer> degreeMap = new HashMap<>();

        for (Edge edge : edges.values()) {
            String startVertexId = edge.getStartVertex().getId();
            String endVertexId = edge.getEndVertex().getId();
            degreeMap.put(startVertexId, degreeMap.getOrDefault(startVertexId, 0) + 1);
            degreeMap.put(endVertexId, degreeMap.getOrDefault(endVertexId, 0) + 1);
        }

        Set<Vertex> degreeOneVertices = new HashSet<>();
        for (Map.Entry<String, Integer> entry : degreeMap.entrySet()) {
            if (entry.getValue() == 1) {
                Vertex vertex = vertices.get(entry.getKey());
                if (vertex != null) {
                    degreeOneVertices.add(vertex);
                }
            }
        }

        return degreeOneVertices;
    }

    public Set<GraphData> getManyToOneExpandSubgraph() {
        Set<GraphData> manyToOneExpandSubgraph = new HashSet<>();
        GraphData newSubgraph = new GraphData();
        for (Edge edge : edges.values()) {
            if ((this.getVerticesWithDegreeOne().contains(edge.getStartVertex())
                    && ManyToOneEdgeUtil.isManyToOneEdge(edge.getEndVertex().getLabel(), edge.getLabel()))
                    || (this.getVerticesWithDegreeOne().contains(edge.getEndVertex())
                    && ManyToOneEdgeUtil.isManyToOneEdge(edge.getStartVertex().getLabel(), edge.getLabel()))) {
                newSubgraph = this.removeOneEdge(edge);
                if (newSubgraph != null) {
                    if (countCycles() == newSubgraph.countCycles()) {
                        manyToOneExpandSubgraph.add(this.removeOneEdge(edge));
                    }
                }
            }
        }
        return manyToOneExpandSubgraph;
    }

    // 计算带环图尾巴上的边
    public Set<Edge> getEdgesOutCycle() {
        Set<Edge> edgesOutCycle = new HashSet<>();
        Map<String, Integer> degreeMap = new HashMap<>();
        for (Edge edge : edges.values()) {
            String startVertexId = edge.getStartVertex().getId();
            String endVertexId = edge.getEndVertex().getId();
            degreeMap.put(startVertexId, degreeMap.getOrDefault(startVertexId, 0) + 1);
            degreeMap.put(endVertexId, degreeMap.getOrDefault(endVertexId, 0) + 1);
        }

        Set<Vertex> degreeOneVertices = new HashSet<>();
        Set<Vertex> crossVertices = new HashSet<>();
        for (Map.Entry<String, Integer> entry : degreeMap.entrySet()) {
            if (entry.getValue() == 1) {
                Vertex vertex = vertices.get(entry.getKey());
                if (vertex != null) {
                    degreeOneVertices.add(vertex);
                }
            } else if (entry.getValue() >= 3) {
                Vertex vertex = vertices.get(entry.getKey());
                if (vertex != null) {
                    crossVertices.add(vertex);
                }
            }
        }

        for (Vertex vertex : degreeOneVertices) {
            collectEdgesOutCycle(vertex, edgesOutCycle, crossVertices, new HashSet<>());
        }

        return edgesOutCycle;
    }

    // 递归收集尾巴上的边
    private void collectEdgesOutCycle(Vertex vertex, Set<Edge> edgesOutCycle, Set<Vertex> crossVertices, Set<Vertex> visited) {
        visited.add(vertex);
        for (Edge edge : getConnectedEdges(vertex)) {
            Vertex nextVertex = (edge.getStartVertex().equals(vertex)) ? edge.getEndVertex() : edge.getStartVertex();
            if (!visited.contains(nextVertex)) {
                // 将该边添加到尾巴边集中
                edgesOutCycle.add(edge);
                // 如果是交叉顶点，停止递归；否则继续递归
                if (!crossVertices.contains(nextVertex)) {
                    collectEdgesOutCycle(nextVertex, edgesOutCycle, crossVertices, visited);
                }
            }
        }
    }

    // 辅助方法：获取与指定顶点相连的所有边
    private List<Edge> getConnectedEdges(Vertex vertex) {
        List<Edge> connectedEdges = new ArrayList<>();
        for (Edge edge : edges.values()) {
            if (edge.getStartVertex().equals(vertex) || edge.getEndVertex().equals(vertex)) {
                connectedEdges.add(edge);
            }
        }
        return connectedEdges;
    }

    // 判断两个图是否有相同的边
    public boolean hasCommonEdge(GraphData otherGraph) {
        for (Edge edge : edges.values()) {
            if (otherGraph.edges.containsKey(edge.getId())) {
                return true;
            }
        }
        return false;
    }

    // 统计环的数量
    public int countCycles() {
        return edges.size() + 1 - vertices.size();
    }
}