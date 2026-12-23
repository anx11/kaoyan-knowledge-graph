package com.example.kaoyankg.service;

import com.example.kaoyankg.dto.RecommendResponse;
import org.neo4j.driver.Driver;
import org.neo4j.driver.Record;
import org.neo4j.driver.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 推荐服务
 * 使用 Neo4j Driver 直接执行 Cypher 查询
 * 使用 userId（MySQL用户ID）进行匹配
 */
@Service
public class RecommendationService {

    @Autowired
    private Driver neo4jDriver;

    /**
     * 构建用户画像
     */
    public void buildUserProfile(Long userId, String province, String major) {
        String cypher = """
            MATCH (u:User {userId: $userId})

            // Step 1: 删除旧的省份意向
            OPTIONAL MATCH (u)-[oldProv:TARGET_PROVINCE]->()
            DELETE oldProv
            WITH u, $province AS provName, $major AS majName

            // Step 2: 删除旧的专业意向
            OPTIONAL MATCH (u)-[oldMaj:TARGET_MAJOR]->()
            DELETE oldMaj
            WITH u, provName, majName

            // Step 3: 创建目标节点并建立新关系
            MERGE (p:Province {name: provName})
            MERGE (m:Major {name: majName})
            MERGE (u)-[:TARGET_PROVINCE]->(p)
            MERGE (u)-[:TARGET_MAJOR]->(m)
            """;

        try (var session = neo4jDriver.session()) {
            session.run(cypher, Map.of(
                    "userId", userId,
                    "province", province != null ? province : "",
                    "major", major != null ? major : ""
            ));
        }
    }

    /**
     * 获取高校推荐
     */
    public List<RecommendResponse> getRecommendations(Long userId, Integer score) {
        String cypher = """
            // ========== 1. 锁定用户真实意向 ==========
            MATCH (user:User {userId: $userId})-[:TARGET_PROVINCE]->(targetProvince:Province)
            MATCH (user)-[:TARGET_MAJOR]->(targetMajor:Major)

            // ========== 2. 真正的图遍历 ==========
            MATCH (targetMajor)<-[:FOR_MAJOR]-(ap:AdmissionPlan)<-[:OFFERS]-(d:Department)<-[:HAS_DEPARTMENT]-(univ:University)
            OPTIONAL MATCH (univ)-[:LOCATED_IN]->(p:Province)

            // ========== 3. 先过滤 ==========
            WHERE ap.score2024 <= $score
              AND ap.admissionCount > 0

            // ========== 4. 图结构物理连通性校验与评分 ==========
            WITH user, univ, p, ap, targetMajor, targetProvince,
                 CASE WHEN EXISTS { (univ)-[:LOCATED_IN]->(targetProvince) } THEN 20 ELSE 0 END +
                 CASE WHEN coalesce(univ.level, '') CONTAINS '985' THEN 15 ELSE 0 END +
                 CASE WHEN coalesce(univ.level, '') CONTAINS '211' THEN 10 ELSE 0 END +
                 CASE WHEN ap.admissionCount > 20 THEN 10
                      WHEN ap.admissionCount > 10 THEN 5
                      ELSE 0 END AS matchScore,
                 CASE
                      WHEN ap.score2023 IS NULL OR ap.score2024 IS NULL OR ap.score2025 IS NULL THEN 0
                      WHEN (ap.score2023 + ap.score2024 + ap.score2025) / 3.0 < $score - 20 THEN 5
                      WHEN (ap.score2023 + ap.score2024 + ap.score2025) / 3.0 < $score - 10 THEN 3
                      ELSE 1
                 END AS trendScore

            // ========== 5. 组装结果 ==========
            RETURN DISTINCT
                   elementId(univ) AS universityId,
                   univ.name AS universityName,
                   p.name AS province,
                   targetMajor.name AS major,
                   ap.score2024 AS minScore,
                   ap.admissionCount AS planCount,
                   coalesce(univ.level, '') AS level,
                   matchScore,
                   trendScore,
                   matchScore + trendScore AS totalScore,
                   [x IN [
                       CASE WHEN ap.score2023 IS NOT NULL THEN {year: 2023, score: ap.score2023} END,
                       CASE WHEN ap.score2024 IS NOT NULL THEN {year: 2024, score: ap.score2024} END,
                       CASE WHEN ap.score2025 IS NOT NULL THEN {year: 2025, score: ap.score2025} END
                   ] WHERE x IS NOT NULL] AS historyScores
            ORDER BY totalScore DESC, ap.admissionCount DESC
            LIMIT 10
            """;

        List<RecommendResponse> results = new ArrayList<>();

        try (var session = neo4jDriver.session()) {
            var records = session.run(cypher, Map.of(
                    "userId", userId,
                    "score", score
            )).list();

            for (Record record : records) {
                RecommendResponse resp = new RecommendResponse();
                resp.setUniversityId(safeGetString(record, "universityId"));
                resp.setUniversityName(safeGetString(record, "universityName"));
                resp.setProvince(safeGetString(record, "province"));
                resp.setMajor(safeGetString(record, "major"));
                resp.setMinScore(safeGetInt(record, "minScore"));
                resp.setPlanCount(safeGetInt(record, "planCount"));
                resp.setLevel(safeGetString(record, "level"));
                resp.setMatchScore(safeGetDouble(record, "matchScore"));
                resp.setTrendScore(safeGetDouble(record, "trendScore"));
                resp.setTotalScore(safeGetDouble(record, "totalScore"));

                // 解析历年分数线
                Value historyScoresVal = record.get("historyScores");
                if (historyScoresVal != null && !historyScoresVal.isNull()) {
                    List<RecommendResponse.HistoryScore> historyScores = new ArrayList<>();
                    for (Object obj : historyScoresVal.asList()) {
                        Map<String, Object> map = null;
                        if (obj instanceof Value item && !item.isNull()) {
                            map = item.asMap();
                        } else if (obj instanceof Map<?, ?> rawMap) {
                            @SuppressWarnings("unchecked")
                            Map<String, Object> castMap = (Map<String, Object>) rawMap;
                            map = castMap;
                        }
                        if (map != null) {
                            RecommendResponse.HistoryScore hs = new RecommendResponse.HistoryScore();
                            Object yearObj = map.get("year");
                            Object scoreObj = map.get("score");
                            hs.setYear(yearObj instanceof Number ? ((Number) yearObj).intValue() : null);
                            hs.setScore(scoreObj instanceof Number ? ((Number) scoreObj).intValue() : null);
                            if (hs.getYear() != null || hs.getScore() != null) {
                                historyScores.add(hs);
                            }
                        }
                    }
                    resp.setHistoryScores(historyScores);
                }

                results.add(resp);
            }
        } catch (Exception e) {
            System.err.println("推荐查询异常: " + e.getMessage());
            e.printStackTrace();
        }

        return results;
    }

