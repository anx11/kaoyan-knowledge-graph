import os
from neo4j import GraphDatabase

uri = 'neo4j://localhost:7687'
auth = (os.environ.get('NEO4J_USER', 'neo4j'), os.environ.get('NEO4J_PASSWORD', ''))

with GraphDatabase.driver(uri, auth=auth) as driver:
    with driver.session() as session:
        print('=' * 60)
        print('导入 HAS_SCORE 关系和学校简介数据')
        print('=' * 60)

        # 1. 创建 ScoreLine 节点和 HAS_SCORE 关系
        print()
        print('第一步：导入 ScoreLine 节点')
        session.run("""
            LOAD CSV WITH HEADERS FROM 'file:///nodes_scoreline.csv' AS line
            MERGE (sl:ScoreLine {name: line._id})
            SET sl.score = toInteger(line.score),
                sl.year = toInteger(line.year),
                sl.type = line.type,
                sl.level = line.level
        """)
        result = session.run("MATCH (sl:ScoreLine) RETURN count(sl) as cnt")
        print('  ScoreLine 节点数:', result.single()['cnt'])

        print()
        print('第二步：导入 HAS_SCORE 关系')
        session.run("""
            LOAD CSV WITH HEADERS FROM 'file:///edges_has_scoreline.csv' AS line
            MATCH (ap:AdmissionPlan {id: toInteger(line.`:START_ID`)})
            MATCH (sl:ScoreLine {name: line.`:END_ID`})
            MERGE (ap)-[:HAS_SCORE]->(sl)
        """)
        result = session.run("MATCH ()-[r:HAS_SCORE]->() RETURN count(r) as cnt")
        print('  HAS_SCORE 关系数:', result.single()['cnt'])

        # 2. 检查学校简介 - 看学校节点有哪些属性
        print()
        print('第三步：检查学校节点属性')
        result = session.run("""
            MATCH (u:University)
            RETURN u.name, keys(u) as properties
            LIMIT 3
        """)
        for r in result:
            print(f"  学校: {r['u.name']}, 属性: {r['properties']}")

        print()
        print('=' * 60)
        print('导入完成！')
        print('=' * 60)
