# Cross-Database Subgraph Matching Plan Optimizer

This project is a high-performance graph query optimizer that generates optimized SQL and Cypher query statements with optimization hints based on user-provided subgraph pattern descriptions. The generated queries are highly optimized considering graph query patterns.

## Features

- **Multi-Database Support**: Generates optimized queries for both PostgreSQL (SQL) and Neo4j (Cypher)
- **Intelligent Query Optimization**: Uses advanced query plan optimization algorithms
- **Cost-Based Optimization**: Employs cost-based query plan selection using graph estimators
- **Hierarchical Caching**: Utilizes a 3-level hierarchical cache for efficient subgraph estimation
- **Support for Complex Patterns**: Handles vertex and edge attribute filters, cycles, and complex graph structures

## Project Structure

```
src/main/java/zyt/study/planoptimizer/
├── PlanOptimizerApplication.java    # Main application entry point
├── CypherGenerator/                 # Cypher query generation
│   ├── GraphDataToCypher.java      # Basic Cypher generation
│   ├── Neo4jQueryService.java      # Neo4j service
│   ├── QueryPlanToCypher.java      # Optimized Cypher generation
│   └── TraversalFiltersHistory.java # Filter traversal tracking
├── SQLGenerator/                    # SQL query generation
│   ├── GenerateSQL.java            # SQL generation engine
│   └── TraversalVertex.java        # Vertex traversal helper
├── QueryPlanOptimizer/              # Query plan optimization
│   ├── AbstractQueryPlanOptimizer.java # Base optimizer
│   ├── Neo4jQueryPlanOptimizer.java   # Neo4j-specific optimizer
│   ├── PostgreSQLQueryPlanOptimizer.java # PostgreSQL-specific optimizer
│   ├── QueryPlanTreeNode.java      # Query plan tree node
│   └── TreeNodeCollector.java      # Tree traversal collector
├── POJO/                           # Plain Old Java Objects
│   ├── GraphData.java             # Graph data structure
│   ├── Vertex.java                # Vertex representation
│   ├── Edge.java                  # Edge representation
│   ├── VertexAttributeFilter.java # Vertex filter
│   ├── EdgeAttributeFilter.java   # Edge filter
│   └── QueryGraphParser.java      # Query graph parser
├── estimateSubgraph/              # Subgraph estimation
│   ├── GraphEstimator.java       # Graph size estimator
│   ├── GetDBHitService.java      # Database hit service
│   └── ManyToOneEdgeUtil.java    # Edge utilities
├── HierarchicalCache/            # Hierarchical caching
│   ├── HierarchicalCacheReader.java # Cache reader
│   ├── Level3.java                 # Level 3 cache
│   └── ManyToOneEdge.java         # Many-to-one edge info
└── runquery/                      # Query execution
    ├── FilePaths.java             # File path management
    ├── MakeQuery.java             # Query generation orchestrator
    └── QueryExecutor.java        # Query execution service
```

## Technology Stack

- **Java 17**
- **Spring Boot 3.3.2**
- **Spring Data JPA** (for PostgreSQL)
- **Spring Data Neo4j** (for Neo4j)
- **Lombok** (for reducing boilerplate code)
- **PostgreSQL** (relational database)
- **H2 Database** (in-memory database for testing)
- **Neo4j** (graph database)

## Query Graph Input Format

The project accepts query graph descriptions in a text file format:

```
N M C1 C2
vertex1_label1
vertex2_label2
...
vertexN_labelN
edge1_id start_vertex_id end_vertex_id edge1_label
edge2_id start_vertex_id end_vertex_id edge2_label
...
edgeM_id start_vertex_id end_vertex_id edgeM_label
vertex_id attribute_name filter_condition
...
edge_id attribute_name filter_condition
...
```

Where:
- `N`: Number of vertices
- `M`: Number of edges
- `C1`: Number of vertex attribute filters
- `C2`: Number of edge attribute filters

