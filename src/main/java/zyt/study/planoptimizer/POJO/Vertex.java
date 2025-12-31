package zyt.study.planoptimizer.POJO;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import java.util.Objects;

@Getter
@Setter
@AllArgsConstructor
public class Vertex {
    private String id;
    private String label;
    private VertexAttributeFilter vertexAttributeFilter;

    public Vertex(String id, String label) {
        this.id = id;
        this.label = label;
    }

    public Vertex(Vertex vertex) {
        this.id = vertex.getId();
        this.label = vertex.getLabel();
        this.vertexAttributeFilter = vertex.getVertexAttributeFilter();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Vertex vertex = (Vertex) o;
        return Objects.equals(id, vertex.id) &&
                Objects.equals(label, vertex.label);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, label);
    }
}