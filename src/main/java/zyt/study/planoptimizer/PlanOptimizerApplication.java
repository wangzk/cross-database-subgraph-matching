package zyt.study.planoptimizer;

import org.apache.logging.log4j.util.Strings;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import zyt.study.planoptimizer.runquery.MakeQuery;
import zyt.study.planoptimizer.runquery.QueryExecutor;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.Objects;
import com.googlecode.lanterna.TerminalSize;
import com.googlecode.lanterna.TextColor;
import com.googlecode.lanterna.gui2.*;
import com.googlecode.lanterna.gui2.dialogs.MessageDialog;
import com.googlecode.lanterna.gui2.dialogs.MessageDialogButton;
import com.googlecode.lanterna.screen.Screen;
import com.googlecode.lanterna.screen.TerminalScreen;
import com.googlecode.lanterna.terminal.DefaultTerminalFactory;
import com.googlecode.lanterna.terminal.Terminal;
@SpringBootApplication
public class PlanOptimizerApplication {

    private static String getOptionValue(String[] args, String optionName, String defaultValue) {
        for (int i = 0; i < args.length - 1; i++) {
            if (Objects.equals(args[i], optionName)) {
                return args[i + 1];
            }
        }
        return defaultValue;
    }
    public static void startTUI() {
        DefaultTerminalFactory terminalFactory = new DefaultTerminalFactory();

        Terminal terminal = null;
        Screen screen = null;
        try {
            terminal = terminalFactory.createTerminal();
            screen = new TerminalScreen(terminal);
            screen.startScreen();

            // 创建主窗口
            BasicWindow mainWindow = new BasicWindow("子图匹配查询语句生成系统");
            mainWindow.setHints(Collections.singleton(Window.Hint.CENTERED));
            mainWindow.setSize(new TerminalSize(200, 100));

            Panel mainPanel = new Panel(new GridLayout(2));
            mainPanel.setPreferredSize(new TerminalSize(180, 80));

            Panel inputPanel = new Panel(new LinearLayout(Direction.VERTICAL));
            inputPanel.setLayoutData(GridLayout.createLayoutData(GridLayout.Alignment.FILL, GridLayout.Alignment.BEGINNING, true, true));

            Panel previewPanel = new Panel(new LinearLayout(Direction.VERTICAL));
            previewPanel.setLayoutData(GridLayout.createLayoutData(GridLayout.Alignment.FILL, GridLayout.Alignment.FILL, true, true));

            Label titleLabel = new Label("欢迎使用")
                    .setForegroundColor(TextColor.ANSI.CYAN_BRIGHT);
            titleLabel.setLayoutData(LinearLayout.createLayoutData(LinearLayout.Alignment.Center));
            inputPanel.addComponent(titleLabel);

            // 输入框
            // 查询图路径
            Label queryGraphpathLabel = new Label("请输入模式图查询文件路径：");
            queryGraphpathLabel.setLayoutData(LinearLayout.createLayoutData(LinearLayout.Alignment.Center));
            inputPanel.addComponent(queryGraphpathLabel);
            TextBox queryGraphpathInput = new TextBox()
                    .setPreferredSize(new TerminalSize(50, 1));
            queryGraphpathInput.setLayoutData(LinearLayout.createLayoutData(LinearLayout.Alignment.Center));
            inputPanel.addComponent(queryGraphpathInput);
            // Neo4j端口
            Label portLabel = new Label("请输入Neo4j访问端口：");
            portLabel.setLayoutData(LinearLayout.createLayoutData(LinearLayout.Alignment.Center));
            inputPanel.addComponent(portLabel);
            TextBox portInput = new TextBox()
                    .setPreferredSize(new TerminalSize(50, 1));
            portInput.setLayoutData(LinearLayout.createLayoutData(LinearLayout.Alignment.Center));
            inputPanel.addComponent(portInput);
            // scale factor
            Label scaleFactorLabel = new Label("请输入规模因子ScaleFactor：");
            scaleFactorLabel.setLayoutData(LinearLayout.createLayoutData(LinearLayout.Alignment.Center));
            inputPanel.addComponent(scaleFactorLabel);
            TextBox scaleFactorInput = new TextBox()
                    .setPreferredSize(new TerminalSize(50, 1));
            scaleFactorInput.setLayoutData(LinearLayout.createLayoutData(LinearLayout.Alignment.Center));
            inputPanel.addComponent(scaleFactorInput);
            // sql join 开销
            Label sqlJoinCostLabel = new Label("请输入SQL连接开销：");
            sqlJoinCostLabel.setLayoutData(LinearLayout.createLayoutData(LinearLayout.Alignment.Center));
            inputPanel.addComponent(sqlJoinCostLabel);
            TextBox sqlJoinCostInput = new TextBox()
                    .setPreferredSize(new TerminalSize(50, 1));
            sqlJoinCostInput.setLayoutData(LinearLayout.createLayoutData(LinearLayout.Alignment.Center));
            inputPanel.addComponent(sqlJoinCostInput);
            // cypher join开销
            Label CypherJoinCostLabel = new Label("请输入Cypher连接开销：");
            CypherJoinCostLabel.setLayoutData(LinearLayout.createLayoutData(LinearLayout.Alignment.Center));
            inputPanel.addComponent(CypherJoinCostLabel);
            TextBox cypherJoinCostInput = new TextBox()
                    .setPreferredSize(new TerminalSize(50, 1));
            cypherJoinCostInput.setLayoutData(LinearLayout.createLayoutData(LinearLayout.Alignment.Center));
            inputPanel.addComponent(cypherJoinCostInput);
            // 输出目录
            Label outputDirLabel = new Label("请输入结果输出目录：");
            outputDirLabel.setLayoutData(LinearLayout.createLayoutData(LinearLayout.Alignment.Center));
            inputPanel.addComponent(outputDirLabel);
            TextBox outputDirInput = new TextBox()
                    .setPreferredSize(new TerminalSize(50, 1));
            outputDirInput.setLayoutData(LinearLayout.createLayoutData(LinearLayout.Alignment.Center));
            inputPanel.addComponent(outputDirInput);
            // 配置文件目录
            Label configLabel = new Label("请输入配置文件目录【可选，默认当前目录】：");
            configLabel.setLayoutData(LinearLayout.createLayoutData(LinearLayout.Alignment.Center));
            inputPanel.addComponent(configLabel);
            TextBox configInput = new TextBox()
                    .setPreferredSize(new TerminalSize(50, 1));
            configInput.setLayoutData(LinearLayout.createLayoutData(LinearLayout.Alignment.Center));
            inputPanel.addComponent(configInput);

            Label sqlPreviewLabel = new Label("生成结果预览（SQL）")
                    .setForegroundColor(TextColor.ANSI.GREEN_BRIGHT);
            previewPanel.addComponent(sqlPreviewLabel);
            TextBox sqlPreviewBox = new TextBox(new TerminalSize(130, 80), "运行后会在此展示生成的SQL语句...")
                    .setReadOnly(true);
            previewPanel.addComponent(sqlPreviewBox);
            Label cypherPreviewLabel = new Label("生成结果预览（Cypher）")
                    .setForegroundColor(TextColor.ANSI.GREEN_BRIGHT);
            previewPanel.addComponent(cypherPreviewLabel);
            TextBox cypherPreviewBox = new TextBox(new TerminalSize(130, 80), "运行后会在此展示生成的Cypher语句...")
                    .setReadOnly(true);
            previewPanel.addComponent(cypherPreviewBox);

            MultiWindowTextGUI gui = new MultiWindowTextGUI(
                    screen,
                    new DefaultWindowManager(),
                    new EmptySpace(TextColor.ANSI.BLACK)
            );
            // 执行按钮
            Button runButton = new Button(" 生成查询语句", () -> {
                try {
                    String queryGraphpath = queryGraphpathInput.getText();
                    String port = portInput.getText();
                    String scaleFactor = scaleFactorInput.getText();
                    String sqlJoinCost = sqlJoinCostInput.getText();
                    String cypherJoinCost = cypherJoinCostInput.getText();
                    String outputDir = outputDirInput.getText();
                    String confPath = Strings.isBlank(configInput.getText()) ? "." :  configInput.getText();
                    // 执行
                    String result = run(queryGraphpath, port, scaleFactor, sqlJoinCost, cypherJoinCost, outputDir,  confPath);
                    // 弹出结果提示框
                    MessageDialog.showMessageDialog(gui, "执行结果", result, MessageDialogButton.OK);

                    // 展示生成的SQL和Cypher
                    String generatedSqlContent = buildGeneratedSqlContent(outputDir);
                    sqlPreviewBox.setText(generatedSqlContent);
                    String generatedCypherContent = buildGeneratedSqlContent(outputDir);
                    cypherPreviewBox.setText(generatedCypherContent);

                } catch (Exception e) {
                    MessageDialog.showMessageDialog(gui, "执行失败", "发生错误: " + e.getMessage(), MessageDialogButton.OK);
                }
            });
            runButton.setLayoutData(LinearLayout.createLayoutData(LinearLayout.Alignment.Center));
            inputPanel.addComponent(runButton);

            // 退出按钮
            Screen finalScreen = screen;
            Button exitButton = new Button(" 退出程序", () -> {
                try {
                    finalScreen.stopScreen(); // 退出TUI模式
                    System.exit(0);
                } catch (IOException e) {
                    e.printStackTrace();
                }
            });
            exitButton.setLayoutData(LinearLayout.createLayoutData(LinearLayout.Alignment.Center));
            inputPanel.addComponent(exitButton);

            mainPanel.addComponent(inputPanel);
            mainPanel.addComponent(previewPanel);

            // 将面板添加到窗口
            mainWindow.setComponent(mainPanel);

            gui.addWindowAndWait(mainWindow);

        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            if (screen != null) {
                try {
                    screen.stopScreen(); // 确保退出TUI模式
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
    }
    /*
    /home/ymxl/cross-database-subgraph-matching/src/main/resources/QueryGraph/ExpGraphSF1/3.1
    8888
    1
    1
    3
    ./output
    /home/ymxl/cross-database-subgraph-matching/src/main/resources
     */
    public static void main(String[] args) {
        //SpringApplication.run(PlanOptimizerApplication.class, args);
        startTUI();
    }
    private static String run(String queryGraphpath, String port,String scaleFactor, String sqlJoinCost, String cypherJoinCost, String outputDir, String confPath) {
        String gloguePath = "/d1/import_gopt_raw_data/scripts/build_glogue/glogue";
        String queriesPath = "/d1/import_gopt_raw_data/scripts/queries";
        String sameEdgeCypherPath = "/d1/import_gopt_raw_data/scripts/sameEdgeCypher";
        QueryExecutor.executeQuery(queryGraphpath, port, scaleFactor, Integer.parseInt(sqlJoinCost), Integer.parseInt(cypherJoinCost), outputDir, confPath);
//        if (args.length >= 5 && !Objects.equals(args[0], "sameEdgeCypher") && !Objects.equals(args[0], "property")) {
//            String queryGraphpath = getOptionValue(args, "--query-graph-path", "");
//            String port = getOptionValue(args, "--port", "7687");
//            String scaleFactor = getOptionValue(args, "--scale-factor", "");
//            String sqlJoinCost = getOptionValue(args, "--sql-join-cost", "1");
//            String cypherJoinCost = getOptionValue(args, "--cypher-join-cost", "1");
//            String outputDir = getOptionValue(args, "--output-dir", "output");
//            QueryExecutor.executeQuery(queryGraphpath, port, scaleFactor, Integer.parseInt(sqlJoinCost), Integer.parseInt(cypherJoinCost), outputDir);
//        } else if (args.length == 1 && Objects.equals(args[0], "sameEdgeCypher")) {
//            QueryExecutor.execute11And10aQuery("28883", "1", sameEdgeCypherPath, gloguePath);
//            QueryExecutor.execute11And10aQuery("28885", "10", sameEdgeCypherPath, gloguePath);
//        } else if (args.length == 1 && Objects.equals(args[0], "property")) {
//            QueryExecutor.makePropertyCypher("28885", "10",
//                    "/d1/import_gopt_raw_data/scripts/propertyQueries", gloguePath);
//        } else {
//            MakeQuery.makeQuery("28883", "1", queriesPath, "Cypher", gloguePath);
//            MakeQuery.makeQuery("28883", "1", queriesPath, "SQL", gloguePath);
//            MakeQuery.makeQuery("28885", "10", queriesPath, "Cypher", gloguePath);
//            MakeQuery.makeQuery("28885", "10", queriesPath, "SQL", gloguePath);
//        }
        return String.format("查询语句生成成功！");
    }

    private static String buildGeneratedSqlContent(String outputDir) throws IOException {
        Path outputPath = Paths.get(outputDir).toAbsolutePath().normalize();
        return readIfExists(outputPath.resolve("with_optimized.sql"));
    }
    private static String buildGeneratedCypherContent(String outputDir) throws IOException {
        Path outputPath = Paths.get(outputDir).toAbsolutePath().normalize();
        return readIfExists(outputPath.resolve("optimized.cypher"));
    }

    private static String readIfExists(Path filePath) throws IOException {
        if (!Files.exists(filePath)) {
            return "<文件不存在: " + filePath + ">";
        }
        return Files.readString(filePath);
    }

}