### Example Query Graph

**File: 10a.1**
```
8 7 3 0
country Country
city City
startPerson Person
expertCandidatePerson Person
tag1 Tag
tagClass TagClass
tag2 Tag
message Comment
1 city country City_isPartOf_Country
2 expertCandidatePerson city Person_isLocatedIn_City
3 startPerson expertCandidatePerson Person_knows3and4_Person
4 message tag1 Comment_hasTag_Tag
5 message tag2 Comment_hasTag_Tag
6 tag1 tagClass Tag_hasType_TagClass
7 message expertCandidatePerson Comment_hasCreator_Person
country name ='Italy'
startPerson id =6597069770479
tagClass name ='Thing'
```

## Installation

### Prerequisites

- Java 17 or higher
- Maven 3.6+
- PostgreSQL 12+ (for SQL queries)
- Neo4j 4.4+ (for Cypher queries)

### Build the Project

```bash
mvn clean install
```

## Usage

### Running the Application

The application can be run with different modes:

**Default Mode** - Generate queries for multiple configurations:
```bash
java -jar target/PlanOptimizer-0.0.1-SNAPSHOT.jar
```

**Custom Port and Scale** - Generate queries for specific database port and scale factor:
```bash
java -jar target/PlanOptimizer-0.0.1-SNAPSHOT.jar <port> <database> <scale_factor> <arg1> <arg2>
```

**Same Edge Cypher Mode** - Generate Cypher queries for same edge patterns:
```bash
java -jar target/PlanOptimizer-0.0.1-SNAPSHOT.jar sameEdgeCypher
```

**Property Query Mode** - Generate property-based Cypher queries:
```bash
java -jar target/PlanOptimizer-0.0.1-SNAPSHOT.jar property
```

### Example Workflow

1. **Prepare Query Graph Files**: Place your query graph files in `src/main/resources/QueryGraph/`

2. **Run Query Generation**:
```bash
# Generate queries for Neo4j (SF1 - Scale Factor 1)
java -jar target/PlanOptimizer-0.0.1-SNAPSHOT.jar 7687 "neo4j" "1" 0 0

# Generate queries for PostgreSQL (SF10 - Scale Factor 10)
java -jar target/PlanOptimizer-0.0.1-SNAPSHOT.jar 5432 "postgresql" "10" 0 0
```

3. **Output Location**:
   - SQL queries: `<output_dir>/SQL/ExpGraphSF1/`
   - Cypher queries: `<output_dir>/Cypher/ExpGraphSF1/`
   - Each directory contains:
     - `Optimized/`: Optimized queries
     - `NotOptimized/`: Non-optimized queries
     - `GenerateTime.csv`: Query generation timing statistics

## Generated Query Examples (Cypher)

### LDBC SNB BI-3

#### Naive Query

```Cypher
MATCH (vcity:City)-[ea:City_isPartOf_Country]->(vcountry:Country), (vperson:Person)-[eb:Person_isLocatedIn_City]->(vcity:City), (vforum:Forum)-[ec:Forum_hasModerator_Person]->(vperson:Person), (vforum:Forum)-[ed:Forum_containerOf_Post]->(vpost:Post), (vmessage:Comment)-[ee:Comment_root_Post]->(vpost:Post), (vmessage:Comment)-[ef:Comment_hasTag_Tag]->(vtag:Tag), (vtag:Tag)-[eg:Tag_hasType_TagClass]->(vtagClass:TagClass) 
WHERE vperson.creationDate <1350150242 AND vmessage.creationDate <1275048922 
RETURN count(*) AS count
```

#### LDBC Reference Query

```Cypher
MATCH (:Country)<-[:City_isPartOf_Country]-(:City)<-[:Person_isLocatedIn_City]-
	(person:Person)<-[:Forum_hasModerator_Person]-(forum:Forum)-[:Forum_containerOf_Post]->
	(post:Post)<-[:Comment_root_Post]-(message:Comment)-[:Comment_hasTag_Tag]->
	(:Tag)-[:Tag_hasType_TagClass]->(:TagClass)
WHERE person.creationDate <1350150242 AND message.creationDate <1275048922
RETURN count(*) AS count
```

