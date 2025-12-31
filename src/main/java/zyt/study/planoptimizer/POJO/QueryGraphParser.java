package zyt.study.planoptimizer.POJO;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class QueryGraphParser {

    private GraphData graphData;

    public GraphData GetQueryGraph(String filePath) throws IOException {
        BufferedReader reader = new BufferedReader(new FileReader(filePath));
        String line = reader.readLine();

        // Read N, M, C1, C2
        String[] header = line.split(" ");
        int N = Integer.parseInt(header[0]);
        int M = Integer.parseInt(header[1]);
        int C1 = Integer.parseInt(header[2]);
        int C2 = Integer.parseInt(header[3]);

        Map<String, Vertex> vertices = new HashMap<>();
        Map<String, Edge> edges = new HashMap<>();
        Set<VertexAttributeFilter> vertexFilters = new HashSet<>();
        Set<EdgeAttributeFilter> edgeFilters = new HashSet<>();

        // 读取 Vertices
        for (int i = 0; i < N; i++) {
            line = reader.readLine();
            String[] vertexInfo = line.split(" ");
            // 将顶点存入Map中
            vertices.put(vertexInfo[0], new Vertex(vertexInfo[0], vertexInfo[1]));
        }

        // 读取 Edges
        for (int i = 0; i < M; i++) {
            line = reader.readLine();
            String[] edgeInfo = line.split(" ");
            Edge edge = new Edge(edgeInfo[0], vertices.get(edgeInfo[1]),
                    vertices.get(edgeInfo[2]), edgeInfo[3]);
            edges.put(edgeInfo[0], edge);
        }

        // 读取顶点过滤条件
        for (int i = 0; i < C1; i++) {
            line = reader.readLine();
            String[] filterInfo = line.split(" ");
            VertexAttributeFilter vertexAttributeFilter = new
                    VertexAttributeFilter(vertices.get(filterInfo[0]), filterInfo[1], filterInfo[2]);
            vertexFilters.add(vertexAttributeFilter);
            vertices.get(filterInfo[0]).setVertexAttributeFilter(vertexAttributeFilter);
        }

        // 读取边过滤条件
        for (int i = 0; i < C2; i++) {
            line = reader.readLine();
            String[] filterInfo = line.split(" ");
            EdgeAttributeFilter edgeAttributeFilter = new
                    EdgeAttributeFilter(edges.get(filterInfo[0]), filterInfo[1], filterInfo[2]);
            edgeFilters.add(edgeAttributeFilter);
            edges.get(filterInfo[0]).setEdgeAttributeFilter(edgeAttributeFilter);
        }

        reader.close();

        graphData = new GraphData(vertices, edges, vertexFilters, edgeFilters);
        return graphData;
    }
}
