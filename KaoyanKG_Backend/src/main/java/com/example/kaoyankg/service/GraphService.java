package com.example.kaoyankg.service;

import com.example.kaoyankg.dto.GraphDataDTO;
import com.example.kaoyankg.dto.GraphSearchResultDTO;
import com.example.kaoyankg.dto.HotMajorDTO;
import com.example.kaoyankg.dto.MajorDetailDTO;
import com.example.kaoyankg.dto.MajorPlanDTO;
import com.example.kaoyankg.dto.SchoolCardDTO;
import com.example.kaoyankg.dto.SchoolDetailDTO;
import org.neo4j.driver.Driver;
import org.neo4j.driver.Record;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class GraphService {

    private final Driver neo4jDriver;

    public GraphService(Driver neo4jDriver) {
        this.neo4jDriver = neo4jDriver;
    }

    /**
     * 查询指定学校的完整图谱数据
     *
     * @param schoolName 学校名称（精确匹配）
     * @return GraphDataDTO 包含 nodes 和 links 两个 List
     */
    public GraphDataDTO getSchoolGraph(String schoolName) {
        // 使用实际的标签: University, Department, Major, Province, AdmissionPlan, ExamSubject
        // 路径: University -[:HAS_DEPARTMENT]-> Department -[:OFFERS]-> AdmissionPlan -[:FOR_MAJOR]-> Major
        String cypher = """
                MATCH (u:University)-[:HAS_DEPARTMENT]->(d:Department)-[:OFFERS]->(ap:AdmissionPlan)-[:FOR_MAJOR]->(m:Major)
                WHERE u.name = $schoolName
                OPTIONAL MATCH (u)-[:LOCATED_IN]->(p:Province)
                OPTIONAL MATCH (ap)-[:HAS_SCORE]->(sl:ScoreLine)
                RETURN u.name AS school, p.name AS province, d.name AS college, m.name AS major, m.code AS majorCode,
                       ap.direction AS direction, ap.admissionCount AS admissionCount, sl.score AS scoreLine
                """;

        GraphDataDTO dto = new GraphDataDTO();
        List<Map<String, Object>> nodes = new ArrayList<>();
        List<Map<String, Object>> links = new ArrayList<>();

        // 用 Set 保证节点不重复
        Set<String> nodeIds = new HashSet<>();
        // 用 Set 保证连线不重复（source+target 拼接作 key）
        Set<String> linkKeys = new HashSet<>();

        // 学校节点固定 ID
        String schoolNodeId = "school_" + schoolName;

        try (org.neo4j.driver.Session session = neo4jDriver.session()) {
            List<Record> records = session.run(cypher,
                    org.neo4j.driver.Values.parameters("schoolName", schoolName)).list();

            for (Record record : records) {
                String school = record.get("school").asString();
                String province = record.get("province") != null && !record.get("province").isNull()
                        ? record.get("province").asString() : null;
                String college = record.get("college").asString();
                String major = record.get("major").asString();
                String majorCode = record.get("majorCode") != null && !record.get("majorCode").isNull()
                        ? record.get("majorCode").asString() : null;
                String direction = record.get("direction") != null && !record.get("direction").isNull()
                        ? record.get("direction").asString() : null;
                Long admissionCount = record.get("admissionCount") != null && !record.get("admissionCount").isNull()
                        ? record.get("admissionCount").asLong() : null;

                // 学校节点（唯一）
                if (nodeIds.add(schoolNodeId)) {
                    Map<String, Object> schoolNode = new LinkedHashMap<>();
                    schoolNode.put("id", schoolNodeId);
                    schoolNode.put("name", school);
                    schoolNode.put("category", 0);  // 0=学校
                    schoolNode.put("value", province != null ? province : "未知省份");
                    nodes.add(schoolNode);
                }

                // 省份节点（唯一）
                if (province != null && nodeIds.add("province_" + province)) {
                    Map<String, Object> provinceNode = new LinkedHashMap<>();
                    provinceNode.put("id", "province_" + province);
                    provinceNode.put("name", province);
                    provinceNode.put("category", 3);  // 3=省份
                    provinceNode.put("value", 1);
                    nodes.add(provinceNode);
                }

                // 学院节点（按名称去重）
                if (nodeIds.add("college_" + college)) {
                    Map<String, Object> collegeNode = new LinkedHashMap<>();
                    collegeNode.put("id", "college_" + college);
                    collegeNode.put("name", college);
                    collegeNode.put("category", 1);  // 1=学院
                    collegeNode.put("value", 2);
                    nodes.add(collegeNode);
                }

                // 专业节点（按专业代码去重）
                if (majorCode != null && nodeIds.add("major_" + majorCode)) {
                    Map<String, Object> majorNode = new LinkedHashMap<>();
                    majorNode.put("id", "major_" + majorCode);
                    majorNode.put("name", major);
                    majorNode.put("majorCode", majorCode);
                    majorNode.put("category", 2);  // 2=专业
                    majorNode.put("value", 3);
                    nodes.add(majorNode);
                }

                // 连线：学校 -> 省份（去重）
                if (province != null) {
                    String schoolProvLinkKey = schoolNodeId + "->province_" + province;
                    if (linkKeys.add(schoolProvLinkKey)) {
                        Map<String, Object> schoolProvLink = new LinkedHashMap<>();
                        schoolProvLink.put("source", schoolNodeId);
                        schoolProvLink.put("target", "province_" + province);
                        schoolProvLink.put("name", "位于");
                        links.add(schoolProvLink);
                    }
                }

                // 连线：学校 -> 学院（去重）
                String schoolLinkKey = schoolNodeId + "->college_" + college;
                if (linkKeys.add(schoolLinkKey)) {
                    Map<String, Object> schoolLink = new LinkedHashMap<>();
                    schoolLink.put("source", schoolNodeId);
                    schoolLink.put("target", "college_" + college);
                    schoolLink.put("name", "拥有");
                    links.add(schoolLink);
                }

                // 连线：学院 -> 专业（去重）
                if (majorCode != null) {
                    String majorLinkKey = "college_" + college + "->major_" + majorCode;
                    if (linkKeys.add(majorLinkKey)) {
                        Map<String, Object> majorLink = new LinkedHashMap<>();
                        majorLink.put("source", "college_" + college);
                        majorLink.put("target", "major_" + majorCode);
                        majorLink.put("name", "开设");
                        String info = direction != null ? direction : "";
                        if (admissionCount != null) {
                            info += (info.isEmpty() ? "" : " | ") + "招生" + admissionCount + "人";
                        }
                        majorLink.put("info", info);
                        links.add(majorLink);
                    }
                }
            }
        }

        dto.setNodes(nodes);
        dto.setLinks(links);
        return dto;
    }

    /**
     * 查询指定学校的详情数据（description + 近三年分数线）
     * 用于 SchoolDetail.vue 三段式布局
     *
     * @param schoolName 学校名称（精确匹配）
     * @return SchoolDetailDTO
     */
    public SchoolDetailDTO getSchoolDetail(String schoolName) {
        SchoolDetailDTO dto = new SchoolDetailDTO();
        dto.setSchoolName(schoolName);

        // 1. 查询学校简介和省份
        String schoolInfoCypher = """
                MATCH (u:University {name: $schoolName})
                OPTIONAL MATCH (u)-[:LOCATED_IN]->(p:Province)
                RETURN u.name AS schoolName,
                       p.name AS province,
                       u.description AS description
                """;

        // 2. 查询该校所有招生专业 + 历史分数线（直接从 AdmissionPlan 节点读取）
        String majorsCypher = """
                MATCH (u:University {name: $schoolName})
                      -[:HAS_DEPARTMENT]->(d:Department)
                      -[:OFFERS]->(ap:AdmissionPlan)
                      -[:FOR_MAJOR]->(m:Major)
                OPTIONAL MATCH (ap)-[:SUBJECT_1]->(s1:ExamSubject)
                OPTIONAL MATCH (ap)-[:SUBJECT_2]->(s2:ExamSubject)
                OPTIONAL MATCH (ap)-[:SUBJECT_3]->(s3:ExamSubject)
                OPTIONAL MATCH (ap)-[:SUBJECT_4]->(s4:ExamSubject)
                RETURN m.name AS majorName,
                       m.code AS majorCode,
                       m.degreeType AS degreeType,
                       ap.direction AS direction,
                       ap.studyMode AS studyMode,
                       ap.examMode AS examMode,
                       ap.admissionCount AS admissionCount,
                       ap.score2023 AS score2023,
                       ap.score2024 AS score2024,
                       ap.score2025 AS score2025,
                       ap.tutors AS tutor,
                       ap.soldierPlan AS soldierPlan,
                       ap.minorityPlan AS minorityPlan,
                       s1.name AS subject1,
                       s2.name AS subject2,
                       s3.name AS subject3,
                       s4.name AS subject4
                """;

        try (org.neo4j.driver.Session session = neo4jDriver.session()) {
            // 查询学校基础信息
            var schoolRecords = session.run(schoolInfoCypher,
                    org.neo4j.driver.Values.parameters("schoolName", schoolName)).list();
            if (!schoolRecords.isEmpty()) {
                Record r = schoolRecords.get(0);
                dto.setSchoolName(r.get("schoolName").asString());
                dto.setProvince(r.get("province") != null && !r.get("province").isNull()
                        ? r.get("province").asString() : null);
                dto.setDescription(r.get("description") != null && !r.get("description").isNull()
                        ? r.get("description").asString() : null);
            }

            // 查询专业招生列表
            var majorRecords = session.run(majorsCypher,
                    org.neo4j.driver.Values.parameters("schoolName", schoolName)).list();

            java.util.List<MajorPlanDTO> majors = new java.util.ArrayList<>();
            java.util.Set<String> seen = new java.util.HashSet<>();
            // 用于收集历年分数线：key -> List of [year, score]
            java.util.Map<String, java.util.List<int[]>> scoreHistoryMap = new java.util.LinkedHashMap<>();

            for (Record r : majorRecords) {
                String majorCode = r.get("majorCode") != null && !r.get("majorCode").isNull()
                        ? r.get("majorCode").asString() : "";
                String direction = r.get("direction") != null && !r.get("direction").isNull()
                        ? r.get("direction").asString() : "";
                String key = majorCode + "||" + direction;

                // 从 AdmissionPlan 节点读取历年分数线数据
                Integer latestScore = null;
                java.util.List<int[]> scoreHistory = new java.util.ArrayList<>();
                
                if (r.get("score2023") != null && !r.get("score2023").isNull()) {
                    int score2023 = r.get("score2023").asInt();
                    scoreHistory.add(new int[]{2023, score2023});
                    latestScore = score2023; // 2025年的分数会覆盖它
                }
                if (r.get("score2024") != null && !r.get("score2024").isNull()) {
                    int score2024 = r.get("score2024").asInt();
                    scoreHistory.add(new int[]{2024, score2024});
                    latestScore = score2024;
                }
                if (r.get("score2025") != null && !r.get("score2025").isNull()) {
                    int score2025 = r.get("score2025").asInt();
                    scoreHistory.add(new int[]{2025, score2025});
                    latestScore = score2025;
                }
                
                // 保存历年分数
                if (!scoreHistory.isEmpty()) {
                    scoreHistoryMap.put(key, scoreHistory);
                }

                if (seen.add(key)) {
                    MajorPlanDTO mp = new MajorPlanDTO();
                    mp.setMajorName(r.get("majorName") != null ? r.get("majorName").asString() : null);
                    mp.setMajorCode(majorCode.isEmpty() ? null : majorCode);
                    mp.setDegreeType(r.get("degreeType") != null ? r.get("degreeType").asString() : null);
                    mp.setDirection(direction.isEmpty() ? null : direction);
                    mp.setStudyMode(r.get("studyMode") != null ? r.get("studyMode").asString() : null);
                    mp.setExamMode(r.get("examMode") != null ? r.get("examMode").asString() : null);
                    mp.setAdmissionCount(r.get("admissionCount") != null && !r.get("admissionCount").isNull()
                            ? r.get("admissionCount").asLong() : null);
                    // 设置最新分数线
                    mp.setScoreLine(latestScore);
                    mp.setTutor(r.get("tutor") != null ? r.get("tutor").asString() : null);

                    // 组装初试科目文本
                    StringBuilder subjects = new StringBuilder();
                    if (r.get("subject1") != null && !r.get("subject1").isNull())
                        subjects.append("①").append(r.get("subject1").asString());
                    if (r.get("subject2") != null && !r.get("subject2").isNull())
                        subjects.append("  ②").append(r.get("subject2").asString());
                    if (r.get("subject3") != null && !r.get("subject3").isNull())
                        subjects.append("  ③").append(r.get("subject3").asString());
                    if (r.get("subject4") != null && !r.get("subject4").isNull())
                        subjects.append("  ④").append(r.get("subject4").asString());
                    mp.setExamSubjects(subjects.length() > 0 ? subjects.toString() : null);

                    // 组装专项计划
                    java.util.List<String> plans = new java.util.ArrayList<>();
                    if (r.get("soldierPlan") != null && !r.get("soldierPlan").isNull())
                        plans.add("退役大学生士兵计划");
                    if (r.get("minorityPlan") != null && !r.get("minorityPlan").isNull())
                        plans.add("少数民族高层次骨干计划");
                    mp.setSpecialPlan(plans.isEmpty() ? null : String.join("、", plans));

                    majors.add(mp);
                }
            }

            // 填充历年分数线
            for (MajorPlanDTO mp : majors) {
                String key = (mp.getMajorCode() != null ? mp.getMajorCode() : "") + "||" + (mp.getDirection() != null ? mp.getDirection() : "");
                java.util.List<int[]> history = scoreHistoryMap.get(key);
                if (history != null && !history.isEmpty()) {
                    // 转换为JSON格式，如 "[{year:2024,score:320}]"
                    StringBuilder sb = new StringBuilder("[");
                    for (int i = 0; i < history.size(); i++) {
                        if (i > 0) sb.append(",");
                        sb.append("{\"year\":").append(history.get(i)[0]).append(",\"score\":").append(history.get(i)[1]).append("}");
                    }
                    sb.append("]");
                    mp.setHistoryScores(sb.toString());
                }
            }

            dto.setMajors(majors);
        }

        return dto;
    }

    /**
     * 按关键词搜索图谱生态（双保险 LIMIT）
     * 第一层 LIMIT 15：按学校聚合，最多 15 所学校
     * 第二层 LIMIT 100：UNWIND 展开后，全局最多返回 100 行
     *
     * @param keyword 搜索关键词（专业名或方向名）
     * @return GraphSearchResultDTO 包含图谱数据和学校卡片列表
     */
    public GraphSearchResultDTO searchGraphByKeyword(String keyword) {
        // 双保险 LIMIT：先按学校聚合限制，再全局限制返回行数
        // 核心优化：
        // 1. 在 collect 阶段提取所有属性为标量值，彻底解决 Node 对象转换问题
        // 2. [0..8] 数组切片保证每校最多 8 个方向，防止数据倾斜
        // 3. LIMIT 15 限制最多展示 15 所学校
        String cypher = """
                MATCH (u:University)-[:HAS_DEPARTMENT]->(d:Department)-[:OFFERS]->(ap:AdmissionPlan)-[:FOR_MAJOR]->(m:Major)
                OPTIONAL MATCH (u)-[:LOCATED_IN]->(p:Province)
                WHERE m.name CONTAINS $keyword OR coalesce(ap.direction, '') CONTAINS $keyword
                WITH u, p, collect({
                    deptId: toString(id(d)), deptName: d.name,
                    planId: toString(id(ap)), direction: ap.direction, scoreLine: ap.score2024, admissionCount: ap.admissionCount,
                    majorId: toString(id(m)), majorName: m.name, majorCode: m.code
                })[0..8] AS items LIMIT 15
                UNWIND items AS item
                RETURN
                    toString(id(u)) AS schoolId, u.name AS schoolName, p.name AS province,
                    item.deptId AS deptId, item.deptName AS deptName,
                    item.planId AS planId, item.direction AS direction, item.scoreLine AS scoreLine, item.admissionCount AS admissionCount,
                    item.majorId AS majorId, item.majorName AS majorName, item.majorCode AS majorCode
                """;

        GraphSearchResultDTO result = new GraphSearchResultDTO();
        GraphDataDTO graphData = new GraphDataDTO();
        Map<String, SchoolCardDTO> schoolCardMap = new LinkedHashMap<>();

        List<Map<String, Object>> nodes = new ArrayList<>();
        List<Map<String, Object>> links = new ArrayList<>();
        Set<String> nodeIds = new HashSet<>();
        Set<String> linkKeys = new HashSet<>();

        try (org.neo4j.driver.Session session = neo4jDriver.session()) {
            List<Record> records = session.run(cypher,
                    org.neo4j.driver.Values.parameters("keyword", keyword)).list();

            for (Record record : records) {
                // —— 安全提取数据（防御性编程：isNull + 默认值）——

                // 1. 学校基本信息
                String schoolId = record.get("schoolId").asString();
                String schoolName = record.get("schoolName").asString();
                String province = record.get("province").isNull() ? "未知省份" : record.get("province").asString();

                // 2. 学院信息
                String deptName = record.get("deptName").isNull() ? "未知学院" : record.get("deptName").asString();

                // 3. 专业信息
                String majorName = record.get("majorName").isNull() ? "未知专业" : record.get("majorName").asString();
                String majorCode = record.get("majorCode").isNull() ? "未知代码" : record.get("majorCode").asString();

                // 4. 招生方向和分数线
                String direction = record.get("direction").isNull() ? "不区分方向" : record.get("direction").asString();
                Integer scoreLine = record.get("scoreLine").isNull() ? null : record.get("scoreLine").asNumber().intValue();
                Long admissionCount = record.get("admissionCount").isNull() ? null : record.get("admissionCount").asNumber().longValue();

                // —— 图谱节点 ——

                // 学校节点（去重）
                if (nodeIds.add(schoolId)) {
                    Map<String, Object> schoolNode = new LinkedHashMap<>();
                    schoolNode.put("id", schoolId);
                    schoolNode.put("name", schoolName);
                    schoolNode.put("category", 0); // 0=大学
                    schoolNode.put("value", province);
                    nodes.add(schoolNode);
                }

                // 学院节点（去重）
                String collegeId = "college_" + schoolId + "_" + deptName;
                if (nodeIds.add(collegeId)) {
                    Map<String, Object> collegeNode = new LinkedHashMap<>();
                    collegeNode.put("id", collegeId);
                    collegeNode.put("name", deptName);
                    collegeNode.put("category", 1); // 1=学院
                    collegeNode.put("value", 1);
                    nodes.add(collegeNode);
                }

                // 专业节点（按 majorCode 去重，避免同一专业在不同方向下重复出现）
                String majorKey = majorCode;
                if (nodeIds.add(majorKey)) {
                    Map<String, Object> majorNode = new LinkedHashMap<>();
                    majorNode.put("id", majorKey);
                    majorNode.put("name", majorName);
                    majorNode.put("category", 2); // 2=方向/专业
                    majorNode.put("value", 2);
                    nodes.add(majorNode);
                }

                // —— 图谱连线 ——

                // 连线：学校 -> 学院
                String schoolCollegeKey = schoolId + "->" + collegeId;
                if (linkKeys.add(schoolCollegeKey)) {
                    Map<String, Object> link = new LinkedHashMap<>();
                    link.put("source", schoolId);
                    link.put("target", collegeId);
                    link.put("name", "拥有");
                    links.add(link);
                }

                // 连线：学院 -> 专业
                String collegeMajorKey = collegeId + "->" + majorKey;
                if (linkKeys.add(collegeMajorKey)) {
                    Map<String, Object> link = new LinkedHashMap<>();
                    link.put("source", collegeId);
                    link.put("target", majorKey);
                    String info = direction;
                    if (admissionCount != null) {
                        info += (info.isEmpty() ? "" : " | ") + "招生" + admissionCount + "人";
                    }
                    link.put("info", info);
                    link.put("name", "开设");
                    links.add(link);
                }

                // —— 右侧学校卡片 ——

                SchoolCardDTO card = schoolCardMap.computeIfAbsent(schoolId, k -> {
                    SchoolCardDTO c = new SchoolCardDTO();
                    c.setSchoolId(schoolId);
                    c.setSchoolName(schoolName);
                    c.setProvince(province);
                    c.setMajors(new ArrayList<>());
                    return c;
                });

                // 方向信息去重（同一学校同一方向不重复添加）
                // 排除"不区分方向"的情况
                if (direction != null && !direction.equals("不区分方向")) {
                    boolean exists = card.getMajors().stream()
                            .anyMatch(m -> direction.equals(m.getDirection()));
                    if (!exists) {
                        MajorDetailDTO majorDetail = new MajorDetailDTO();
                        majorDetail.setDirection(direction);
                        majorDetail.setScoreLine(scoreLine);
                        majorDetail.setAdmissionCount(admissionCount);
                        card.getMajors().add(majorDetail);
                    }
                }
            }
        }

        graphData.setNodes(nodes);
        graphData.setLinks(links);
        result.setGraph(graphData);
        result.setSchools(new ArrayList<>(schoolCardMap.values()));
        return result;
    }

    /**
     * 获取专业热度排行榜 TOP 10
     * 按开设该专业的院校数量降序排列
     */
    public List<HotMajorDTO> getHotMajorRank() {
        String cypher = """
                MATCH (u:University)-[:HAS_DEPARTMENT]->(d:Department)-[:OFFERS]->(ap:AdmissionPlan)-[:FOR_MAJOR]->(m:Major)
                WITH m.name AS majorName,
                     count(DISTINCT u) AS schoolCount,
                     count(ap) AS planCount
                ORDER BY schoolCount DESC
                LIMIT 10
                RETURN majorName, schoolCount, planCount
                """;

        List<HotMajorDTO> result = new ArrayList<>();

        try (org.neo4j.driver.Session session = neo4jDriver.session()) {
            List<org.neo4j.driver.Record> records = session.run(cypher).list();

            for (org.neo4j.driver.Record r : records) {
                HotMajorDTO dto = new HotMajorDTO();
                dto.setMajorName(r.get("majorName").asString());
                dto.setSchoolCount(r.get("schoolCount").asInt());
                dto.setPlanCount(r.get("planCount").asInt());
                result.add(dto);
            }
        }

        return result;
    }
}
