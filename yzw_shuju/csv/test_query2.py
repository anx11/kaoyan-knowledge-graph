import os
from neo4j import GraphDatabase
import json

uri = 'neo4j://localhost:7687'
auth = (os.environ.get('NEO4J_USER', 'neo4j'), os.environ.get('NEO4J_PASSWORD', ''))

with GraphDatabase.driver(uri, auth=auth) as driver:
    with driver.session() as session:
        # 模拟后端完整查询
        cypher = """
            MATCH (p:Province)<-[:LOCATED_IN]-(univ:University)-[:HAS_DEPARTMENT]->(d:Department)-[:OFFERS]->(ap:AdmissionPlan)-[:FOR_MAJOR]->(m:Major)
            WHERE p.name CONTAINS $targetProvince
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
        result = session.run(cypher, targetProvince='北京')
        records = list(result)

        print(f"查询到 {len(records)} 条记录")
        print()

        for i, r in enumerate(records):
            print(f"=== 记录 {i+1} ===")
            for key in ['schoolName', 'majorName', 'historyScore', 'collegeName', 'direction']:
                val = r.get(key)
                print(f"  {key}: {val} (type: {type(val).__name__})")
            print()

            # 尝试JSON序列化
            try:
                d = dict(r)
                json_str = json.dumps(d, ensure_ascii=False, default=str)
                print(f"  JSON: {json_str[:200]}...")
            except Exception as e:
                print(f"  JSON错误: {e}")
            print()
