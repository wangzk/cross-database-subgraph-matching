package zyt.study.planoptimizer.HierarchicalCache;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Objects;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class Level3 {
    private String startVertexLabel;
    //in则为中间节点指向startVertexLabel，out则为startVertexLabel指向中间节点
    private String directionStartVertexLabel;
    private String eLabelStartAndMid;
    private String midVertexLabel;
    //in则为中间节点指向endVertexLabel，out则为endVertexLabel指向中间节点
    private String directionEndVertexLabel;
    private String eLabelEndAndMid;
    private String endVertexLabel;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Level3 level3 = (Level3) o;
        if (Objects.equals(startVertexLabel, level3.startVertexLabel) &&
                Objects.equals(directionStartVertexLabel, level3.directionStartVertexLabel) &&
                Objects.equals(eLabelStartAndMid, level3.eLabelStartAndMid) &&
                Objects.equals(midVertexLabel, level3.midVertexLabel) &&
                Objects.equals(directionEndVertexLabel, level3.directionEndVertexLabel) &&
                Objects.equals(eLabelEndAndMid, level3.eLabelEndAndMid) &&
                Objects.equals(endVertexLabel, level3.endVertexLabel)) {
            return true;
        }
        if (Objects.equals(startVertexLabel, level3.endVertexLabel) &&
                Objects.equals(directionStartVertexLabel, level3.directionEndVertexLabel) &&
                Objects.equals(eLabelStartAndMid, level3.eLabelEndAndMid) &&
                Objects.equals(midVertexLabel, level3.midVertexLabel) &&
                Objects.equals(directionEndVertexLabel, level3.directionStartVertexLabel) &&
                Objects.equals(eLabelEndAndMid, level3.eLabelStartAndMid) &&
                Objects.equals(endVertexLabel, level3.startVertexLabel)) {
            return true;
        }
        return false;
    }

    @Override
    public int hashCode() {
        // 保证正向和反向的组合产生相同的哈希值
        return Objects.hash(
                // 无论顺序如何，都能保证一致性
                startVertexLabel.compareTo(endVertexLabel) < 0 ? startVertexLabel : endVertexLabel,
                directionStartVertexLabel.compareTo(directionEndVertexLabel) < 0 ? directionStartVertexLabel : directionEndVertexLabel,
                eLabelStartAndMid.compareTo(eLabelEndAndMid) < 0 ? eLabelStartAndMid : eLabelEndAndMid,
                midVertexLabel,
                startVertexLabel.compareTo(endVertexLabel) < 0 ? endVertexLabel : startVertexLabel,
                directionStartVertexLabel.compareTo(directionEndVertexLabel) < 0 ? directionEndVertexLabel : directionStartVertexLabel,
                eLabelStartAndMid.compareTo(eLabelEndAndMid) < 0 ? eLabelEndAndMid : eLabelStartAndMid
        );
    }
}
