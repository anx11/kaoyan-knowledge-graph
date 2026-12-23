package com.example.kaoyankg.repository;

import com.example.kaoyankg.dto.RatingDTO;
import org.neo4j.driver.Driver;
import org.neo4j.driver.Record;
import org.neo4j.driver.Session;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 评分数据访问层
 * 负责执行与用户评分相关的 Cypher 操作
 * 注意：使用 userId（MySQL用户ID）进行匹配
 */
@Repository
public class RatingRepository {

    private final Driver neo4jDriver;
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public RatingRepository(Driver neo4jDriver) {
        this.neo4jDriver = neo4jDriver;
    }

    /**
     * 添加或更新评分
     * 使用 MERGE 语法保证同一用户对同一学校的评分只有一条
     *
     * @param userId      MySQL 用户ID
     * @param schoolName  学校名称
     * @param schoolCode  学校代码
     * @param planKey    招生方向标识
     * @param rating     评分（1-5）
     * @param comment    点评
     * @param ratingType 评分子类型
     * @return 评分DTO
     */
    public RatingDTO saveRating(Long userId, String schoolName, String schoolCode,
                                String planKey, Integer rating, String comment, String ratingType) {
        String now = LocalDateTime.now().format(FORMATTER);

        String cypher = """
                MERGE (u:User {userId: $userId})
                MERGE (uni:University {name: $schoolName})
                MERGE (u)-[r:RATED]->(uni)
                ON CREATE SET r.score = $rating,
                              r.comment = $comment,
                              r.ratingType = $ratingType,
                              r.planKey = $planKey,
                              r.createTime = $now,
                              r.updateTime = $now
                ON MATCH SET r.score = $rating,
                             r.comment = $comment,
                             r.ratingType = $ratingType,
                             r.planKey = $planKey,
                             r.updateTime = $now
                RETURN r.score AS score, r.comment AS comment, r.ratingType AS ratingType,
                       r.planKey AS planKey, r.createTime AS createTime, r.updateTime AS updateTime,
                       uni.name AS schoolName, coalesce(uni.code, '') AS schoolCode
                """;

        try (Session session = neo4jDriver.session()) {
            Record record = session.run(cypher,
                    org.neo4j.driver.Values.parameters(
                            "userId", userId,
                            "schoolName", schoolName,
                            "rating", rating,
                            "comment", comment != null ? comment : "",
                            "ratingType", ratingType != null ? ratingType : "overall",
                            "planKey", planKey != null ? planKey : "",
                            "now", now
                    )).single();

            return mapToRatingDTO(record, userId);
        } catch (Exception e) {
            throw new RuntimeException("保存评分失败: " + e.getMessage(), e);
        }
    }

    /**
     * 获取用户的所有评分记录
     *
     * @param userId MySQL 用户ID
     * @return 评分列表
     */
    public List<RatingDTO> findByUserId(Long userId) {
        String cypher = """
                MERGE (u:User {userId: $userId})
                WITH u
                MATCH (u)-[r:RATED]->(uni:University)
                RETURN u.userId AS userId,
                       uni.name AS schoolName,
                       coalesce(uni.code, '') AS schoolCode,
                       coalesce(uni.level, '') AS level,
                       r.score AS score,
                       r.comment AS comment,
                       r.ratingType AS ratingType,
                       r.planKey AS planKey,
                       r.createTime AS createTime,
                       r.updateTime AS updateTime
                ORDER BY r.createTime DESC
                """;

        List<RatingDTO> results = new ArrayList<>();

        try (Session session = neo4jDriver.session()) {
            List<Record> records = session.run(cypher,
                    org.neo4j.driver.Values.parameters("userId", userId)).list();

            for (Record record : records) {
                results.add(mapToRatingDTO(record, userId));
            }
        } catch (Exception e) {
            throw new RuntimeException("查询评分列表失败: " + e.getMessage(), e);
        }

        return results;
    }

