package zyt.study.planoptimizer.CypherGenerator;

import org.neo4j.driver.AuthTokens;
import org.neo4j.driver.Driver;
import org.neo4j.driver.GraphDatabase;
import org.neo4j.driver.Session;

import java.io.IOException;

public class Neo4jQueryService {

    private final Driver driver;
    private static Neo4jQueryService instance;

    public Neo4jQueryService(String uri) throws IOException {
        // 创建 Driver 实例，自动管理连接池
        driver = GraphDatabase.driver(uri, AuthTokens.basic("neo4j", "zytzyt888999"));
    }

    public Double executeCypherQuery(String cypherQuery) {
        try (Session session = driver.session()) {
            return session.run(cypherQuery)
                    .single()
                    .get(0)
                    .asDouble();
        }
    }

    public void close() {
        driver.close();
    }
}