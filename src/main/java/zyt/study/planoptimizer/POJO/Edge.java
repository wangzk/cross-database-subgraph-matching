package zyt.study.planoptimizer.POJO;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.util.Objects;

@Getter
@Setter
@AllArgsConstructor
public class Edge {
    private String id;
    private Vertex startVertex;
    private Vertex endVertex;
    private String label;
    private EdgeAttributeFilter edgeAttributeFilter;

    public Edge(String id, Vertex startVertex, Vertex endVertex, String label) {
        this.id = id;
        this.startVertex = startVertex;
        this.endVertex = endVertex;
        this.label = label;
    }

    public Edge(Edge edge) {
        this.id = edge.getId();
        this.startVertex = edge.getStartVertex();
        this.endVertex = edge.getEndVertex();
        this.label = edge.getLabel();
        this.edgeAttributeFilter = edge.getEdgeAttributeFilter();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Edge edge = (Edge) o;
        return Objects.equals(id, edge.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    public String sqlEdge() {
        if (label.equals("Person_knows_Person")) {
            return "undirected_Person_knows_Person";
        }
        return label;
    }
}
