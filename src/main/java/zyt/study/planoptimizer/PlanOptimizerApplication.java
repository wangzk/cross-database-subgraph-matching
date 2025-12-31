package zyt.study.planoptimizer;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import zyt.study.planoptimizer.runquery.MakeQuery;
import zyt.study.planoptimizer.runquery.QueryExecutor;

import java.util.Objects;

@SpringBootApplication
public class PlanOptimizerApplication {

    public static void main(String[] args) {
        //SpringApplication.run(PlanOptimizerApplication.class, args);
        String gloguePath = "/d1/import_gopt_raw_data/scripts/build_glogue/glogue";
        String queriesPath = "/d1/import_gopt_raw_data/scripts/queries";
        String sameEdgeCypherPath = "/d1/import_gopt_raw_data/scripts/sameEdgeCypher";
        if (args.length == 5) {
            QueryExecutor.executeQuery(args[0], args[1], args[2], Integer.parseInt(args[3]), Integer.parseInt(args[4]));
        } else if (args.length == 1 && Objects.equals(args[0], "sameEdgeCypher")) {
            QueryExecutor.execute11And10aQuery("28883", "1", sameEdgeCypherPath, gloguePath);
            QueryExecutor.execute11And10aQuery("28885", "10", sameEdgeCypherPath, gloguePath);
        } else if (args.length == 1 && Objects.equals(args[0], "property")) {
            QueryExecutor.makePropertyCypher("28885", "10",
                    "/d1/import_gopt_raw_data/scripts/propertyQueries", gloguePath);
        } else {
            MakeQuery.makeQuery("28883", "1", queriesPath, "Cypher", gloguePath);
            MakeQuery.makeQuery("28883", "1", queriesPath, "SQL", gloguePath);
            MakeQuery.makeQuery("28885", "10", queriesPath, "Cypher", gloguePath);
            MakeQuery.makeQuery("28885", "10", queriesPath, "SQL", gloguePath);
        }
    }
}
