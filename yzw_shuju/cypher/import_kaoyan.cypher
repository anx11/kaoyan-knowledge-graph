// ============================================================
// Neo4j 考研数据库导入脚本
// 数据源：computer_majors_refined.csv
// 设计：星型图模型，以 AdmissionPlan 为核心节点
// ============================================================

// ------------------------------
// 1. 创建索引（高频查询入口）
// ------------------------------
CREATE INDEX FOR (p:Province) ON (p.name);
CREATE INDEX FOR (u:University) ON (u.name);
CREATE INDEX FOR (m:Major) ON (m.code);
CREATE INDEX FOR (e:ExamSubject) ON (e.name);

// ------------------------------
// 2. 导入节点：Province、University、Department、Major、ExamSubject
// 使用 MERGE 确保唯一性，防止重复导入
// ------------------------------

// 省份节点
LOAD CSV WITH HEADERS FROM 'file:///computer_majors_refined.csv' AS line
MERGE (p:Province {name: line.省份});


// 高校节点（名称唯一）
LOAD CSV WITH HEADERS FROM 'file:///computer_majors_refined.csv' AS line
MERGE (u:University {name: line.学校名称});

// 高校 → 省份 关系
LOAD CSV WITH HEADERS FROM 'file:///computer_majors_refined.csv' AS line
MATCH (u:University {name: line.学校名称})
MATCH (p:Province {name: line.省份})
MERGE (u)-[:LOCATED_IN]->(p);

// 院系节点（uni_dept_id = 学校名_院系名，防止同名冲突）
LOAD CSV WITH HEADERS FROM 'file:///computer_majors_refined.csv' AS line
MERGE (d:Department {uni_dept_id: line.学校名称 + '_' + line.院系})
SET d.name = line.院系;

// 高校 → 院系 关系
LOAD CSV WITH HEADERS FROM 'file:///computer_majors_refined.csv' AS line
MATCH (u:University {name: line.学校名称})
MATCH (d:Department {uni_dept_id: line.学校名称 + '_' + line.院系})
MERGE (u)-[:HAS_DEPARTMENT]->(d);

// 专业节点（code 为国家统一专业代码，唯一主键）
LOAD CSV WITH HEADERS FROM 'file:///computer_majors_refined.csv' AS line
MERGE (m:Major {code: line.专业代码})
SET m.name = line.专业名称,
    m.degreeType = line.学位类型;

// 考试科目节点（4门统一建模去重）
LOAD CSV WITH HEADERS FROM 'file:///computer_majors_refined.csv' AS line
MERGE (s1:ExamSubject {name: line.考试科目1})
MERGE (s2:ExamSubject {name: line.考试科目2})
MERGE (s3:ExamSubject {name: line.考试科目3})
MERGE (s4:ExamSubject {name: line.考试科目4});

// ------------------------------
// 3. 导入 AdmissionPlan 核心节点
// 每行 CSV 对应一个招生计划
// 处理空值字段（导师、拟招生人数等）
// ------------------------------

LOAD CSV WITH HEADERS FROM 'file:///computer_majors_refined.csv' AS line

// 创建AdmissionPlan节点，id 取 CSV 第一列
MERGE (ap:AdmissionPlan {id: toInteger(line.id)})
SET ap.direction    = line.研究方向,
    ap.studyMode    = line.学习模式,
    ap.examMode     = line.考试方式,
    ap.admissionCount = CASE
                          WHEN line.拟招生人数 IS NOT NULL AND line.拟招生人数 <> ''
                          THEN toInteger(line.拟招生人数)
                          ELSE NULL
                        END,
    ap.tutor        = CASE
                          WHEN line.导师 IS NOT NULL AND line.导师 <> ''
                          THEN line.导师
                          ELSE NULL
                        END,
    ap.soldierPlan  = line.退役大学生士兵专项计划,
    ap.minorityPlan = line.少数民族高层次骨干计划;

// ------------------------------
// 4. 建立所有关系
// ------------------------------

// 院系 → 招生计划
LOAD CSV WITH HEADERS FROM 'file:///computer_majors_refined.csv' AS line
MATCH (d:Department {uni_dept_id: line.学校名称 + '_' + line.院系})
MATCH (ap:AdmissionPlan {id: toInteger(line.id)})
MERGE (d)-[:OFFERS]->(ap);

// 招生计划 → 专业
LOAD CSV WITH HEADERS FROM 'file:///computer_majors_refined.csv' AS line
MATCH (ap:AdmissionPlan {id: toInteger(line.id)})
MATCH (m:Major {code: line.专业代码})
MERGE (ap)-[:FOR_MAJOR]->(m);

// 招生计划 → 考试科目 1/2/3/4
LOAD CSV WITH HEADERS FROM 'file:///computer_majors_refined.csv' AS line
MATCH (ap:AdmissionPlan {id: toInteger(line.id)})
MATCH (s1:ExamSubject {name: line.考试科目1})
MERGE (ap)-[:SUBJECT_1]->(s1);

LOAD CSV WITH HEADERS FROM 'file:///computer_majors_refined.csv' AS line
MATCH (ap:AdmissionPlan {id: toInteger(line.id)})
MATCH (s2:ExamSubject {name: line.考试科目2})
MERGE (ap)-[:SUBJECT_2]->(s2);

LOAD CSV WITH HEADERS FROM 'file:///computer_majors_refined.csv' AS line
MATCH (ap:AdmissionPlan {id: toInteger(line.id)})
MATCH (s3:ExamSubject {name: line.考试科目3})
MERGE (ap)-[:SUBJECT_3]->(s3);

LOAD CSV WITH HEADERS FROM 'file:///computer_majors_refined.csv' AS line
MATCH (ap:AdmissionPlan {id: toInteger(line.id)})
MATCH (s4:ExamSubject {name: line.考试科目4})
MERGE (ap)-[:SUBJECT_4]->(s4);

// ------------------------------
// 5. 验证导入结果（可选）
// ------------------------------
// MATCH (p:Province) RETURN count(p) AS provinceCount;
// MATCH (u:University) RETURN count(u) AS universityCount;
// MATCH (d:Department) RETURN count(d) AS departmentCount;
// MATCH (m:Major) RETURN count(m) AS majorCount;
// MATCH (e:ExamSubject) RETURN count(e) AS examSubjectCount;
// MATCH (ap:AdmissionPlan) RETURN count(ap) AS admissionPlanCount;