#### Generated Hinted Query

```Cypher
MATCH (vcity:City)-[ea:City_isPartOf_Country]->(vcountry:Country), (vperson:Person)-[eb:Person_isLocatedIn_City]->(vcity:City), (vforum:Forum)-[ec:Forum_hasModerator_Person]->(vperson:Person), (vforum:Forum)-[ed:Forum_containerOf_Post]->(vpost:Post), (vmessage:Comment)-[ee:Comment_root_Post]->(vpost:Post), (vmessage:Comment)-[ef:Comment_hasTag_Tag]->(vtag:Tag), (vtag:Tag)-[eg:Tag_hasType_TagClass]->(vtagClass:TagClass)
USING SCAN vcountry:Country USING SCAN vmessage:Comment USING JOIN ON vcity  
WHERE vperson.creationDate <1350150242 AND vmessage.creationDate <1275048922
RETURN count(*) AS count
```

### LDBC SNB BI-11

#### Naive Query

```Cypher
MATCH (vcity1:City)-[e1:City_isPartOf_Country]->(vcountry:Country), (vcity2:City)-[e2:City_isPartOf_Country]->(vcountry:Country), (vcity3:City)-[e3:City_isPartOf_Country]->(vcountry:Country), (vperson1:Person)-[e4:Person_isLocatedIn_City]->(vcity1:City), (vperson2:Person)-[e5:Person_isLocatedIn_City]->(vcity2:City), (vperson3:Person)-[e6:Person_isLocatedIn_City]->(vcity3:City), (vperson1:Person)-[e7:Person_knows_Person]-(vperson2:Person), (vperson2:Person)-[e8:Person_knows_Person]-(vperson3:Person), (vperson1:Person)-[e9:Person_knows_Person]-(vperson3:Person) 
WHERE vcountry.name ='India' AND vperson1.id <vperson2.id AND vperson2.creationDate <1350150242 AND vperson2.birthday <617500800 AND vperson2.id <vperson3.id AND vperson1.creationDate <1266396045 RETURN count(*) AS count
```

#### LDBC Reference Query

```cypher
MATCH (a:Person)-[:Person_isLocatedIn_City]->(:City)-[e1:City_isPartOf_Country]->(country:Country {name:'India'}),
(a)-[k1:Person_knows_Person]-(b:Person)
WHERE a.id < b.id
AND a.creationDate <1266396045 AND b.creationDate <1350150242 AND b.birthday <617500800
WITH DISTINCT country, a, b, e1
MATCH (b)-[:Person_isLocatedIn_City]->(:City)-[e2:City_isPartOf_Country]->(country)
WITH DISTINCT country, a, b, e1, e2
MATCH (b)-[k2:Person_knows_Person]-(c:Person),
(c)-[:Person_isLocatedIn_City]->(:City)-[e3:City_isPartOf_Country]->(country)
WHERE b.id < c.id
WITH DISTINCT a, b, c, e1, e2, e3
MATCH (c)-[k3:Person_knows_Person]-(a)
WHERE e1<>e2 AND e2<>e3 AND e1<>e3
RETURN count(*) AS count
```

#### Generated Hinted Query

