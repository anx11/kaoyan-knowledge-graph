import os
from neo4j import GraphDatabase

uri = 'neo4j://localhost:7687'
auth = (os.environ.get('NEO4J_USER', 'neo4j'), os.environ.get('NEO4J_PASSWORD', ''))

with GraphDatabase.driver(uri, auth=auth) as driver:
    with driver.session() as session:
        print('=' * 60)
        print('第一步：清空数据库（跳过 DROP INDEXES - Neo4j 5.x 不支持）')
        session.run('MATCH (n) DETACH DELETE n')
        print('  清空完成')

        print()
        print('第二步：创建索引（如果不存在则创建，已有则跳过）')
        for idx_cypher, idx_name in [
            ('CREATE INDEX FOR (p:Province)    ON (p.name)',       'Province.name'),
            ('CREATE INDEX FOR (u:University)  ON (u.name)',      'University.name'),
            ('CREATE INDEX FOR (m:Major)      ON (m.code)',       'Major.code'),
            ('CREATE INDEX FOR (e:ExamSubject) ON (e.name)',     'ExamSubject.name'),
            ('CREATE INDEX FOR (ap:AdmissionPlan) ON (ap.id)',    'AdmissionPlan.id'),
        ]:
            try:
                session.run(idx_cypher)
                print('  创建索引 ' + idx_name + ': OK')
            except Exception as e:
                print('  索引 ' + idx_name + ' 已存在，跳过')

        print()
        print('第三步：导入节点（6类）')

        session.run(
            "LOAD CSV WITH HEADERS FROM 'file:///nodes_province.csv' AS line "
            "MERGE (p:Province {name: line.name})"
        )
        result = session.run("MATCH (p:Province) RETURN count(p) as cnt")
        print('  Province:', result.single()['cnt'])

        session.run(
            "LOAD CSV WITH HEADERS FROM 'file:///nodes_university.csv' AS line "
            "MERGE (u:University {name: line.name})"
        )
        result = session.run("MATCH (u:University) RETURN count(u) as cnt")
        print('  University:', result.single()['cnt'])

        session.run(
            "LOAD CSV WITH HEADERS FROM 'file:///nodes_department.csv' AS line "
            "MERGE (d:Department {uni_dept_id: line.uni_dept_id}) "
            "SET d.name = line.name"
        )
        result = session.run("MATCH (d:Department) RETURN count(d) as cnt")
        print('  Department:', result.single()['cnt'])

        session.run(
            "LOAD CSV WITH HEADERS FROM 'file:///nodes_major.csv' AS line "
            "MERGE (m:Major {code: line.code}) "
            "SET m.name = line.name, m.degreeType = line.degreeType"
        )
        result = session.run("MATCH (m:Major) RETURN count(m) as cnt")
        print('  Major:', result.single()['cnt'])

        session.run(
            "LOAD CSV WITH HEADERS FROM 'file:///nodes_examsubject.csv' AS line "
            "MERGE (e:ExamSubject {name: line.name})"
        )
        result = session.run("MATCH (e:ExamSubject) RETURN count(e) as cnt")
        print('  ExamSubject:', result.single()['cnt'])

        session.run(
            "LOAD CSV WITH HEADERS FROM 'file:///nodes_admissionplan.csv' AS line "
            "MERGE (ap:AdmissionPlan {id: toInteger(line.planId)}) "
            "SET ap._id = toInteger(line._id), "
            "    ap.direction = line.direction, "
            "    ap.studyMode = line.studyMode, "
            "    ap.examMode = line.examMode, "
            "    ap.admissionCount = CASE WHEN line.admissionCount IS NOT NULL AND line.admissionCount <> '' THEN toInteger(line.admissionCount) ELSE NULL END, "
            "    ap.tutor = CASE WHEN line.tutor IS NOT NULL AND line.tutor <> '' THEN line.tutor ELSE NULL END, "
            "    ap.soldierPlan = line.soldierPlan, "
            "    ap.minorityPlan = line.minorityPlan"
        )
        result = session.run("MATCH (ap:AdmissionPlan) RETURN count(ap) as cnt")
        print('  AdmissionPlan:', result.single()['cnt'])

        print()
        print('第四步：导入关系（7类）')
        print('  关键：CSV 列名是 `:START_ID` 和 `:END_ID`，用反引号转义')

        session.run(
            "LOAD CSV WITH HEADERS FROM 'file:///edges_located_in.csv' AS line "
            "MATCH (u:University {name: line.`:START_ID`}) "
            "MATCH (p:Province   {name: line.`:END_ID`}) "
            "MERGE (u)-[:LOCATED_IN]->(p)"
        )
        result = session.run("MATCH ()-[r:LOCATED_IN]->() RETURN count(r) as cnt")
        print('  LOCATED_IN:', result.single()['cnt'])

        session.run(
            "LOAD CSV WITH HEADERS FROM 'file:///edges_has_department.csv' AS line "
            "MATCH (u:University {name: line.`:START_ID`}) "
            "MATCH (d:Department {uni_dept_id: line.`:END_ID`}) "
            "MERGE (u)-[:HAS_DEPARTMENT]->(d)"
        )
        result = session.run("MATCH ()-[r:HAS_DEPARTMENT]->() RETURN count(r) as cnt")
        print('  HAS_DEPARTMENT:', result.single()['cnt'])

        session.run(
            "LOAD CSV WITH HEADERS FROM 'file:///edges_offers.csv' AS line "
            "MATCH (d:Department {uni_dept_id: line.`:START_ID`}) "
            "MATCH (ap:AdmissionPlan {id: toInteger(line.`:END_ID`)}) "
            "MERGE (d)-[:OFFERS]->(ap)"
        )
        result = session.run("MATCH ()-[r:OFFERS]->() RETURN count(r) as cnt")
        print('  OFFERS:', result.single()['cnt'])

        session.run(
            "LOAD CSV WITH HEADERS FROM 'file:///edges_for_major.csv' AS line "
            "MATCH (ap:AdmissionPlan {id: toInteger(line.`:START_ID`)}) "
            "MATCH (m:Major {code: line.`:END_ID`}) "
            "MERGE (ap)-[:FOR_MAJOR]->(m)"
        )
        result = session.run("MATCH ()-[r:FOR_MAJOR]->() RETURN count(r) as cnt")
        print('  FOR_MAJOR:', result.single()['cnt'])

        for i in range(1, 5):
            session.run(
                "LOAD CSV WITH HEADERS FROM 'file:///edges_subject_" + str(i) + ".csv' AS line "
                "MATCH (ap:AdmissionPlan {id: toInteger(line.`:START_ID`)}) "
                "MATCH (e:ExamSubject {name: line.`:END_ID`}) "
                "MERGE (ap)-[r:SUBJECT_" + str(i) + "]->(e)"
            )
            result = session.run("MATCH ()-[r:SUBJECT_" + str(i) + "]->() RETURN count(r) as cnt")
            print('  SUBJECT_' + str(i) + ':', result.single()['cnt'])

        print()
        print('=' * 60)
        print('第五步：验证原始查询（AdmissionPlan -> Major）:')
        result = session.run(
            "MATCH (a:AdmissionPlan)-[:FOR_MAJOR]->(m:Major) "
            "WHERE a._id IN [100011, 100012, 100013] "
            "RETURN a._id, a.direction, m.code, m.name"
        )
        for r in result:
            print('  _id=' + str(r['a._id']) + ', direction=' + str(r['a.direction']) +
                  ', major=' + str(r['m.code']) + ' ' + str(r['m.name']))

        print()
        print('=' * 60)
        print('验证完整路径 (University -> Department -> AdmissionPlan -> Major)')
        result = session.run(
            "MATCH (u:University)-[:HAS_DEPARTMENT]->(d:Department)-[:OFFERS]->(a:AdmissionPlan)-[:FOR_MAJOR]->(m:Major) "
            "WHERE a._id IN [100011] "
            "RETURN u.name as uni, d.name as dept, a.direction as direction, m.code as mcode, m.name as mname LIMIT 3"
        )
        for r in result:
            print('  ' + str(r['uni']) + ' -> ' + str(r['dept']) + ' -> ' +
                  str(r['direction']) + ' -> ' + str(r['mcode']) + ' ' + str(r['mname']))

        print()
        print('全部验证完成！')