    /**
     * 获取用户对指定学校的评分
     *
     * @param userId     MySQL 用户ID
     * @param schoolCode 学校代码
     * @return 评分DTO（如果存在）
     */
    public Optional<RatingDTO> findByUserIdAndSchoolCode(Long userId, String schoolCode) {
        String cypher = """
                MERGE (u:User {userId: $userId})
                WITH u
                MATCH (u)-[r:RATED]->(uni:University)
                WHERE uni.code = $schoolCode OR uni.name = $schoolCode
                RETURN u.userId AS userId,
                       uni.name AS schoolName,
                       coalesce(uni.code, '') AS schoolCode,
                       coalesce(uni.level, '') AS level,
                       r.score AS score,
                       r.comment AS comment,
                       r.ratingType AS ratingType,
                       r.planKey AS planKey,
                       r.createTime AS createTime,
                       r.updateTime AS updateTime
                """;

        try (Session session = neo4jDriver.session()) {
            List<Record> records = session.run(cypher,
                    org.neo4j.driver.Values.parameters(
                            "userId", userId,
                            "schoolCode", schoolCode
                    )).list();

            if (records.isEmpty()) {
                return Optional.empty();
            }

            return Optional.of(mapToRatingDTO(records.get(0), userId));
        } catch (Exception e) {
            throw new RuntimeException("查询评分详情失败: " + e.getMessage(), e);
        }
    }

    /**
     * 删除用户的评分记录
     *
     * @param userId     MySQL 用户ID
     * @param schoolName 学校名称
     * @return 是否删除成功
     */
    public boolean deleteRating(Long userId, String schoolName) {
        String cypher = """
                MERGE (u:User {userId: $userId})
                WITH u
                MATCH (u)-[r:RATED]->(uni:University {name: $schoolName})
                DELETE r
                RETURN count(r) AS deletedCount
                """;

        try (Session session = neo4jDriver.session()) {
            Record record = session.run(cypher,
                    org.neo4j.driver.Values.parameters(
                            "userId", userId,
                            "schoolName", schoolName
                    )).single();

            return record.get("deletedCount").asLong() > 0;
        } catch (Exception e) {
            throw new RuntimeException("删除评分失败: " + e.getMessage(), e);
        }
    }

    /**
     * 获取学校的平均评分
     */
    public Double getAverageRating(String schoolCode) {
        String cypher = """
                MATCH (u:User)-[r:RATED]->(uni:University)
                WHERE uni.code = $schoolCode OR uni.name = $schoolCode
                RETURN avg(r.score) AS avgScore
                """;

        try (Session session = neo4jDriver.session()) {
            List<Record> records = session.run(cypher,
                    org.neo4j.driver.Values.parameters("schoolCode", schoolCode)).list();

            if (records.isEmpty() || records.get(0).get("avgScore").isNull()) {
                return null;
            }

            return records.get(0).get("avgScore").asDouble();
        } catch (Exception e) {
            throw new RuntimeException("获取平均评分失败: " + e.getMessage(), e);
        }
    }

    /**
     * 获取学校的评分总数
     */
    public Long getRatingCount(String schoolCode) {
        String cypher = """
                MATCH (u:User)-[r:RATED]->(uni:University)
                WHERE uni.code = $schoolCode OR uni.name = $schoolCode
                RETURN count(r) AS ratingCount
                """;

        try (Session session = neo4jDriver.session()) {
            Record record = session.run(cypher,
                    org.neo4j.driver.Values.parameters("schoolCode", schoolCode)).single();

            return record.get("ratingCount").asLong();
        } catch (Exception e) {
            throw new RuntimeException("获取评分数量失败: " + e.getMessage(), e);
        }
    }