```cypher
MATCH (vcity1:City)-[e1:City_isPartOf_Country]->(vcountry:Country), (vcity3:City)-[e3:City_isPartOf_Country]->(vcountry:Country), (vperson1:Person)-[e4:Person_isLocatedIn_City]->(vcity1:City), (vperson3:Person)-[e6:Person_isLocatedIn_City]->(vcity3:City), (vperson1:Person)-[e9:Person_knows_Person]-(vperson3:Person)
USING SCAN vcountry:Country USING JOIN ON vcountry USING JOIN ON vperson3  WHERE vcountry.name ='India' AND vperson1.creationDate <1266396045
WITH DISTINCT vcountry, vperson3, vcity1, vperson1, vcity3, e1, e3, e4, e6, e9
MATCH (vcity2:City)-[e2:City_isPartOf_Country]->(vcountry:Country), (vperson2:Person)-[e5:Person_isLocatedIn_City]->(vcity2:City), (vperson1:Person)-[e7:Person_knows_Person]-(vperson2:Person) WHERE vperson1.id <vperson2.id AND vperson2.creationDate <1350150242 AND vperson2.birthday <617500800 AND vperson2.id <vperson3.id
WITH DISTINCT vcountry, vperson3, vcity1, vperson2, vcity2, vperson1, vcity3, e1, e2, e3, e4, e5, e6, e7, e9
MATCH (vperson2:Person)-[e8:Person_knows_Person]-(vperson3:Person)
WHERE e1<>e2 AND e1<>e3 AND e2<>e3 AND e4<>e5 AND e4<>e6 AND e5<>e6 AND e7<>e8 AND e7<>e9 AND e8<>e9
RETURN count(*) AS count
```
## Generated Query Examples (SQL)

### LDBC SNB BI-3

#### Naive Query

```sql
SELECT count(*) FROM Forum vforum, Country vcountry, Post vpost, TagClass vtagClass, City vcity, Person vperson, Tag vtag, Comment vmessage, City_isPartOf_Country ea, Person_isLocatedIn_City eb, Forum_hasModerator_Person ec, Forum_containerOf_Post ed, Comment_root_Post ee, Comment_hasTag_Tag ef, Tag_hasType_TagClass eg
WHERE ea.Cityid=vcity.id and ea.Countryid=vcountry.id and eb.Personid=vperson.id and eb.Cityid=vcity.id and ec.Forumid=vforum.id and ec.Personid=vperson.id and ed.Forumid=vforum.id and ed.Postid=vpost.id and ee.Commentid=vmessage.id and ee.Postid=vpost.id and ef.Commentid=vmessage.id and ef.Tagid=vtag.id and eg.Tagid=vtag.id and eg.TagClassid=vtagClass.id and vperson.creationDate <1350150242 and vmessage.creationDate <1275048922
```

#### LDBC Reference Query

```sql
SELECT count(*)
FROM Comment
JOIN Comment_root_Post ON Comment.creationDate<1275048922
AND Comment_root_Post.Commentid=Comment.id
JOIN Forum_containerOf_Post ON Forum_containerOf_Post.Postid=Comment_root_Post.Postid
JOIN Forum
ON Forum.id = Forum_containerOf_Post.ForumId
JOIN Forum_hasModerator_Person ON Forum_hasModerator_Person.ForumId=Forum.id
JOIN Person
ON Person.creationDate<1350150242
AND Person.id = Forum_hasModerator_Person.Personid
JOIN Person_isLocatedIn_City ON Person_isLocatedIn_City.Personid=Person.id
JOIN City
ON City.id = Person_isLocatedIn_City.Cityid
JOIN City_isPartOf_Country ON City_isPartOf_Country.Cityid=City.id
JOIN Country
ON Country.id = City_isPartOf_Country.Countryid
JOIN (
SELECT Comment_hasTag_Tag.CommentId AS Commentid
FROM TagClass
JOIN Tag_hasType_TagClass ON Tag_hasType_TagClass.TagClassid=TagClass.id
JOIN Tag
ON Tag.id = Tag_hasType_TagClass.Tagid
JOIN Comment_hasTag_Tag
ON Comment_hasTag_Tag.TagId = Tag.id) AS path
ON Comment.id = path.Commentid
;
```

#### Generated Hinted Query

