package zyt.study.planoptimizer.estimateSubgraph;

import lombok.Data;
import zyt.study.planoptimizer.CypherGenerator.Neo4jQueryService;
import zyt.study.planoptimizer.HierarchicalCache.HierarchicalCacheReader;
import zyt.study.planoptimizer.HierarchicalCache.Level3;
import zyt.study.planoptimizer.POJO.Edge;
import zyt.study.planoptimizer.POJO.GraphData;
import zyt.study.planoptimizer.POJO.Vertex;
import zyt.study.planoptimizer.POJO.VertexAttributeFilter;

import java.io.IOException;
import java.util.*;

import static zyt.study.planoptimizer.CypherGenerator.GraphDataToCypher.generateCypherQuery;

@Data
public class GraphEstimator {
    public static Map<GraphData, Double> graphEstimatorMap = new HashMap<>();
    public static Map<String, Double> stringLevel1DataMap;
    public static Map<String, Double> stringLevel2DataMap;
    public static Map<Level3, Double> stringLevel3DataMap;
    public static Map<String, Double> sparseRatioMap;
    public static Neo4jQueryService neo4jQueryService;

    // 读取前三层文件
    public static void readGlogue(String uri, String level1Path, String level2Path, String level3Path, String sparseRatioPath) {
        try {
            neo4jQueryService = new Neo4jQueryService(uri);
            stringLevel1DataMap = HierarchicalCacheReader.readLevel1Map(level1Path);
            stringLevel2DataMap = HierarchicalCacheReader.readLevel2Map(level2Path);
            stringLevel3DataMap = HierarchicalCacheReader.readLevel3Map(level3Path);
            sparseRatioMap = HierarchicalCacheReader.readStirngMap(sparseRatioPath);
        } catch (IOException e) {
            throw new RuntimeException("没能成功获取Glogue\n", e);
        }
    }

    public static double estimateSubgraphNumber(GraphData graphData) throws IOException {
        /*System.out.println("**********正在估计如下子图***********");
        graphData.printGraph();
        System.out.println("**********************************");*/
        if (graphEstimatorMap != null) {
            if (graphEstimatorMap.get(graphData) != null) {
                return graphEstimatorMap.get(graphData);
            }
        }
        double estimateNumber;
        Set<GraphData> manyToOneExpandSubgraphs = graphData.getManyToOneExpandSubgraph();
        if (graphData.getNumberOfVertices() == 1) {
            if (graphData.getVertexFilters().isEmpty()) {
                estimateNumber = stringLevel1DataMap.get(graphData.getVertices().values().iterator().next().getLabel());
            } else {
                VertexAttributeFilter vertexAttributeFilter = graphData.getVertexFilters().iterator().next();
                if ((vertexAttributeFilter.getAttributeName().equals("id") || vertexAttributeFilter.getAttributeName().equals("name"))
                        && vertexAttributeFilter.getFilterCondition().charAt(0) == '=') {
                    estimateNumber = 1;
                } else {
                    double sparseNumber = neo4jQueryService.executeCypherQuery(generateCypherQuery(vertexAttributeFilter));
                    if (sparseNumber == 0) {
                        estimateNumber = sparseRatioMap.get(vertexAttributeFilter.getVertex().getLabel()) / 2;
                    } else {
                        estimateNumber = sparseNumber * sparseRatioMap.get(vertexAttributeFilter.getVertex().getLabel());
                    }
                }
            }
        } else if (graphData.getNumberOfVertices() == 2) {
            Edge edge = graphData.getEdges().values().iterator().next();
            if (graphData.getVertexFilters().isEmpty() && graphData.getEdgeFilters().isEmpty()) {
                estimateNumber = stringLevel2DataMap.get(edge.getLabel());
            } else {
                double sparseNumber = neo4jQueryService.executeCypherQuery(generateCypherQuery(graphData));
                if (sparseNumber == 0) {
                    estimateNumber = sparseRatioMap.get(edge.getLabel()) / 2;
                } else {
                    estimateNumber = sparseNumber * sparseRatioMap.get(edge.getLabel());
                }
            }
        } else if (manyToOneExpandSubgraphs != null && !manyToOneExpandSubgraphs.isEmpty()) {
            double tmpEstimateNumber = 0;
            for (GraphData manyToOneExpandSubgraph : manyToOneExpandSubgraphs) {
                tmpEstimateNumber += estimateSubgraphNumber(manyToOneExpandSubgraph);
            }
            estimateNumber = tmpEstimateNumber / manyToOneExpandSubgraphs.size();
        } else if (graphData.getNumberOfVertices() == 3 && !graphData.hasCycleBFS()) { // 点数为3
            if (graphData.getVertexFilters().isEmpty() && graphData.getEdgeFilters().isEmpty()) {
                if (!stringLevel3DataMap.containsKey(makeLevel3(graphData))) {
                    graphData.printGraph();
                    System.out.println(stringLevel3DataMap.toString());
                }
                estimateNumber = stringLevel3DataMap.get(makeLevel3(graphData));
            } else {
                double sparseNumber = neo4jQueryService.executeCypherQuery(generateCypherQuery(graphData));
                List<Edge> edges = new ArrayList<>(graphData.getEdges().values());
                Edge edge1 = edges.get(0); // 获取第一条边
                Edge edge2 = edges.get(1); // 获取第二条边
                if (sparseNumber == 0) {
                    estimateNumber = splitThenEstimate(graphData);
                } else {
                    estimateNumber = sparseNumber * sparseRatioMap.get(edge1.getLabel()) * sparseRatioMap.get(edge2.getLabel());
                }
            }
        } else { // 此时所有点数少于该图的点全都算完了
            estimateNumber = splitThenEstimate(graphData);
        }
        /*System.out.println("------------下列子图的估计结果数为：" + String.format("%.2f", estimateNumber)
                + "-----------------");
        graphData.printGraph();*/
        graphEstimatorMap.put(graphData, estimateNumber);
        return estimateNumber;
    }

