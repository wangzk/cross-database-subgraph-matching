package zyt.study.planoptimizer.QueryPlanOptimizer;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import zyt.study.planoptimizer.POJO.GraphData;
import zyt.study.planoptimizer.estimateSubgraph.GraphEstimator;

import java.util.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class QueryPlanTreeNode {
    private QueryPlanTreeNode left;
    private QueryPlanTreeNode right;
    private GraphData graph = new GraphData();
    private String operation;

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;

        QueryPlanTreeNode other = (QueryPlanTreeNode) obj;

        // 比较 graph、left 和 right 节点
        return Objects.equals(this.graph, other.graph) &&
                Objects.equals(this.left, other.left) &&
                Objects.equals(this.right, other.right) &&
                Objects.equals(this.operation, other.operation);
    }

    @Override
    public int hashCode() {
        // 使用 graph、left 和 right 计算哈希值
        return Objects.hash(graph, left, right, operation);
    }
    /**
     * 后序遍历打印树的信息。
     * @param node 当前节点。
     */
    public void printPostOrder(QueryPlanTreeNode node) {
        if (node == null) {
            return; // 递归终止条件
        }

        // 先访问左子节点
        printPostOrder(node.getLeft());
        // 再访问右子节点
        printPostOrder(node.getRight());

        // 处理当前节点
        GraphData currentGraph = node.getGraph();
        System.out.println("当前图的估计数是" + String.format("%.8f", GraphEstimator.graphEstimatorMap.get(currentGraph)));
        System.out.println("当前图的估计成本是" + Neo4jQueryPlanOptimizer.planCostMap.get(node));
        System.out.println("组合出当前图的操作是" + node.getOperation());
        currentGraph.printGraph();
        System.out.println();
    }

    //层次遍历树并输出每层的节点。
    /*public void printTreeByLevel() {
        Queue<QueryPlanTreeNode> queue = new LinkedList<>();
        queue.add(this);

        int level = 1; // 用于跟踪层级
        while (!queue.isEmpty()) {
            int size = queue.size();
            System.out.println("第 " + level + "层的图:\n");

            for (int i = 0; i < size; i++) {
                QueryPlanTreeNode currentNode = queue.poll();
                if (currentNode != null) {
                    GraphData currentGraph = currentNode.getGraph();
                    System.out.println("当前图的估计数是" + GraphEstimator.graphEstimatorMap.get(currentGraph));
                    System.out.println("当前图的估计成本是" + QueryPlanOptimizer.planCostMap.get(currentNode));
                    currentGraph.printGraph();
                    // 将当前节点的子节点添加到队列中
                    queue.addAll(currentNode.getChild());
                }
            }
            System.out.println(); // 换行表示层级结束
            level++;
        }
    }*/
}