```sql
WITH newV1 AS (
SELECT vmessage.id AS vmessageid
FROM Comment vmessage
WHERE vmessage.creationDate <1275048922),
newV2 AS (
SELECT vpost.id AS vpostid, newV1.vmessageid AS vmessageid, ee
FROM newV1, Post vpost, Comment_root_Post ee
WHERE ee.Commentid=newV1.vmessageid and ee.Postid=vpost.id ),
newV3 AS (
SELECT newV2.vpostid AS vpostid, vtag.id AS vtagid, newV2.vmessageid AS vmessageid, newV2.ee AS ee, ef
FROM newV2, Tag vtag, Comment_hasTag_Tag ef
WHERE ef.Commentid=newV2.vmessageid and ef.Tagid=vtag.id ),
newV4 AS (
SELECT newV3.vpostid AS vpostid, vtagClass.id AS vtagClassid, newV3.vtagid AS vtagid, newV3.vmessageid AS vmessageid, newV3.ee AS ee, newV3.ef AS ef, eg
FROM newV3, TagClass vtagClass, Tag_hasType_TagClass eg
WHERE eg.Tagid=newV3.vtagid and eg.TagClassid=vtagClass.id ),
newV5 AS (
SELECT newV4.vmessageid AS vmessageid, ed.Forumid AS vforumid, newV4.vpostid AS vpostid, ed, newV4.ee AS ee, newV4.vtagid AS vtagid, newV4.ef AS ef, newV4.vtagClassid AS vtagClassid, newV4.eg AS eg
FROM newV4, Forum_containerOf_Post ed
WHERE ed.Postid=newV4.vpostid ),
newV6 AS (
SELECT newV5.vforumid AS vforumid, newV5.vpostid AS vpostid, newV5.vtagClassid AS vtagClassid, vperson.id AS vpersonid, newV5.vtagid AS vtagid, newV5.vmessageid AS vmessageid, ec, newV5.ed AS ed, newV5.ee AS ee, newV5.ef AS ef, newV5.eg AS eg
FROM newV5, Forum vforum, Person vperson, Forum_hasModerator_Person ec
WHERE ec.Forumid=newV5.vforumid and ec.Personid=vperson.id  and vforum.id = newV5.vforumid and vperson.creationDate <1350150242),
newV7 AS (
SELECT newV6.vforumid AS vforumid, newV6.vpostid AS vpostid, newV6.vtagClassid AS vtagClassid, vcity.id AS vcityid, newV6.vpersonid AS vpersonid, newV6.vtagid AS vtagid, newV6.vmessageid AS vmessageid, eb, newV6.ec AS ec, newV6.ed AS ed, newV6.ee AS ee, newV6.ef AS ef, newV6.eg AS eg
FROM newV6, City vcity, Person_isLocatedIn_City eb
WHERE eb.Personid=newV6.vpersonid and eb.Cityid=vcity.id ),
newV8 AS (
SELECT newV7.vforumid AS vforumid, vcountry.id AS vcountryid, newV7.vpostid AS vpostid, newV7.vtagClassid AS vtagClassid, newV7.vcityid AS vcityid, newV7.vpersonid AS vpersonid, newV7.vtagid AS vtagid, newV7.vmessageid AS vmessageid, ea, newV7.eb AS eb, newV7.ec AS ec, newV7.ed AS ed, newV7.ee AS ee, newV7.ef AS ef, newV7.eg AS eg
FROM newV7, Country vcountry, City_isPartOf_Country ea
WHERE ea.Cityid=newV7.vcityid and ea.Countryid=vcountry.id )
SELECT count(*) FROM newV8;
```

### LDBC SNB BI-3

#### Naive Query

