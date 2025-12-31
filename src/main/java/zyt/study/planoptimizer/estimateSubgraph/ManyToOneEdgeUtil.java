package zyt.study.planoptimizer.estimateSubgraph;

import zyt.study.planoptimizer.HierarchicalCache.ManyToOneEdge;

import java.util.HashSet;
import java.util.Set;

public class ManyToOneEdgeUtil {
    // 定义多对一关系的集合
    private static final Set<ManyToOneEdge> manyToOneEdges = new HashSet<>();

    static {
        // 初始化多对一关系数据
        manyToOneEdges.add(new ManyToOneEdge("Comment", "Comment_replyOf_Post"));
        manyToOneEdges.add(new ManyToOneEdge("Comment", "Comment_root_Post"));
        manyToOneEdges.add(new ManyToOneEdge("Comment", "Comment_replyOf_Comment"));
        manyToOneEdges.add(new ManyToOneEdge("Comment", "Comment_isLocatedIn_Country"));
        manyToOneEdges.add(new ManyToOneEdge("Comment", "Comment_hasCreator_Person"));
        manyToOneEdges.add(new ManyToOneEdge("Post", "Post_hasCreator_Person"));
        manyToOneEdges.add(new ManyToOneEdge("Post", "Post_isLocatedIn_Country"));
        manyToOneEdges.add(new ManyToOneEdge("Company", "Company_isLocatedIn_Country"));
        manyToOneEdges.add(new ManyToOneEdge("Person", "Person_isLocatedIn_City"));
        manyToOneEdges.add(new ManyToOneEdge("Person", "Person_studyAt_University"));
        manyToOneEdges.add(new ManyToOneEdge("City", "City_isPartOf_Country"));
        manyToOneEdges.add(new ManyToOneEdge("Country", "Country_isPartOf_Continent"));
        manyToOneEdges.add(new ManyToOneEdge("TagClass", "TagClass_isSubclassOf_TagClass"));
        manyToOneEdges.add(new ManyToOneEdge("University", "University_isLocatedIn_City"));
        manyToOneEdges.add(new ManyToOneEdge("Tag", "Tag_hasType_TagClass"));
    }

    // 工具函数：判断给定的多对一关系是否存在
    public static boolean isManyToOneEdge(String manyVertexLabel, String edgeLabel) {
        return manyToOneEdges.contains(new ManyToOneEdge(manyVertexLabel, edgeLabel));
    }
}