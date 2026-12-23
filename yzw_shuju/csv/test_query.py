import os
from neo4j import GraphDatabase

uri = 'neo4j://localhost:7687'
auth = (os.environ.get('NEO4J_USER', 'neo4j'), os.environ.get('NEO4J_PASSWORD', ''))

with GraphDatabase.driver(uri, auth=auth) as driver:
    with driver.session() as session:
        # 测试完整查询
        cypher = """
            MATCH (p:Province)<-[:LOCATED_IN]-(univ:University)-[:HAS_DEPARTMENT]->(d:Department)-[:OFFERS]->(ap:AdmissionPlan)-[:FOR_MAJOR]->(m:Major)
            WHERE p.name CONTAINS '北京'
            OPTIONAL MATCH (ap)-[:SUBJECT_1]->(s1:ExamSubject)
            OPTIONAL MATCH (ap)-[:SUBJECT_2]->(s2:ExamSubject)
            OPTIONAL MATCH (ap)-[:SUBJECT_3]->(s3:ExamSubject)
            OPTIONAL MATCH (ap)-[:SUBJECT_4]->(s4:ExamSubject)
            OPTIONAL MATCH (ap)-[:HAS_SCORE]->(sl:ScoreLine)
            RETURN univ.name AS schoolName,
                   p.name AS location,
                   univ.level AS level,
                   d.name AS collegeName,
                   m.name AS majorName,
                   m.code AS majorCode,
                   m.degreeType AS degreeType,
                   ap.direction AS direction,
                   ap.studyMode AS studyMode,
                   ap.admissionCount AS admissionCount,
                   ap.tutors AS tutors,
                   s1.name AS subject1,
                   s2.name AS subject2,
                   s3.name AS subject3,
                   s4.name AS subject4,
                   sl.score AS historyScore,
                   false AS isFavorite,
                   univ.name + ':::' + d.name + ':::' + m.name + ':::' + coalesce(ap.direction, '') AS planKey
            LIMIT 3
        """
        result = session.run(cypher)
        print("=== 测试查询结果 ===")
        for r in result:
            print(f"学校: {r['schoolName']}")
            print(f"  专业: {r['majorName']}")
            print(f"  分数: {r['historyScore']}")
            print()