```sql
SELECT count(*) FROM Country vcountry, Person vperson3, City vcity1, Person vperson2, City vcity2, Person vperson1, City vcity3, City_isPartOf_Country e1, City_isPartOf_Country e2, City_isPartOf_Country e3, Person_isLocatedIn_City e4, Person_isLocatedIn_City e5, Person_isLocatedIn_City e6, undirected_Person_knows_Person e7, undirected_Person_knows_Person e8, undirected_Person_knows_Person e9
WHERE e1.Cityid=vcity1.id and e1.Countryid=vcountry.id and e2.Cityid=vcity2.id and e2.Countryid=vcountry.id and e3.Cityid=vcity3.id and e3.Countryid=vcountry.id and e4.Personid=vperson1.id and e4.Cityid=vcity1.id and e5.Personid=vperson2.id and e5.Cityid=vcity2.id and e6.Personid=vperson3.id and e6.Cityid=vcity3.id and e7.Person1id=vperson1.id and e7.Person2id=vperson2.id and e8.Person1id=vperson2.id and e8.Person2id=vperson3.id and e9.Person1id=vperson1.id and e9.Person2id=vperson3.id and vcountry.name ='India' and vperson1.id <vperson2.id and vperson2.creationDate <1350150242 and vperson2.birthday <617500800 and vperson2.id <vperson3.id and vperson1.creationDate <1266396045 AND e1<>e2 AND e1<>e3 AND e2<>e3 AND e4<>e5 AND e4<>e6 AND e5<>e6 AND e7<>e8 AND e7<>e9 AND e8<>e9;
```

#### LDBC Reference Query

```sql
WITH Persons_of_country_w_friends AS (
SELECT Person.id AS PersonId
, undirected_Person_knows_Person.Person2Id AS FriendId
, undirected_Person_knows_Person.creationDate AS creationDate
, City_isPartOf_Country AS e
, Person.creationDate AS personcreationDate
, Person.birthday AS personbirthday
FROM Person
JOIN Person_isLocatedIn_City ON Person_isLocatedIn_City.Personid = Person.id
JOIN City
ON City.id = Person_isLocatedIn_City.CityId
JOIN City_isPartOf_Country ON City_isPartOf_Country.CityId = City.id
JOIN Country
ON Country.id = City_isPartOf_Country.CountryId
AND Country.name = 'India'
JOIN undirected_Person_knows_Person
ON undirected_Person_knows_Person.Person1Id = Person.id
)
SELECT count(*)
FROM Persons_of_country_w_friends p1
JOIN Persons_of_country_w_friends p2
ON p1.FriendId = p2.PersonId
JOIN Persons_of_country_w_friends p3
ON p2.FriendId = p3.PersonId
AND p3.FriendId = p1.PersonId
WHERE true
AND p1.PersonId < p2.PersonId
AND p2.PersonId < p3.PersonId
AND p1.personcreationDate<1266396045
AND p2.personcreationDate<1350150242
AND p2.personbirthday<617500800
AND p1.e<>p2.e AND p1.e<>p3.e AND p2.e<>p3.e
;
```

#### Generated Hinted Query

