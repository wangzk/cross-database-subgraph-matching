package zyt.study.planoptimizer.runquery;

import lombok.Data;
import zyt.study.planoptimizer.config.DataGraphConfig;

import java.io.IOException;

@Data
public class FilePaths {
    private String level1Path;
    private String level2Path;
    private String level3Path;
    private String sparseRatioPath;
    private DataGraphConfig config;

    public FilePaths(String configPath, String scaleFactor) throws IOException {
        config = new DataGraphConfig(configPath + "/run-config.properties");
        level1Path = config.getLevel1Path(scaleFactor);
        level2Path = config.getLevel2Path(scaleFactor);
        level3Path = config.getLevel3Path(scaleFactor);
        sparseRatioPath = config.getSparseRatioPath(scaleFactor);
    }
}