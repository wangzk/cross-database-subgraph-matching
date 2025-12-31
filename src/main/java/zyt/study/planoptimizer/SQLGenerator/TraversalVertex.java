package zyt.study.planoptimizer.SQLGenerator;

import lombok.Data;
import zyt.study.planoptimizer.POJO.Vertex;

import java.util.HashSet;
import java.util.Set;

@Data
public class TraversalVertex {
    Set<String> vertices;
    public TraversalVertex() {
        this.vertices = new HashSet<>();
    }
    public boolean hasVertex(String vertexId) {
        return vertices.contains(vertexId);
    }
}