    /**
     * 将 Record 映射为 RatingDTO
     */
    private RatingDTO mapToRatingDTO(Record record, Long userId) {
        RatingDTO dto = new RatingDTO();
        dto.setUserId(String.valueOf(userId));  // 使用 userId 作为标识
        dto.setSchoolName(getStringValue(record, "schoolName"));
        dto.setSchoolCode(getStringValue(record, "schoolCode"));
        dto.setLevel(getStringValue(record, "level"));
        dto.setRating(getIntValue(record, "score"));
        dto.setComment(getStringValue(record, "comment"));
        dto.setRatingType(getStringValue(record, "ratingType"));
        dto.setPlanKey(getStringValue(record, "planKey"));
        dto.setCreateTime(getStringValue(record, "createTime"));
        dto.setUpdateTime(getStringValue(record, "updateTime"));
        return dto;
    }

    private String getStringValue(Record record, String key) {
        if (record.containsKey(key) && !record.get(key).isNull()) {
            return record.get(key).asString();
        }
        return null;
    }

    private Integer getIntValue(Record record, String key) {
        if (record.containsKey(key) && !record.get(key).isNull()) {
            return record.get(key).asInt();
        }
        return null;
    }

    // ========== 清理乱码数据 ==========

    /**
     * 判断字符串是否包含中文字符
     */
    private boolean containsChinese(String str) {
        if (str == null || str.isEmpty()) {
            return false;
        }
        for (char c : str.toCharArray()) {
            Character.UnicodeBlock ub = Character.UnicodeBlock.of(c);
            if (ub == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS ||
                ub == Character.UnicodeBlock.CJK_COMPATIBILITY_IDEOGRAPHS ||
                ub == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_A) {
                return true;
            }
        }
        return false;
    }

