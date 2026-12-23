import os
from neo4j import GraphDatabase

uri = 'neo4j://localhost:7687'
auth = (os.environ.get('NEO4J_USER', 'neo4j'), os.environ.get('NEO4J_PASSWORD', ''))

with GraphDatabase.driver(uri, auth=auth) as driver:
    with driver.session() as session:
        print('=' * 60)
        print('数据状态检查')
        print('=' * 60)

        # 1. 检查历年分数线关联情况
        print()
        print('1. HAS_SCORE 关系检查:')
        result = session.run("""
            MATCH (ap:AdmissionPlan)-[r:HAS_SCORE]->(sl:ScoreLine)
            RETURN ap.id, sl.score, sl.year LIMIT 5
        """)
        print('  示例数据:')
        for r in result:
            print(f"    招生计划 {r['ap.id']} -> 分数线 {r['sl.score']} (年份:{r['sl.year']})")

        # 2. 检查学校简介
        print()
        print('2. 学校简介检查:')
        result = session.run("""
            MATCH (u:University)
            RETURN u.name, keys(u) as properties
            LIMIT 3
        """)
        for r in result:
            print(f"  {r['u.name']}: {r['properties']}")

        # 3. 检查前端关心的接口 - 获取一个学校的完整信息
        print()
        print('3. 测试学校详情查询 (上海交通大学):')
        result = session.run("""
            MATCH (u:University {name: '上海交通大学'})
            OPTIONAL MATCH (u)-[:LOCATED_IN]->(p:Province)
            OPTIONAL MATCH (u)-[:HAS_DEPARTMENT]->(d:Department)-[:OFFERS]->(ap:AdmissionPlan)-[:FOR_MAJOR]->(m:Major)
            OPTIONAL MATCH (ap)-[:HAS_SCORE]->(sl:ScoreLine)
            RETURN u.name as schoolName,
                   p.name as province,
                   ap.direction as direction,
                   m.name as majorName,
                   sl.score as score,
                   ap.admissionCount as admissionCount
            LIMIT 5
        """)
        for r in result:
            print(f"  学校: {r['schoolName']}, 专业: {r['majorName']}, 方向: {r['direction']}")
            print(f"    分数线: {r['score']}, 招生人数: {r['admissionCount']}")

        print()
        print('=' * 60)