```sql
WITH newV1 AS (
SELECT vcountry.id AS vcountryid
FROM Country vcountry
WHERE vcountry.name ='India'),
newV2 AS (
SELECT newV1.vcountryid AS vcountryid, vcity1.id AS vcity1id, e1
FROM newV1, City vcity1, City_isPartOf_Country e1
WHERE e1.Cityid=vcity1.id and e1.Countryid=newV1.vcountryid ),
newV3 AS (
SELECT newV2.vcountryid AS vcountryid, newV2.vcity1id AS vcity1id, vperson1.id AS vperson1id, newV2.e1 AS e1, e4
FROM newV2, Person vperson1, Person_isLocatedIn_City e4
WHERE e4.Personid=vperson1.id and e4.Cityid=newV2.vcity1id  and vperson1.creationDate <1266396045),
newV4 AS (
SELECT newV3.vcountryid AS vcountryid, vperson3.id AS vperson3id, newV3.vcity1id AS vcity1id, newV3.vperson1id AS vperson1id, newV3.e1 AS e1, newV3.e4 AS e4, e9
FROM newV3, Person vperson3, undirected_Person_knows_Person e9
WHERE e9.Person1id=newV3.vperson1id and e9.Person2id=vperson3.id ),
newV5 AS (
SELECT newV4.vcountryid AS vcountryid, newV4.vperson1id AS vperson1id, newV4.vcity1id AS vcity1id, newV4.e1 AS e1, newV4.e4 AS e4, newV4.vperson3id AS vperson3id, e6.Cityid AS vcity3id, e6, newV4.e9 AS e9
FROM newV4, Person_isLocatedIn_City e6
WHERE e6.Personid=newV4.vperson3id ),
newV6 AS (
SELECT newV5.vcountryid AS vcountryid, newV5.vperson3id AS vperson3id, newV5.vcity1id AS vcity1id, newV5.vperson1id AS vperson1id, newV5.vcity3id AS vcity3id, newV5.e1 AS e1, e3, newV5.e4 AS e4, newV5.e6 AS e6, newV5.e9 AS e9
FROM newV5, City vcity3, City_isPartOf_Country e3
WHERE e3.Cityid=newV5.vcity3id and e3.Countryid=newV5.vcountryid  and vcity3.id = newV5.vcity3id),
newV7 AS (
SELECT newV6.vcountryid AS vcountryid, newV6.vperson3id AS vperson3id, newV6.vcity1id AS vcity1id, vperson2.id AS vperson2id, newV6.vperson1id AS vperson1id, newV6.vcity3id AS vcity3id, newV6.e1 AS e1, newV6.e3 AS e3, newV6.e4 AS e4, newV6.e6 AS e6, e8, newV6.e9 AS e9
FROM newV6, Person vperson2, undirected_Person_knows_Person e8
WHERE e8.Person1id=vperson2.id and e8.Person2id=newV6.vperson3id  and newV6.vperson1id<vperson2.id and vperson2.creationDate <1350150242 and vperson2.birthday <617500800 and vperson2.id<newV6.vperson3id),
newV8 AS (
SELECT newV7.vcountryid AS vcountryid, newV7.vperson2id AS vperson2id, newV7.vperson1id AS vperson1id, newV7.vcity1id AS vcity1id, newV7.e1 AS e1, newV7.vcity3id AS vcity3id, newV7.e3 AS e3, newV7.e4 AS e4, e5.Cityid AS vcity2id, e5, newV7.vperson3id AS vperson3id, newV7.e6 AS e6, newV7.e8 AS e8, newV7.e9 AS e9
FROM newV7, Person_isLocatedIn_City e5
WHERE e5.Personid=newV7.vperson2id ),
newV9 AS (
SELECT newV8.vcountryid AS vcountryid, newV8.vperson2id AS vperson2id, newV8.vperson1id AS vperson1id, newV8.vcity1id AS vcity1id, newV8.e1 AS e1, newV8.vcity2id AS vcity2id, e2, newV8.vcity3id AS vcity3id, newV8.e3 AS e3, newV8.e4 AS e4, newV8.e5 AS e5, newV8.vperson3id AS vperson3id, newV8.e6 AS e6, newV8.e8 AS e8, newV8.e9 AS e9
FROM newV8, City_isPartOf_Country e2
WHERE e2.Cityid=newV8.vcity2id and e2.Countryid=newV8.vcountryid ),
newV10 AS (
SELECT newV9.vcountryid AS vcountryid, newV9.vperson3id AS vperson3id, newV9.vcity1id AS vcity1id, newV9.vperson2id AS vperson2id, newV9.vcity2id AS vcity2id, newV9.vperson1id AS vperson1id, newV9.vcity3id AS vcity3id, newV9.e1 AS e1, newV9.e2 AS e2, newV9.e3 AS e3, newV9.e4 AS e4, newV9.e5 AS e5, newV9.e6 AS e6, e7, newV9.e8 AS e8, newV9.e9 AS e9
FROM newV9, City vcity2, undirected_Person_knows_Person e7
WHERE e7.Person1id=newV9.vperson1id and e7.Person2id=newV9.vperson2id  and vcity2.id = newV9.vcity2id and e1<>e2 and e1<>e3 and e2<>e3 and e4<>e5 and e4<>e6 and e5<>e6 and e7<>e8 and e7<>e9 and e8<>e9)
SELECT count(*) FROM newV10;
```