    /**
     * 统计不含中文的评分记录数量（乱码记录）
     */
    public long countGarbledRatings() {
        String cypher = """
                MATCH (u:University)<-[r:RATED]-()
                WHERE u.name IS NOT NULL AND NOT u.name =~ '.*[\\u4e00-\\u9fa5]+.*'
                RETURN count(r) AS count
                """;

        try (Session session = neo4jDriver.session()) {
            Record record = session.run(cypher).single();
            return record.get("count").asLong();
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * 删除不含中文的评分记录（乱码记录）
     */
    public long deleteGarbledRatings() {
        String cypher = """
                MATCH (u:University)<-[r:RATED]-()
                WHERE u.name IS NOT NULL AND NOT u.name =~ '.*[\\u4e00-\\u9fa5]+.*'
                DELETE r
                RETURN count(r) AS deletedCount
                """;

        try (Session session = neo4jDriver.session()) {
            Record record = session.run(cypher).single();
            return record.get("deletedCount").asLong();
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * 统计不含中文的收藏记录数量（乱码记录）
     */
    public long countGarbledFavorites() {
        String cypher = """
                MATCH (u:University)-[:HAS_DEPARTMENT]->(:Department)-[:OFFERS]->(ap:AdmissionPlan)<-[r:FAVORITES]-()
                WHERE u.name IS NOT NULL AND NOT u.name =~ '.*[\\u4e00-\\u9fa5]+.*'
                RETURN count(r) AS count
                """;

        try (Session session = neo4jDriver.session()) {
            Record record = session.run(cypher).single();
            return record.get("count").asLong();
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * 删除不含中文的收藏记录（乱码记录）
     */
    public long deleteGarbledFavorites() {
        String cypher = """
                MATCH (u:University)-[:HAS_DEPARTMENT]->(:Department)-[:OFFERS]->(ap:AdmissionPlan)<-[r:FAVORITES]-()
                WHERE u.name IS NOT NULL AND NOT u.name =~ '.*[\\u4e00-\\u9fa5]+.*'
                DELETE r
                RETURN count(r) AS deletedCount
                """;

        try (Session session = neo4jDriver.session()) {
            Record record = session.run(cypher).single();
            return record.get("deletedCount").asLong();
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * 统计名称异常（缺失或不含中文）的学校节点，通常是评分时错误创建的
     */
    public long countGarbledSchools() {
        String cypher = """
                MATCH (u:University)
                WHERE u.name IS NULL OR NOT u.name =~ '.*[\\u4e00-\\u9fa5]+.*'
                RETURN count(u) AS count
                """;

        try (Session session = neo4jDriver.session()) {
            Record record = session.run(cypher).single();
            return record.get("count").asLong();
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * 删除乱码学校节点及其关联的评分和收藏关系
     * 这些是用户评分时错误创建的非真实学校
     */
    public long deleteGarbledSchools() {
        String cypher = """
                MATCH (u:University)
                WHERE u.name IS NULL OR NOT u.name =~ '.*[\\u4e00-\\u9fa5]+.*'
                DETACH DELETE u
                RETURN count(u) AS deletedCount
                """;

        try (Session session = neo4jDriver.session()) {
            Record record = session.run(cypher).single();
            return record.get("deletedCount").asLong();
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * 导出乱码学校数据为JSON格式
     */
    public String exportGarbledSchoolsAsJson() {
        StringBuilder json = new StringBuilder();
        json.append("[\n");

        try (Session session = neo4jDriver.session()) {
            String cypher = """
                    MATCH (u:University)
                    WHERE u.name IS NULL OR NOT u.name =~ '.*[\\u4e00-\\u9fa5]+.*'
                    OPTIONAL MATCH (u)<-[r:RATED]-(usr:User)
                    WITH u, collect({score: r.score, userId: usr.userId, createTime: r.createTime}) AS ratings
                    OPTIONAL MATCH (u)-[:HAS_DEPARTMENT]->(:Department)-[:OFFERS]->(ap:AdmissionPlan)<-[c:FAVORITES]-(usr2:User)
                    WITH u, ratings, collect(DISTINCT {userId: usr2.userId, createTime: c.createTime}) AS favorites
                    RETURN u.name AS schoolName, coalesce(u.code, '') AS schoolCode, ratings, favorites
                    """;

            List<Record> records = session.run(cypher).list();
            boolean first = true;

            for (Record record : records) {
                if (!first) {
                    json.append(",\n");
                }
                first = false;

                String schoolName = record.get("schoolName").asString();
                String schoolCode = record.get("schoolCode") != null && !record.get("schoolCode").isNull()
                    ? record.get("schoolCode").asString() : "null";

                json.append("  {\n");
                json.append("    \"schoolName\": \"").append(escapeJson(schoolName)).append("\",\n");
                json.append("    \"schoolCode\": \"").append(escapeJson(schoolCode)).append("\",\n");

                // 评分数据
                json.append("    \"ratings\": [");
                var ratings = record.get("ratings").asList();
                boolean firstRating = true;
                for (Object rating : ratings) {
                    if (rating != null) {
                        if (!firstRating) json.append(",");
                        firstRating = false;
                        var ratingMap = (java.util.Map) rating;
                        json.append("{ \"score\": ").append(ratingMap.get("score"))
                            .append(", \"userId\": ").append(ratingMap.get("userId"))
                            .append(", \"createTime\": \"").append(ratingMap.get("createTime")).append("\"}");
                    }
                }
                json.append("],\n");

                // 收藏数据
                json.append("    \"favorites\": [");
                var favorites = record.get("favorites").asList();
                boolean firstFav = true;
                for (Object fav : favorites) {
                    if (fav != null) {
                        if (!firstFav) json.append(",");
                        firstFav = false;
                        var favMap = (java.util.Map) fav;
                        json.append("{ \"userId\": ").append(favMap.get("userId"))
                            .append(", \"createTime\": \"").append(favMap.get("createTime")).append("\"}");
                    }
                }
                json.append("]\n");

                json.append("  }");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        json.append("\n]");
        return json.toString();
    }

    private String escapeJson(String str) {
        if (str == null) return "";
        return str.replace("\\", "\\\\")
                  .replace("\"", "\\\"")
                  .replace("\n", "\\n")
                  .replace("\r", "\\r")
                  .replace("\t", "\\t");
    }
}
