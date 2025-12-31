package zyt.study.planoptimizer.POJO;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.util.Objects;

@Getter
@Setter
@AllArgsConstructor
public class VertexAttributeFilter {
    private Vertex vertex;
    private String attributeName;
    private String filterCondition;

    public VertexAttributeFilter(VertexAttributeFilter filter) {
        this.vertex = filter.vertex;
        this.attributeName = filter.attributeName;
        this.filterCondition = filter.filterCondition;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        VertexAttributeFilter that = (VertexAttributeFilter) o;
        return Objects.equals(vertex, that.vertex) &&
                Objects.equals(attributeName, that.attributeName) &&
                Objects.equals(filterCondition, that.filterCondition);
    }

    @Override
    public int hashCode() {
        return Objects.hash(vertex, attributeName, filterCondition);
    }
}