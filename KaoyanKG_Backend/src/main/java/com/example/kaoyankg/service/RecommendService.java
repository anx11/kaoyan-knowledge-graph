package com.example.kaoyankg.service;

import com.example.kaoyankg.dto.RecommendResultDTO;
import org.neo4j.driver.Driver;
import org.neo4j.driver.Record;
import org.neo4j.driver.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class RecommendService {

    private final Driver neo4jDriver;

    public RecommendService(Driver neo4jDriver) {
        this.neo4jDriver = neo4jDriver;
    }

    /**
     * 考研智能推荐 - 支持多维度过滤
     *
     * @param targetMajor    目标专业（如"计算机"）
     * @param targetProvince 目标省份（可为null或"不限"）
     * @param targetLevel    目标层次（已废弃，数据库无此字段，传入会被忽略）
     * @param userScore      用户预估分数
     * @param excludeMath1   是否排除数学一（true=只要不考数学一的）
     * @param targetSubjects 用户想考的科目（如"408计算机学科专业基础"）
     * @param userId         当前登录用户ID（可为null，表示未登录）
     * @return 推荐结果列表
     */
    public List<RecommendResultDTO> recommend(String targetMajor, String targetProvince,
                                             String targetLevel, int userScore,
                                             boolean excludeMath1, String targetSubjects,
                                             Long userId) {
        // ==========================================
        // 打印入参（方便调试）
        // ==========================================
        System.out.println("========== 考研推荐请求开始 ==========");
        System.out.println("targetMajor = " + targetMajor);
        System.out.println("targetProvince = " + targetProvince);
        System.out.println("targetLevel = " + targetLevel);
        System.out.println("userScore = " + userScore);
        System.out.println("excludeMath1 = " + excludeMath1);
        System.out.println("targetSubjects = " + targetSubjects);

        // ==========================================
        // 构建 WHERE 条件（统一管理，避免 AND 被追加到错误位置）
        // ==========================================
        List<String> whereConditions = new ArrayList<>();

        // 省份条件
        if (targetProvince != null && !targetProvince.trim().isEmpty() && !"不限".equals(targetProvince.trim())) {
            whereConditions.add("p.name CONTAINS $targetProvince");
        }

        // 专业条件（为空时不添加此条件）
        if (targetMajor != null && !targetMajor.trim().isEmpty()) {
            whereConditions.add("m.name CONTAINS $targetMajor");
        }

        // 院校层次条件
        if (targetLevel != null && !targetLevel.trim().isEmpty() && !"全部".equals(targetLevel.trim())) {
            if ("985".equals(targetLevel.trim())) {
                whereConditions.add("univ.level = '985'");
            } else if ("211".equals(targetLevel.trim())) {
                whereConditions.add("univ.level = '211'");
            } else if ("双非院校".equals(targetLevel.trim())) {
                whereConditions.add("univ.level = '双非院校'");
            }
        }

        // 排除数学一（使用 NOT EXISTS 避免 OPTIONAL MATCH 导致的问题）
        if (excludeMath1) {
            whereConditions.add("NOT EXISTS { (ap)-[:SUBJECT_1]->(s1:ExamSubject) WHERE s1.name CONTAINS '数学一' OR s1.name CONTAINS '数学 Ⅰ' }");
        }

        // 按指定科目过滤
        if (targetSubjects != null && !targetSubjects.trim().isEmpty() && !"不限".equals(targetSubjects.trim())) {
            whereConditions.add("(EXISTS { (ap)-[:SUBJECT_3]->(s3:ExamSubject) WHERE s3.name CONTAINS $targetSubjects } OR EXISTS { (ap)-[:SUBJECT_4]->(s4:ExamSubject) WHERE s4.name CONTAINS $targetSubjects })");
        }

        // ==========================================
        // 构建 Cypher 查询（星型图谱模型）
        // 路径: University -[:HAS_DEPARTMENT]-> Department -[:OFFERS]-> AdmissionPlan -[:FOR_MAJOR]-> Major
        //       AdmissionPlan -[:SUBJECT_1/2/3/4]-> ExamSubject
        //       AdmissionPlan -[:HAS_SCORE]-> ScoreLine
        //       University -[:LOCATED_IN]-> Province
        //
        // 【重要】当专业为空时，需要按学校聚合，避免一所学校的多个专业产生笛卡尔积
        // ==========================================
        StringBuilder cypherBuilder = new StringBuilder();
        boolean majorEmpty = (targetMajor == null || targetMajor.trim().isEmpty());

        // 核心路径匹配
        if (targetProvince != null && !targetProvince.trim().isEmpty() && !"不限".equals(targetProvince.trim())) {
            cypherBuilder.append("MATCH (p:Province)<-[:LOCATED_IN]-(univ:University)-[:HAS_DEPARTMENT]->(d:Department)-[:OFFERS]->(ap:AdmissionPlan)-[:FOR_MAJOR]->(m:Major)\n");
        } else {
            cypherBuilder.append("MATCH (univ:University)-[:HAS_DEPARTMENT]->(d:Department)-[:OFFERS]->(ap:AdmissionPlan)-[:FOR_MAJOR]->(m:Major)\n");
            cypherBuilder.append("OPTIONAL MATCH (univ)-[:LOCATED_IN]->(p:Province)\n");
            // 防火墙：截断 OPTIONAL MATCH 的作用域，让后续 WHERE 成为全局硬过滤
            cypherBuilder.append("WITH univ, d, ap, m, p\n");
        }

        // 拼接 WHERE 条件
        cypherBuilder.append("WHERE ");
        cypherBuilder.append(String.join(" AND\n       ", whereConditions));
        cypherBuilder.append("\n");

        // OPTIONAL MATCH 考试科目（可选，课程数据可能缺失）
        cypherBuilder.append("OPTIONAL MATCH (ap)-[:SUBJECT_1]->(s1:ExamSubject)\n");
        cypherBuilder.append("OPTIONAL MATCH (ap)-[:SUBJECT_2]->(s2:ExamSubject)\n");
        cypherBuilder.append("OPTIONAL MATCH (ap)-[:SUBJECT_3]->(s3:ExamSubject)\n");
        cypherBuilder.append("OPTIONAL MATCH (ap)-[:SUBJECT_4]->(s4:ExamSubject)\n");

        // 追加 ScoreLine 关系（使用 OPTIONAL MATCH 容错）
        cypherBuilder.append("OPTIONAL MATCH (ap)-[:HAS_SCORE]->(sl:ScoreLine)\n");

        // 查询当前用户是否收藏该院校计划（解决 N+1 问题）
        // 【重要】使用 WITH 隔离作用域，确保前面的 OPTIONAL MATCH 结果正确传递
        if (userId != null) {
            cypherBuilder.append("WITH univ, p, d, ap, m, s1, s2, s3, s4, sl\n");
            cypherBuilder.append("OPTIONAL MATCH (usr:User {userId: $userId})\n");
            cypherBuilder.append("WITH univ, p, d, ap, m, s1, s2, s3, s4, sl, usr\n");
            cypherBuilder.append("OPTIONAL MATCH (usr)-[:FAVORITES]->(ap)\n");
        }

        // ========== 根据专业是否为空，选择不同的查询模式 ==========
        if (majorEmpty) {
            // 【专业为空时】按学校聚合，返回每所学校聚合后的专业列表
            if (userId != null) {
                cypherBuilder.append("WITH univ, p, d, ap, m, s1, s2, s3, s4, sl, usr\n");
                cypherBuilder.append("ORDER BY ap.score2024 DESC\n");
                cypherBuilder.append("WITH univ, p, d, ap, s1, s2, s3, s4, sl, usr, COLLECT(DISTINCT m.name) AS majorNameList\n");
                cypherBuilder.append("WITH univ, p, COLLECT({dName: d.name, ap: ap, majorNameList: majorNameList, s1: s1, s2: s2, s3: s3, s4: s4, sl: sl, usr: usr}) AS details\n");
                cypherBuilder.append("UNWIND details AS detail\n");
                cypherBuilder.append("WITH univ, p, detail.dName AS collegeName, detail.ap AS ap, detail.majorNameList AS majorNameList,\n");
                cypherBuilder.append("     detail.s1 AS s1, detail.s2 AS s2, detail.s3 AS s3, detail.s4 AS s4, detail.sl AS sl, detail.usr AS usr\n");
                cypherBuilder.append("RETURN univ.name AS schoolName, univ.code AS schoolCode, p.name AS location, univ.level AS level, collegeName,\n");
                cypherBuilder.append("     ap.direction AS direction, ap.studyMode AS studyMode, ap.admissionCount AS admissionCount, ap.tutors AS tutors,\n");
                cypherBuilder.append("     s1.name AS subject1, s2.name AS subject2, s3.name AS subject3, s4.name AS subject4,\n");
                cypherBuilder.append("     ap.score2024 AS historyScore,\n");
                cypherBuilder.append("     majorNameList,\n");
                cypherBuilder.append("     CASE WHEN (usr)-[:FAVORITES]->(ap) THEN true ELSE false END AS isFavorite,\n");
                cypherBuilder.append("     univ.name + ':::' + collegeName AS planKey\n");
                cypherBuilder.append("LIMIT 100\n");
            } else {
                cypherBuilder.append("WITH univ, p, d, ap, m, s1, s2, s3, s4, sl\n");
                cypherBuilder.append("ORDER BY ap.score2024 DESC\n");
                cypherBuilder.append("WITH univ, p, d, ap, s1, s2, s3, s4, sl, COLLECT(DISTINCT m.name) AS majorNameList\n");
                cypherBuilder.append("WITH univ, p, COLLECT({dName: d.name, ap: ap, majorNameList: majorNameList, s1: s1, s2: s2, s3: s3, s4: s4, sl: sl}) AS details\n");
                cypherBuilder.append("UNWIND details AS detail\n");
                cypherBuilder.append("WITH univ, p, detail.dName AS collegeName, detail.ap AS ap, detail.majorNameList AS majorNameList,\n");
                cypherBuilder.append("     detail.s1 AS s1, detail.s2 AS s2, detail.s3 AS s3, detail.s4 AS s4, detail.sl AS sl\n");
                cypherBuilder.append("RETURN univ.name AS schoolName, univ.code AS schoolCode, p.name AS location, univ.level AS level, collegeName,\n");
                cypherBuilder.append("     ap.direction AS direction, ap.studyMode AS studyMode, ap.admissionCount AS admissionCount, ap.tutors AS tutors,\n");
                cypherBuilder.append("     s1.name AS subject1, s2.name AS subject2, s3.name AS subject3, s4.name AS subject4,\n");
                cypherBuilder.append("     ap.score2024 AS historyScore,\n");
                cypherBuilder.append("     majorNameList,\n");
                cypherBuilder.append("     false AS isFavorite,\n");
                cypherBuilder.append("     univ.name + ':::' + collegeName AS planKey\n");
                cypherBuilder.append("LIMIT 100\n");
            }
        } else {
            // 【专业不为空时】保持原有逻辑，每条记录代表一个招生方向
            // 查询历届分数线（从 AdmissionPlan 的 score2023/2024/2025 属性获取）
            cypherBuilder.append("RETURN univ.code AS schoolCode,\n");
            cypherBuilder.append("       univ.name AS schoolName,\n");
            cypherBuilder.append("       p.name AS location,\n");
            cypherBuilder.append("       univ.level AS level,\n");
            cypherBuilder.append("       d.name AS collegeName,\n");
            cypherBuilder.append("       m.name AS majorName,\n");
            cypherBuilder.append("       m.code AS majorCode,\n");
            cypherBuilder.append("       m.degreeType AS degreeType,\n");
            cypherBuilder.append("       ap.direction AS direction,\n");
            cypherBuilder.append("       ap.studyMode AS studyMode,\n");
            cypherBuilder.append("       ap.admissionCount AS admissionCount,\n");
            cypherBuilder.append("       ap.tutors AS tutors,\n");
            cypherBuilder.append("       s1.name AS subject1,\n");
            cypherBuilder.append("       s2.name AS subject2,\n");
            cypherBuilder.append("       s3.name AS subject3,\n");
            cypherBuilder.append("       s4.name AS subject4,\n");
            cypherBuilder.append("       ap.score2024 AS historyScore,\n");

            if (userId != null) {
                cypherBuilder.append("       CASE WHEN (usr)-[:FAVORITES]->(ap) THEN true ELSE false END AS isFavorite,\n");
            } else {
                cypherBuilder.append("       false AS isFavorite,\n");
            }

            cypherBuilder.append("       univ.name + ':::' + d.name + ':::' + m.name + ':::' + coalesce(ap.direction, '') AS planKey\n");
        }

        String cypher = cypherBuilder.toString();

        // ==========================================
        // 打印最终查询语句（排错关键）
        // ==========================================
        System.out.println("========== 最终 Cypher ==========");
        System.out.println(cypher);

        List<RecommendResultDTO> results = new ArrayList<>();

        try (org.neo4j.driver.Session session = neo4jDriver.session()) {
            // 组装参数
            java.util.Map<String, Object> params = new java.util.HashMap<>();

            // 专业为空时不传参
            if (!majorEmpty) {
                params.put("targetMajor", targetMajor);
            }
            params.put("userId", userId);  // 允许为 null

            if (targetProvince != null && !targetProvince.trim().isEmpty() && !"不限".equals(targetProvince.trim())) {
                params.put("targetProvince", targetProvince.trim());
            }

            if (targetSubjects != null && !targetSubjects.trim().isEmpty() && !"不限".equals(targetSubjects.trim())) {
                params.put("targetSubjects", targetSubjects);
            }

            // ==========================================
            // 打印参数（排错关键）
            // ==========================================
            System.out.println("========== 查询参数 ==========");
            System.out.println("params = " + params);

            // 执行查询
            List<Record> records = session.run(cypher, params).list();

            System.out.println("========== 查询结果 ==========");
            System.out.println("查询到 " + records.size() + " 条记录");

            for (Record record : records) {
                String schoolName = safeGetString(record, "schoolName");
                String location = safeGetString(record, "location");
                String level = safeGetString(record, "level");
                String collegeName = safeGetString(record, "collegeName");
                String majorName = null;
                String majorNames = null;
                String majorCode = null;
                String degreeType = null;
                String direction = safeGetString(record, "direction");
                String studyMode = safeGetString(record, "studyMode");
                Long admissionCount = record.get("admissionCount") != null && !record.get("admissionCount").isNull()
                        ? record.get("admissionCount").asLong() : null;
                String subject1 = safeGetString(record, "subject1");
                String subject2 = safeGetString(record, "subject2");
                String subject3 = safeGetString(record, "subject3");
                String subject4 = safeGetString(record, "subject4");

                // 处理专业字段（专业为空时返回数组，专业不为空时返回单个值）
                if (majorEmpty) {
                    Value majorNameListValue = record.get("majorNameList");
                    if (majorNameListValue != null && !majorNameListValue.isNull()) {
                        List<String> majorNameList = majorNameListValue.asList(Value::asString);
                        if (majorNameList != null && !majorNameList.isEmpty()) {
                            majorNames = String.join("\n", majorNameList);
                            majorName = majorNameList.get(0);
                        }
                    }
                } else {
                    majorName = safeGetString(record, "majorName");
                    majorCode = safeGetString(record, "majorCode");
                    degreeType = safeGetString(record, "degreeType");
                }

                // ========== 【重构】获取历年分数线（使用包装类 Integer，支持 null） ==========
                Integer historyScore = null;
                if (record.get("historyScore") != null && !record.get("historyScore").isNull()) {
                    historyScore = record.get("historyScore").asInt();
                }

                // ========== 【新增】获取收藏状态 ==========
                Boolean isFavorite = null;
                if (record.get("isFavorite") != null && !record.get("isFavorite").isNull()) {
                    isFavorite = record.get("isFavorite").asBoolean();
                }

                // ========== 【新增】获取计划唯一标识 ==========
                String planKey = safeGetString(record, "planKey");

                RecommendResultDTO dto = new RecommendResultDTO();
                dto.setSchoolName(schoolName);
                dto.setLocation(location);
                dto.setLevel(level);
                dto.setCollegeName(collegeName);
                dto.setMajorName(majorName);
                dto.setMajorNames(majorNames);
                dto.setParsedScore(userScore);
                dto.setHistoryScore(historyScore);

                // ========== 【新增】获取学校代码 ==========
                String schoolCode = safeGetString(record, "schoolCode");

                // ========== 【新增】设置收藏相关字段 ==========
                dto.setIsFavorite(isFavorite != null && isFavorite);
                dto.setPlanKey(planKey);
                dto.setSchoolCode(schoolCode);

                // ========== 【重构】构造考试科目信息（存储到 subjects） ==========
                StringBuilder subjectInfo = new StringBuilder();
                if (subject1 != null) subjectInfo.append(subject1);
                if (subject2 != null) {
                    if (subjectInfo.length() > 0) subjectInfo.append(" / ");
                    subjectInfo.append(subject2);
                }
                if (subject3 != null) {
                    if (subjectInfo.length() > 0) subjectInfo.append(" / ");
                    subjectInfo.append(subject3);
                }
                if (subject4 != null) {
                    if (subjectInfo.length() > 0) subjectInfo.append(" / ");
                    subjectInfo.append(subject4);
                }
                dto.setSubjects(subjectInfo.toString());

                // ========== 【重构】智能评估逻辑（核心） ==========
                Integer scoreDiff = null;
                String recommendType;

                if (historyScore == null) {
                    // 容错处理：没有分数线记录
                    recommendType = "暂无数据";
                } else {
                    // 计算分差
                    scoreDiff = userScore - historyScore;
                    dto.setScoreDiff(scoreDiff);

                    // 分档评估
                    if (scoreDiff >= 20) {
                        recommendType = "保底";
                    } else if (scoreDiff >= 0) {
                        recommendType = "稳妥";
                    } else if (scoreDiff >= -15) {
                        recommendType = "冲刺";
                    } else {
                        recommendType = "高危";
                    }
                }

                dto.setRecommendType(recommendType);
                dto.setDirection(direction);

                // ========== 【新增】设置拟招生人数（容错：null → 0） ==========
                if (record.get("admissionCount") != null && !record.get("admissionCount").isNull()) {
                    dto.setAdmissionCount(record.get("admissionCount").asInt());
                } else {
                    dto.setAdmissionCount(0);
                }

                // ========== 【新增】设置指导教师（容错：null → ""） ==========
                String tutorsStr = safeGetString(record, "tutors");
                dto.setTutors(tutorsStr != null ? tutorsStr : "");

                results.add(dto);
            }
        } catch (Exception e) {
            System.err.println("========== 查询异常 ==========");
            System.err.println("Cypher: " + cypher);
            e.printStackTrace();
        }

        System.out.println("========== 考研推荐请求结束 ==========");

        // 排序：优先按推荐评估（保底>稳妥>冲刺>高危>暂无数据），其次按分差降序
        List<RecommendResultDTO> sortedResults = results.stream()
                .sorted(Comparator
                        .comparing((RecommendResultDTO dto) -> getRecommendOrder(dto.getRecommendType()))
                        .thenComparing(dto -> dto.getScoreDiff() != null ? -dto.getScoreDiff() : Integer.MIN_VALUE)
                        .thenComparing(dto -> dto.getSchoolName() != null ? dto.getSchoolName() : ""))
                .collect(Collectors.toList());

        // 【终极防御】：限制最多返回 100 条，防止极端情况下数据量过大导致前端卡顿
        if (sortedResults.size() > 100) {
            System.out.println("查询结果超过 100 条，执行截断，原始数量: " + sortedResults.size());
            return sortedResults.subList(0, 100);
        }

        return sortedResults;
    }

    /**
     * 获取推荐评估的排序顺序
     * 数值越小，排越前面
     */
    private int getRecommendOrder(String recommendType) {
        if (recommendType == null) return 5;
        return switch (recommendType) {
            case "保底" -> 1;
            case "稳妥" -> 2;
            case "冲刺" -> 3;
            case "高危" -> 4;
            default -> 5;  // 暂无数据
        };
    }

    private String safeGetString(Record record, String key) {
        Value value = record.get(key);
        if (value == null || value.isNull()) {
            return null;
        }
        String s = value.asString();
        return (s == null || s.trim().isEmpty()) ? null : s.trim();
    }

    // ========== 收藏功能实现 ==========

    /**
     * 切换收藏状态（幂等操作，使用 MERGE 防止并发问题）
     * 如果已收藏则取消收藏，如果未收藏则添加收藏
     *
     * @param userId  用户ID
     * @param planKey 计划唯一标识（schoolName:::collegeName:::majorName:::direction）
     * @return true 表示添加了收藏，false 表示取消了收藏
     */
    @Transactional("transactionManager")
    public boolean toggleFavorite(Long userId, String planKey) {
        // 【修复】使用 ::: 作为分隔符，安全解析 planKey
        String[] parts = planKey.split(":::", 4);
        if (parts.length < 3) {
            throw new IllegalArgumentException("无效的 planKey 格式: " + planKey);
        }
        String schoolName = parts[0];
        String collegeName = parts[1];
        String majorName = parts[2];
        String direction = parts.length > 3 ? parts[3] : "";

        // 【修复】使用 MERGE 确保用户节点存在，并获取学校节点
        String cypher = """
            MERGE (usr:User {userId: $userId})
            WITH usr
            MATCH (univ:University {name: $schoolName})-[:HAS_DEPARTMENT]->(d:Department {name: $collegeName})-[:OFFERS]->(ap:AdmissionPlan)-[:FOR_MAJOR]->(m:Major {name: $majorName})
            WHERE ($direction = '' AND ap.direction IS NULL) OR (ap.direction = $direction)
            WITH usr, ap, CASE WHEN (usr)-[:FAVORITES]->(ap) THEN true ELSE false END AS wasFavorited
            MERGE (usr)-[r:FAVORITES]->(ap)
            ON CREATE SET r.createdAt = datetime()
            RETURN wasFavorited
            """;

        System.out.println("========== 切换收藏状态 ==========");
        System.out.println("userId = " + userId);
        System.out.println("planKey = " + planKey);

        try (org.neo4j.driver.Session session = neo4jDriver.session()) {
            java.util.Map<String, Object> params = new java.util.HashMap<>();
            params.put("userId", userId);
            params.put("schoolName", schoolName);
            params.put("collegeName", collegeName);
            params.put("majorName", majorName);
            params.put("direction", direction);

            List<Record> records = session.run(cypher, params).list();

            if (records.isEmpty()) {
                System.out.println("未找到匹配的招生方案");
                return false;
            }

            boolean wasFavorited = records.get(0).get("wasFavorited").asBoolean();

            // 如果之前已收藏，现在取消
            if (wasFavorited) {
                String deleteCypher = """
                    MATCH (usr:User {userId: $userId})-[r:FAVORITES]->(ap:AdmissionPlan)
                    MATCH (univ:University {name: $schoolName})-[:HAS_DEPARTMENT]->(d:Department {name: $collegeName})-[:OFFERS]->(ap)-[:FOR_MAJOR]->(m:Major {name: $majorName})
                    WHERE ($direction = '' AND ap.direction IS NULL) OR (ap.direction = $direction)
                    DELETE r
                    """;
                session.run(deleteCypher, params);
                System.out.println("已取消收藏");
                return false;
            } else {
                System.out.println("已添加收藏");
                return true;
            }
        } catch (Exception e) {
            System.err.println("========== 收藏操作异常 ==========");
            e.printStackTrace();
            throw new RuntimeException("收藏操作失败: " + e.getMessage());
        }
    }

    /**
     * 获取用户的收藏列表
     *
     * @param userId 用户ID
     * @return 收藏的招生方案列表（按收藏时间倒序）
     */
    public List<RecommendResultDTO> getMyFavorites(Long userId) {
        // 【修复】使用 MERGE 确保用户节点存在
        String cypher = """
            MERGE (usr:User {userId: $userId})
            WITH usr
            MATCH (usr)-[r:FAVORITES]->(ap:AdmissionPlan)
            MATCH (univ:University)-[:HAS_DEPARTMENT]->(d:Department)-[:OFFERS]->(ap)
            MATCH (ap)-[:FOR_MAJOR]->(m:Major)
            OPTIONAL MATCH (univ)-[:LOCATED_IN]->(p:Province)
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
                   ap.score2024 AS historyScore,
                   r.createdAt AS favoriteTime,
                   univ.name + ':::' + d.name + ':::' + m.name + ':::' + coalesce(ap.direction, '') AS planKey
            ORDER BY r.createdAt DESC
            """;

        System.out.println("========== 获取收藏列表 ==========");
        System.out.println("userId = " + userId);

        List<RecommendResultDTO> results = new ArrayList<>();

        try (org.neo4j.driver.Session session = neo4jDriver.session()) {
            java.util.Map<String, Object> params = new java.util.HashMap<>();
            params.put("userId", userId);

            List<Record> records = session.run(cypher, params).list();

            System.out.println("查询到 " + records.size() + " 条收藏记录");

            for (Record record : records) {
                String schoolName = safeGetString(record, "schoolName");
                String location = safeGetString(record, "location");
                String level = safeGetString(record, "level");
                String collegeName = safeGetString(record, "collegeName");
                String majorName = safeGetString(record, "majorName");
                String majorCode = safeGetString(record, "majorCode");
                String degreeType = safeGetString(record, "degreeType");
                String direction = safeGetString(record, "direction");
                String studyMode = safeGetString(record, "studyMode");
                Long admissionCount = record.get("admissionCount") != null && !record.get("admissionCount").isNull()
                        ? record.get("admissionCount").asLong() : null;
                String subject1 = safeGetString(record, "subject1");
                String subject2 = safeGetString(record, "subject2");
                String subject3 = safeGetString(record, "subject3");
                String subject4 = safeGetString(record, "subject4");
                Integer historyScore = null;
                if (record.get("historyScore") != null && !record.get("historyScore").isNull()) {
                    historyScore = record.get("historyScore").asInt();
                }
                String planKey = safeGetString(record, "planKey");

                // 使用收藏时的分数作为参考（这里用 0 作为默认值，实际使用时可调整）
                RecommendResultDTO dto = new RecommendResultDTO();
                dto.setSchoolName(schoolName);
                dto.setLocation(location);
                dto.setLevel(level);
                dto.setCollegeName(collegeName);
                dto.setMajorName(majorName);
                dto.setDirection(direction);
                dto.setHistoryScore(historyScore);
                dto.setIsFavorite(true);  // 收藏列表中都是已收藏的
                dto.setPlanKey(planKey);

                // ========== 【新增】设置拟招生人数（容错：null → 0） ==========
                if (record.get("admissionCount") != null && !record.get("admissionCount").isNull()) {
                    dto.setAdmissionCount(record.get("admissionCount").asInt());
                } else {
                    dto.setAdmissionCount(0);
                }

                // ========== 【新增】设置指导教师（容错：null → ""） ==========
                String tutorsStr = safeGetString(record, "tutors");
                dto.setTutors(tutorsStr != null ? tutorsStr : "");

                // 构造考试科目信息
                StringBuilder subjectInfo = new StringBuilder();
                if (subject1 != null) subjectInfo.append(subject1);
                if (subject2 != null) {
                    if (subjectInfo.length() > 0) subjectInfo.append(" / ");
                    subjectInfo.append(subject2);
                }
                if (subject3 != null) {
                    if (subjectInfo.length() > 0) subjectInfo.append(" / ");
                    subjectInfo.append(subject3);
                }
                if (subject4 != null) {
                    if (subjectInfo.length() > 0) subjectInfo.append(" / ");
                    subjectInfo.append(subject4);
                }
                dto.setSubjects(subjectInfo.toString());

                results.add(dto);
            }
        } catch (Exception e) {
            System.err.println("========== 获取收藏列表异常 ==========");
            e.printStackTrace();
        }

        return results;
    }
}
