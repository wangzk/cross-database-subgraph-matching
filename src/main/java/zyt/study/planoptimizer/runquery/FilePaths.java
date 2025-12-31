package zyt.study.planoptimizer.runquery;

import lombok.Data;

@Data
public class FilePaths {
    private String level1Path;
    private String level2Path;
    private String level3Path;
    private String sparseRatioPath;

    public FilePaths(String resourceDir, String scaleFactor) {
        // 设置文件路径 output_sf10_level1
        level1Path = resourceDir + "/output_sf" + scaleFactor + "_level1.csv";
        level2Path = resourceDir + "/output_sf" + scaleFactor + "_level2.csv";
        level3Path = resourceDir + "/output_sf" + scaleFactor + "_level3.csv";
        sparseRatioPath = resourceDir + "/SF" + scaleFactor + "_SparseRatio.csv";
    }
}