    // 拆分图进行估计
    public static Double splitThenEstimate(GraphData graphData) throws IOException {
        List<GraphData> allSubgraphs = graphData.getAllSubgraphs();
        double sum = 0, num = 0, estimateNumber;
        for (int i = graphData.getNumberOfVertices(); i < allSubgraphs.size() - 1; i++) {
            GraphData inducedSubgraph1 = allSubgraphs.get(i);
            for (int j = i + 1; j < allSubgraphs.size() - 1; j++) {
                GraphData inducedSubgraph2 = allSubgraphs.get(j);
                Set<String> uniqueVertices = new HashSet<>(inducedSubgraph1.getVertices().keySet());
                Set<String> uniqueEdges = new HashSet<>(inducedSubgraph1.getEdges().keySet());
                uniqueVertices.addAll(inducedSubgraph2.getVertices().keySet());
                uniqueEdges.addAll(inducedSubgraph2.getEdges().keySet());
                if (uniqueVertices.size() < graphData.getNumberOfVertices() || uniqueEdges.size() < graphData.getEdges().size() ||
                        ((inducedSubgraph1.getNumberOfVertices() + inducedSubgraph2.getNumberOfVertices()) < (graphData.getNumberOfVertices() + 1))) {
                    continue; // 如果两个图不能合成完整图
                }
                GraphData intersection = inducedSubgraph1.getIntersection(inducedSubgraph2); // 获得相交图
                Set<Vertex> oneDegreeVertices = graphData.getVerticesWithDegreeOne();
                boolean flag = false;
                for (Vertex vertex : intersection.getVertices().values()) {
                    if (oneDegreeVertices.contains(vertex)) {
                        flag = true;
                        break;
                    }
                }
                if (inducedSubgraph1.equals(intersection) || inducedSubgraph2.equals(intersection) || flag) continue;
                if (graphData.hasCycleBFS()) {
                    Set<Edge> edgesOutCycle = graphData.getEdgesOutCycle();
                    for (Edge edge : intersection.getEdges().values()) {
                        if (edgesOutCycle.contains(edge)) {
                            flag = true;
                            break;
                        }
                    }
                }
                if (flag) continue;
                List<GraphData> intersections = intersection.splitIntoConnectedComponents();
                double intersectionNumber = 1;
                if (intersections.size() > 2) continue;
                for (GraphData intersection1 : intersections) {
                    if (intersection1.getEdges().size() >= 3) {
                        flag = true;
                        break;
                    }
                    intersectionNumber *= estimateSubgraphNumber(intersection1);
                }
                if (flag) continue;
                double oneNum = estimateSubgraphNumber(inducedSubgraph1), twoNum = estimateSubgraphNumber(inducedSubgraph2);
                double tmpEstimateNum = oneNum * twoNum / intersectionNumber;
                sum = sum + tmpEstimateNum;
                num++;
                /*System.out.println("******************");
                graphData.printGraph();
                System.out.println("----------连接图如下---------");
                intersection.printGraph();
                inducedSubgraph1.printGraph();
                inducedSubgraph2.printGraph();
                System.out.println("----------估计结果数为" + String.format("%.2f", oneNum) + "*" + String.format("%.2f", twoNum) + "/" +
                        String.format("%.2f", intersectionNumber) + "=" + String.format("%.2f", tmpEstimateNum) + "-----------");*/
            }
        }
        estimateNumber = sum / num;
        return estimateNumber;
    }

