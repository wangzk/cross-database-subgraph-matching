package zyt.study.planoptimizer.CypherGenerator;

import lombok.Data;
import zyt.study.planoptimizer.POJO.EdgeAttributeFilter;
import zyt.study.planoptimizer.POJO.VertexAttributeFilter;

import java.util.HashSet;
import java.util.Set;

@Data
public class TraversalFiltersHistory {

    // 用于存储访问过的顶点过滤条件
    private Set<VertexAttributeFilter> visitedVertexAttributeFilters;

    // 用于存储访问过的边过滤条件
    private Set<EdgeAttributeFilter> visitedEdgeAttributeFilters;

    // 构造函数，初始化集合
    public TraversalFiltersHistory() {
        this.visitedVertexAttributeFilters = new HashSet<>();
        this.visitedEdgeAttributeFilters = new HashSet<>();
    }
}