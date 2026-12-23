import os
from neo4j import GraphDatabase
import json

uri = 'neo4j://localhost:7687'
auth = (os.environ.get('NEO4J_USER', 'neo4j'), os.environ.get('NEO4J_PASSWORD', ''))

with GraphDatabase.driver(uri, auth=auth) as driver:
    with driver.session() as session:
        print('=' * 60)
        print('调试推荐查询')
        print('=' * 60)

        # 1. 检查北京有多少学校
        print()
        print('1. 检查北京的学校:')
        result = session.run("""
            MATCH (u:University)-[:LOCATED_IN]->(p:Province)
            WHERE p.name CONTAINS '北京'
            RETURN u.name, p.name LIMIT 5
        """)
        for r in result:
            print(f"  {r['u.name']} - {r['p.name']}")

        # 2. 检查学校有哪些属性
        print()
        print('2. 检查学校节点属性:')
        result = session.run("""
            MATCH (u:University)
            RETURN u.name, keys(u) as properties
            LIMIT 2
        """)
        for r in result:
            print(f"  {r['u.name']}: {r['properties']}")

        # 3. 检查是否有HAS_SCORE关系
        print()
        print('3. 检查 HAS_SCORE 关系:')
        result = session.run("""
            MATCH (ap:AdmissionPlan)-[r:HAS_SCORE]->(sl:ScoreLine)
            RETURN ap.id, sl.score LIMIT 5
        """)
        for r in result:
            print(f"  AdmissionPlan {r['ap.id']} -> Score {r['sl.score']}")

        # 4. 模拟完整查询
        print()
        print('4. 测试完整推荐查询:')
        cypher = """
            MATCH (p:Province)<-[:LOCATED_IN]-(univ:University)-[:HAS_DEPARTMENT]->(d:Department)-[:OFFERS]->(ap:AdmissionPlan)-[:FOR_MAJOR]->(m:Major)
            WHERE p.name CONTAINS '北京'
            OPTIONAL MATCH (ap)-[:SUBJECT_1]->(s1:ExamSubject)
            OPTIONAL MATCH (ap)-[:SUBJECT_2]->(s2:ExamSubject)
            OPTIONAL MATCH (ap)-[:SUBJECT_3]->(s3:ExamSubject)
            OPTIONAL MATCH (ap)-[:SUBJECT_4]->(s4:ExamSubject)
            OPTIONAL MATCH (ap)-[:HAS_SCORE]->(sl:ScoreLine)
            RETURN univ.name AS schoolName,
                   univ.level AS level,
                   d.name AS collegeName,
                   m.name AS majorName,
                   ap.direction AS direction,
                   sl.score AS historyScore,
                   ap.admissionCount AS admissionCount
            LIMIT 3
        """
        result = session.run(cypher)
        for r in result:
            print(f"  学校: {r['schoolName']}, 方向: {r['majorName']}, 分数: {r['historyScore']}")

        print()
        print('=' * 60)
