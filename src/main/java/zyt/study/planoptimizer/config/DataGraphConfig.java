package zyt.study.planoptimizer.config;

import lombok.Data;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;
@Data
public class DataGraphConfig {
    private Properties properties;
    private String configFilePath;

    public DataGraphConfig(String configFilePath) throws IOException {
        if (configFilePath == null || configFilePath.isBlank()) {
            throw new IllegalArgumentException("配置文件路径不能为空");
        }
        this.configFilePath = configFilePath;
        this.properties = new Properties();
        try (FileInputStream fis = new FileInputStream(configFilePath)) {
            properties.load(fis);
        }
    }

    public String getLevel1Path(String scaleFactor) {
        return resolvePath("paths.level1", scaleFactor);
    }

    public String getLevel2Path(String scaleFactor) {
        return resolvePath("paths.level2", scaleFactor);
    }


    public String getLevel3Path(String scaleFactor) {
        return resolvePath("paths.level3", scaleFactor);
    }

    public String getSparseRatioPath(String scaleFactor) {
        return resolvePath("paths.sparseRatio", scaleFactor);
    }


    public String getDbHitsPath(String scaleFactor) {
        return resolvePath("paths.dbHits", scaleFactor);
    }

    private String resolvePath(String key, String scaleFactor) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                String.format("配置缺失或为空: %s (文件: %s)", key, configFilePath)
            );
        }
        return value.replace("{scaleFactor}", scaleFactor);
    }
}
