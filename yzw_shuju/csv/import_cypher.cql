// ============================================================
// Neo4j Cypher 导入脚本（Neo4j Browser 中执行）
// 数据源：D:\Code\yzw_shuju\csv\computer_majors_refined.csv
// 设计：星型图模型，以 AdmissionPlan 为核心节点
// ============================================================

// ------------------------------
// 第一步：创建索引（4个高频查询入口）
// ------------------------------

CREATE INDEX FOR (p:Province)    ON (p.name);
CREATE INDEX FOR (u:University)  ON (u.name);
CREATE INDEX FOR (m:Major)      ON (m.code);
CREATE INDEX FOR (e:ExamSubject) ON (e.name);

// ------------------------------
// 第二步：导入节点（6类）
// LOAD CSV WITH HEADERS + MERGE 防重复
// ------------------------------

// 2.1 Province 节点
LOAD CSV WITH HEADERS FROM 'file:///nodes_province.csv' AS line
MERGE (p:Province {name: line.name});

// 2.2 University 节点
LOAD CSV WITH HEADERS FROM 'file:///nodes_university.csv' AS line
MERGE (u:University {name: line.name});

// 2.3 Department 节点（uni_dept_id 唯一键）
LOAD CSV WITH HEADERS FROM 'file:///nodes_department.csv' AS line
MERGE (d:Department {uni_dept_id: line.uni_dept_id})
SET d.name = line.name;

// 2.4 Major 节点（code 国家统一专业代码，唯一主键）
LOAD CSV WITH HEADERS FROM 'file:///nodes_major.csv' AS line
MERGE (m:Major {code: line.code})
SET m.name = line.name,
    m.degreeType = line.degreeType;

// 2.5 ExamSubject 节点（4门科目去重建模）
LOAD CSV WITH HEADERS FROM 'file:///nodes_examsubject.csv' AS line
MERGE (e:ExamSubject {name: line.name});

// 2.6 AdmissionPlan 核心节点（每行 CSV 对应一个节点）
LOAD CSV WITH HEADERS FROM 'file:///nodes_admissionplan.csv' AS line
MERGE (ap:AdmissionPlan {id: line.planId})
SET ap.direction    = line.direction,
    ap.studyMode    = line.studyMode,
    ap.examMode     = line.examMode,
    ap.admissionCount = CASE
                          WHEN line.admissionCount IS NOT NULL AND line.admissionCount <> ''
                          THEN toInteger(line.admissionCount)
                          ELSE NULL
                        END,
    ap.tutor        = CASE
                          WHEN line.tutor IS NOT NULL AND line.tutor <> ''
                          THEN line.tutor
                          ELSE NULL
                        END,
    ap.soldierPlan  = line.soldierPlan,
    ap.minorityPlan = line.minorityPlan;

// ------------------------------
// 第三步：建立关系（7类）
// ------------------------------

// 3.1 University → Province  (LOCATED_IN)
LOAD CSV WITH HEADERS FROM 'file:///edges_located_in.csv' AS line
MATCH (u:University {name: line.`:START_ID`})
MATCH (p:Province   {name: line.`:END_ID`})
MERGE (u)-[:LOCATED_IN]->(p);

// 3.2 University → Department  (HAS_DEPARTMENT)
LOAD CSV WITH HEADERS FROM 'file:///edges_has_department.csv' AS line
MATCH (u:University {name: line.`:START_ID`})
MATCH (d:Department {uni_dept_id: line.`:END_ID`})
MERGE (u)-[:HAS_DEPARTMENT]->(d);

// 3.3 Department → AdmissionPlan  (OFFERS)
LOAD CSV WITH HEADERS FROM 'file:///edges_offers.csv' AS line
MATCH (d:Department {uni_dept_id: line.`:START_ID`})
MATCH (ap:AdmissionPlan {id: line.`:END_ID`})
MERGE (d)-[:OFFERS]->(ap);

// 3.4 AdmissionPlan → Major  (FOR_MAJOR)
LOAD CSV WITH HEADERS FROM 'file:///edges_for_major.csv' AS line
MATCH (ap:AdmissionPlan {id: line.`:START_ID`})
MATCH (m:Major {code: line.`:END_ID`})
MERGE (ap)-[:FOR_MAJOR]->(m);

// 3.5~3.8 AdmissionPlan → ExamSubject  (SUBJECT_1~4)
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

// ------------------------------
// 第四步：验证导入结果（执行后删除）
// ------------------------------
MATCH (p:Province)    RETURN count(p) AS Province;
MATCH (u:University) RETURN count(u) AS University;
MATCH (d:Department) RETURN count(d) AS Department;
MATCH (m:Major)      RETURN count(m) AS Major;
MATCH (e:ExamSubject) RETURN count(e) AS ExamSubject;
MATCH (ap:AdmissionPlan) RETURN count(ap) AS AdmissionPlan;