## Core Components

### 1. Graph Data Structure

The `GraphData` class represents a graph with:
- Vertices with labels and optional filters
- Edges with direction and labels
- Vertex and edge attribute filters

Key operations:
- `getAllSubgraphs()`: Generate all connected subgraphs
- `splitGraph()`: Split graph at a vertex
- `getIntersection()`: Find intersection with another graph

### 2. Query Plan Optimizer

The query plan optimizer uses a dynamic programming approach:
- **SearchPlan**: Find optimal query execution plan
- **JoinSubgraph**: Join two subgraphs
- **ExpandSubgraph**: Expand a subgraph with new vertices/edges
- **ExpandIntoSubgraph**: Expand to form cycles

### 3. Graph Estimator

Uses a 3-level hierarchical cache for accurate estimation:
- **Level 1**: Single vertex statistics
- **Level 2**: Single edge statistics
- **Level 3**: Three-vertex pattern statistics
- **Level 4+**: Graph decomposition and combination

### 4. SQL Generator

Generates optimized SQL queries using:
- **CTEs (Common Table Expressions)**: For intermediate results
- **JOIN hints**: Using `USING JOIN ON` for Neo4j
- **Filter pushdown**: Early application of filters
- **Query plan-based ordering**: Optimal join order

### 5. Cypher Generator

Produces optimized Cypher queries with:
- **WITH clauses**: For intermediate result materialization
- **USING SCAN**: For index scanning
- **USING JOIN ON**: For join optimization
- **Pattern matching**: Efficient graph pattern traversal

## Query Optimization Strategy

The optimizer employs several strategies:

1. **Cost-Based Optimization**: Uses estimated cardinalities to select optimal plans
2. **Early Filter Application**: Pushes filters down in the execution tree
3. **Optimal Join Ordering**: Selects join order to minimize intermediate results
4. **Graph Decomposition**: Splits complex patterns into simpler subpatterns
5. **Cycle Handling**: Special handling for cyclic patterns using EXPAND(INTO) operations
6. **Many-to-One Edge Optimization**: Identifies and optimizes many-to-one relationships

## Configuration

### Application Properties

Configure database connections and settings:

```properties
# Neo4j Configuration
spring.neo4j.uri=bolt://localhost:7687
spring.neo4j.authentication.username=neo4j
spring.neo4j.authentication.password=your_password

# PostgreSQL Configuration
spring.datasource.url=jdbc:postgresql://localhost:5432/your_database
spring.datasource.username=your_username
spring.datasource.password=your_password

# JPA Configuration
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
```

## Testing

Run the test suite:

```bash
mvn test
```

Available test classes:
- `EstimatorTest`: Test subgraph estimation
- `GraphDataTest`: Test graph data structures
- `QueryPlanTest`: Test query plan generation
- `SplitGraphByVertexTest`: Test graph splitting
- `SQLTest`: Test SQL generation

## Performance Considerations

- The optimizer uses a hierarchical cache for fast subgraph estimation
- Query plans are cached to avoid redundant optimization
- Large query graphs are decomposed into smaller subgraphs for efficient processing
- The estimator uses statistical information from the database for accurate cardinality estimation

## Limitations

- Currently optimized for LDBC (Linked Data Benchmark Council) social network benchmark
- Supports specific vertex and edge types defined in the cache files
- Large cycles (>3) may require additional optimization strategies

## Authors

Zhaokang Wang and Yating Zhao (Nanjing University of Aeronautics and Astronautics)
