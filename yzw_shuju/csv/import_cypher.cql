// ============================================================
// Neo4j Cypher 导入脚本（标准导入入口）
// 数据源：yzw_shuju/cypher/computer_majors_refined.csv
//        → generate_csv.py 生成 yzw_shuju/csv/nodes_*.csv / edges_*.csv
// 执行方式：python scripts/import_yzw_data.py
// 说明：唯一约束由 Neo4jSchemaConfig / 导入脚本统一创建，本文件不再重复建索引
// ============================================================

// ------------------------------
// 第一步：导入节点（6类）
// LOAD CSV WITH HEADERS + MERGE 防重复
// ------------------------------

// 1.1 Province 节点
LOAD CSV WITH HEADERS FROM 'file:///nodes_province.csv' AS line
MERGE (p:Province {name: line.name});

// 1.2 University 节点（name 为业务唯一键，code/level/type/rank 为可选属性）
LOAD CSV WITH HEADERS FROM 'file:///nodes_university.csv' AS line
MERGE (u:University {name: line.name});

// 1.3 Department 节点（uni_dept_id 唯一键）
LOAD CSV WITH HEADERS FROM 'file:///nodes_department.csv' AS line
MERGE (d:Department {uni_dept_id: line.uni_dept_id})
SET d.name = line.name;

// 1.4 Major 节点（code 国家统一专业代码，唯一主键）
LOAD CSV WITH HEADERS FROM 'file:///nodes_major.csv' AS line
MERGE (m:Major {code: line.code})
SET m.name = line.name,
    m.degreeType = line.degreeType;

// 1.5 ExamSubject 节点（4门科目去重建模）
LOAD CSV WITH HEADERS FROM 'file:///nodes_examsubject.csv' AS line
MERGE (e:ExamSubject {name: line.name});

// 1.6 AdmissionPlan 核心节点（id 为字符串业务主键）
LOAD CSV WITH HEADERS FROM 'file:///nodes_admissionplan.csv' AS line
MERGE (ap:AdmissionPlan {id: line.planId})
SET ap.direction     = line.direction,
    ap.studyMode     = line.studyMode,
    ap.examMode      = line.examMode,
    ap.admissionCount = CASE
                          WHEN line.admissionCount IS NOT NULL AND line.admissionCount <> ''
                          THEN toInteger(line.admissionCount)
                          ELSE NULL
                        END,
    ap.tutor         = CASE
                          WHEN line.tutor IS NOT NULL AND line.tutor <> ''
                          THEN line.tutor
                          ELSE NULL
                        END,
    ap.soldierPlan   = line.soldierPlan,
    ap.minorityPlan  = line.minorityPlan;

// ------------------------------
// 第二步：建立关系（8类）
// ------------------------------

// 2.1 University → Province (LOCATED_IN)
LOAD CSV WITH HEADERS FROM 'file:///edges_located_in.csv' AS line
MATCH (u:University {name: line.`:START_ID`})
MATCH (p:Province {name: line.`:END_ID`})
MERGE (u)-[:LOCATED_IN]->(p);

// 2.2 University → Department (HAS_DEPARTMENT)
LOAD CSV WITH HEADERS FROM 'file:///edges_has_department.csv' AS line
MATCH (u:University {name: line.`:START_ID`})
MATCH (d:Department {uni_dept_id: line.`:END_ID`})
MERGE (u)-[:HAS_DEPARTMENT]->(d);

// 2.3 Department → AdmissionPlan (OFFERS)
LOAD CSV WITH HEADERS FROM 'file:///edges_offers.csv' AS line
MATCH (d:Department {uni_dept_id: line.`:START_ID`})
MATCH (ap:AdmissionPlan {id: line.`:END_ID`})
MERGE (d)-[:OFFERS]->(ap);

// 2.4 AdmissionPlan → Major (FOR_MAJOR)
LOAD CSV WITH HEADERS FROM 'file:///edges_for_major.csv' AS line
MATCH (ap:AdmissionPlan {id: line.`:START_ID`})
MATCH (m:Major {code: line.`:END_ID`})
MERGE (ap)-[:FOR_MAJOR]->(m);

// 2.5~2.8 AdmissionPlan → ExamSubject (SUBJECT_1~4)
LOAD CSV WITH HEADERS FROM 'file:///edges_subject_1.csv' AS line
MATCH (ap:AdmissionPlan {id: line.`:START_ID`})
MATCH (e:ExamSubject {name: line.`:END_ID`})
MERGE (ap)-[:SUBJECT_1]->(e);

LOAD CSV WITH HEADERS FROM 'file:///edges_subject_2.csv' AS line
MATCH (ap:AdmissionPlan {id: line.`:START_ID`})
MATCH (e:ExamSubject {name: line.`:END_ID`})
MERGE (ap)-[:SUBJECT_2]->(e);

LOAD CSV WITH HEADERS FROM 'file:///edges_subject_3.csv' AS line
MATCH (ap:AdmissionPlan {id: line.`:START_ID`})
MATCH (e:ExamSubject {name: line.`:END_ID`})
MERGE (ap)-[:SUBJECT_3]->(e);

LOAD CSV WITH HEADERS FROM 'file:///edges_subject_4.csv' AS line
MATCH (ap:AdmissionPlan {id: line.`:START_ID`})
MATCH (e:ExamSubject {name: line.`:END_ID`})
MERGE (ap)-[:SUBJECT_4]->(e);