    // 根据两条边构造level3
    public static Level3 makeLevel3(GraphData graphData) {
        Level3 level3 = new Level3();
        List<Edge> edgesList = new ArrayList<>(graphData.getEdges().values());
        Edge edge1 = edgesList.get(0);
        Edge edge2 = edgesList.get(1);
        if (edge1.getStartVertex().equals(edge2.getStartVertex())) {
            level3.setStartVertexLabel(edge1.getEndVertex().getLabel());
            level3.setDirectionStartVertexLabel("in");
            level3.setELabelStartAndMid(edge1.getLabel());
            level3.setMidVertexLabel(edge1.getStartVertex().getLabel());
            level3.setDirectionEndVertexLabel("in");
            level3.setELabelEndAndMid(edge2.getLabel());
            level3.setEndVertexLabel(edge2.getEndVertex().getLabel());
        } else if (edge1.getEndVertex().equals(edge2.getEndVertex())) {
            level3.setStartVertexLabel(edge1.getStartVertex().getLabel());
            level3.setDirectionStartVertexLabel("out");
            level3.setELabelStartAndMid(edge1.getLabel());
            level3.setMidVertexLabel(edge1.getEndVertex().getLabel());
            level3.setDirectionEndVertexLabel("out");
            level3.setELabelEndAndMid(edge2.getLabel());
            level3.setEndVertexLabel(edge2.getStartVertex().getLabel());
        } else if (edge2.getStartVertex().equals(edge1.getEndVertex())) {
            level3.setStartVertexLabel(edge1.getStartVertex().getLabel());
            level3.setDirectionStartVertexLabel("out");
            level3.setELabelStartAndMid(edge1.getLabel());
            level3.setMidVertexLabel(edge1.getEndVertex().getLabel());
            level3.setDirectionEndVertexLabel("in");
            level3.setELabelEndAndMid(edge2.getLabel());
            level3.setEndVertexLabel(edge2.getEndVertex().getLabel());
        } else if (edge2.getEndVertex().equals(edge1.getStartVertex())) {
            level3.setStartVertexLabel(edge1.getEndVertex().getLabel());
            level3.setDirectionStartVertexLabel("in");
            level3.setELabelStartAndMid(edge1.getLabel());
            level3.setMidVertexLabel(edge1.getStartVertex().getLabel());
            level3.setDirectionEndVertexLabel("out");
            level3.setELabelEndAndMid(edge2.getLabel());
            level3.setEndVertexLabel(edge2.getStartVertex().getLabel());
        }
        //System.out.println(level3.toString());
        return level3;
    }
}
