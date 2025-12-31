package zyt.study.planoptimizer.POJO;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.util.Objects;

@Getter
@Setter
@AllArgsConstructor
public class EdgeAttributeFilter {
    private Edge edge;
    private String attributeName;
    private String filterCondition;

    public EdgeAttributeFilter(EdgeAttributeFilter filter) {
        this.edge = filter.edge;
        this.attributeName = filter.attributeName;
        this.filterCondition = filter.filterCondition;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        EdgeAttributeFilter that = (EdgeAttributeFilter) o;
        return Objects.equals(edge, that.edge) &&
                Objects.equals(attributeName, that.attributeName) &&
                Objects.equals(filterCondition, that.filterCondition);
    }

    @Override
    public int hashCode() {
        return Objects.hash(edge, attributeName, filterCondition);
    }
}