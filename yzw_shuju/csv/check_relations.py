import os
from neo4j import GraphDatabase

uri = 'neo4j://localhost:7687'
auth = (os.environ.get('NEO4J_USER', 'neo4j'), os.environ.get('NEO4J_PASSWORD', ''))

with GraphDatabase.driver(uri, auth=auth) as driver:
    with driver.session() as session:
        print('=' * 60)
        print('数据库关系检查')
        print('=' * 60)

        # 检查所有关系类型
        print()
        print('1. 检查分数相关的关系类型:')
        result = session.run("""
            MATCH (n)-[r]->(m)
            WHERE type(r) CONTAINS 'SCORE' OR type(r) CONTAINS 'RECORD'
            RETURN type(r) as relationType, count(*) as count
        """)
        for r in result:
            print(f"  关系类型: {r['relationType']}, 数量: {r['count']}")

        # 检查有没有RECORDED_IN关系
        print()
        print('2. 检查 RECORDED_IN 关系:')
        result = session.run("""
            MATCH (ap:AdmissionPlan)-[r:RECORDED_IN]->(sl:ScoreLine)
            RETURN ap.id, sl.score, sl.year LIMIT 5
        """)
        for r in result:
            print(f"  招生计划 {r['ap.id']} -> 分数线 {r['sl.score']}")

        # 检查有没有HAS_SCORE关系
        print()
        print('3. 检查 HAS_SCORE 关系:')
        result = session.run("""
            MATCH (ap:AdmissionPlan)-[r:HAS_SCORE]->(sl:ScoreLine)
            RETURN ap.id, sl.score, sl.year LIMIT 5
        """)
        for r in result:
            print(f"  招生计划 {r['ap.id']} -> 分数线 {r['sl.score']}")

        # 检查分数线的年份分布
        print()
        print('4. 分数线年份分布:')
        result = session.run("""
            MATCH (sl:ScoreLine)
            RETURN sl.year as year, count(*) as count
        """)
        for r in result:
            print(f"  {r['year']}年: {r['count']}条")

        print()
        print('=' * 60)