    /**
     * 获取用户画像
     */
    public Object getUserProfile(Long userId) {
        String cypher = """
            MATCH (u:User {userId: $userId})
            OPTIONAL MATCH (u)-[:TARGET_PROVINCE]->(p:Province)
            OPTIONAL MATCH (u)-[:TARGET_MAJOR]->(m:Major)
            RETURN u.userId AS userId,
                   collect(DISTINCT p.name) AS provinces,
                   collect(DISTINCT m.name) AS majors
            """;

        try (var session = neo4jDriver.session()) {
            var records = session.run(cypher, Map.of("userId", userId)).list();
            if (!records.isEmpty()) {
                return records.get(0).asMap();
            }
        }
        return null;
    }

    /**
     * 清除用户画像
     */
    public void clearProfile(Long userId) {
        String cypher = """
            MATCH (u:User {userId: $userId})
            OPTIONAL MATCH (u)-[r1:TARGET_PROVINCE]->()
            DELETE r1
            WITH u
            OPTIONAL MATCH (u)-[r2:TARGET_MAJOR]->()
            DELETE r2
            """;

        try (var session = neo4jDriver.session()) {
            session.run(cypher, Map.of("userId", userId));
        }
    }

    private String safeGetString(Record record, String key) {
        Value value = record.get(key);
        if (value == null || value.isNull()) return null;
        String s = value.asString();
        return (s == null || s.trim().isEmpty()) ? null : s.trim();
    }

    private Integer safeGetInt(Record record, String key) {
        Value value = record.get(key);
        if (value == null || value.isNull()) return null;
        return value.asInt();
    }

    private Double safeGetDouble(Record record, String key) {
        Value value = record.get(key);
        if (value == null || value.isNull()) return null;
        return value.asDouble();
    }
}
