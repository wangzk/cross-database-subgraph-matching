package zyt.study.planoptimizer.HierarchicalCache;

import lombok.AllArgsConstructor;

import java.util.Objects;
@AllArgsConstructor
public class ManyToOneEdge {
    public String manyVertexLabel;
    public String edgeLabel;
    // 重写 equals 和 hashCode 方法，以便在 Set 中比较对象时用值来判断
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ManyToOneEdge that = (ManyToOneEdge) o;
        return Objects.equals(manyVertexLabel, that.manyVertexLabel) &&
                Objects.equals(edgeLabel, that.edgeLabel);
    }

    @Override
    public int hashCode() {
        return Objects.hash(manyVertexLabel, edgeLabel);
    }
}
