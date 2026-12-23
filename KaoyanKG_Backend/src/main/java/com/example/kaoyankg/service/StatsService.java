package com.example.kaoyankg.service;

import com.example.kaoyankg.dto.StatsDTO;
import org.neo4j.driver.Driver;
import org.neo4j.driver.Record;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 全站统计服务
 * 负责聚合全站的关键数据指标
 */
@Service
public class StatsService {

    private final Driver neo4jDriver;

    public StatsService(Driver neo4jDriver) {
        this.neo4jDriver = neo4jDriver;
    }

    /**
     * 获取全站统计数据
     *
     * @return StatsDTO 包含各项统计指标
     */
    public StatsDTO getStats() {
        StatsDTO stats = new StatsDTO();

        try (org.neo4j.driver.Session session = neo4jDriver.session()) {
            // 使用单个聚合查询获取所有基础统计
            Map<String, Long> basicStats = getBasicStats(session);
            stats.setSchoolCount(basicStats.getOrDefault("schoolCount", 0L));
            stats.setMajorCount(basicStats.getOrDefault("majorCount", 0L));
            stats.setPlanCount(basicStats.getOrDefault("planCount", 0L));
            stats.setFavoriteCount(basicStats.getOrDefault("favoriteCount", 0L));
            stats.setRatingCount(basicStats.getOrDefault("ratingCount", 0L));
            stats.setUserCount(basicStats.getOrDefault("userCount", 0L));

            // 获取省份分布
            stats.setProvinceStats(getProvinceStats(session));

            // 获取热门专业
            stats.setHotMajors(getHotMajors(session));

            // 获取院校好评榜（TOP 10）
            stats.setTopRatedSchools(getTopRatedSchools(session));

            // 获取院校收藏榜（TOP 10）
            stats.setTopFavoriteSchools(getTopFavoriteSchools(session));
        }

        return stats;
    }

    /**
     * 获取简单统计数据（仅核心指标）
     * 用于不需要完整数据的场景
     */
    public Map<String, Object> getSimpleStats() {
        try (org.neo4j.driver.Session session = neo4jDriver.session()) {
            Map<String, Long> basicStats = getBasicStats(session);
            return Map.of(
                    "schoolCount", basicStats.getOrDefault("schoolCount", 0L),
                    "majorCount", basicStats.getOrDefault("majorCount", 0L),
                    "planCount", basicStats.getOrDefault("planCount", 0L),
                    "favoriteCount", basicStats.getOrDefault("favoriteCount", 0L),
                    "ratingCount", basicStats.getOrDefault("ratingCount", 0L),
                    "userCount", basicStats.getOrDefault("userCount", 0L)
            );
        } catch (Exception e) {
            return Map.of(
                    "schoolCount", 0L,
                    "majorCount", 0L,
                    "planCount", 0L,
                    "favoriteCount", 0L,
                    "ratingCount", 0L,
                    "userCount", 0L
            );
        }
    }

    // ========== 基础统计（独立查询，互不影响） ==========

    /**
     * 使用独立查询获取所有基础统计指标
     * 优化：每个指标独立查询，一个失败不影响其他
     */
    private Map<String, Long> getBasicStats(org.neo4j.driver.Session session) {
        long schoolCount = countUniversities(session);
        long majorCount = countMajors(session);
        long planCount = countAdmissionPlans(session);
        long favoriteCount = countCollectedRelations(session);
        long ratingCount = countRatedRelations(session);
        long userCount = countUsers(session);

        return Map.of(
                "schoolCount", schoolCount,
                "majorCount", majorCount,
                "planCount", planCount,
                "favoriteCount", favoriteCount,
                "ratingCount", ratingCount,
                "userCount", userCount
        );
    }

    private long countUniversities(org.neo4j.driver.Session session) {
        try {
            return session.run("MATCH (u:University) RETURN count(u) AS count")
                    .single()
                    .get("count")
                    .asLong();
        } catch (Exception e) {
            return 0L;
        }
    }

    private long countMajors(org.neo4j.driver.Session session) {
        try {
            return session.run("MATCH (m:Major) RETURN count(m) AS count")
                    .single()
                    .get("count")
                    .asLong();
        } catch (Exception e) {
            return 0L;
        }
    }

    private long countAdmissionPlans(org.neo4j.driver.Session session) {
        try {
            return session.run("MATCH ()-[r:OFFERS]->() RETURN count(r) AS count")
                    .single()
                    .get("count")
                    .asLong();
        } catch (Exception e) {
            return 0L;
        }
    }

    private long countCollectedRelations(org.neo4j.driver.Session session) {
        try {
            return session.run("MATCH ()-[r:FAVORITES]->() RETURN count(r) AS count")
                    .single()
                    .get("count")
                    .asLong();
        } catch (Exception e) {
            return 0L;
        }
    }

    private long countRatedRelations(org.neo4j.driver.Session session) {
        try {
            return session.run("MATCH ()-[r:RATED]->() RETURN count(r) AS count")
                    .single()
                    .get("count")
                    .asLong();
        } catch (Exception e) {
            return 0L;
        }
    }

    private long countUsers(org.neo4j.driver.Session session) {
        try {
            return session.run("MATCH (u:User) RETURN count(u) AS count")
                    .single()
                    .get("count")
                    .asLong();
        } catch (Exception e) {
            return 0L;
        }
    }

    // ========== 省份分布统计 ==========

    private List<StatsDTO.ProvinceStatDTO> getProvinceStats(org.neo4j.driver.Session session) {
        List<StatsDTO.ProvinceStatDTO> result = new ArrayList<>();

        try {
            String cypher = """
                    MATCH (u:University)-[:LOCATED_IN]->(p:Province)
                    WITH p.name AS province, count(u) AS schoolCount
                    RETURN province, schoolCount
                    ORDER BY schoolCount DESC
                    """;

            List<Record> records = session.run(cypher).list();

            for (Record record : records) {
                StatsDTO.ProvinceStatDTO dto = new StatsDTO.ProvinceStatDTO();
                dto.setProvince(record.get("province").asString());
                dto.setSchoolCount(record.get("schoolCount").asLong());
                result.add(dto);
            }
        } catch (Exception e) {
            // 出错时返回空列表
        }

        return result;
    }

    // ========== 热门专业统计 ==========

    private List<StatsDTO.MajorHotDTO> getHotMajors(org.neo4j.driver.Session session) {
        List<StatsDTO.MajorHotDTO> result = new ArrayList<>();

        try {
            String cypher = """
                    MATCH (u:University)-[:HAS_DEPARTMENT]->(d:Department)-[:OFFERS]->(ap:AdmissionPlan)-[:FOR_MAJOR]->(m:Major)
                    WITH m.name AS majorName,
                         count(DISTINCT u) AS schoolCount,
                         count(ap) AS planCount
                    RETURN majorName, schoolCount, planCount
                    ORDER BY schoolCount DESC
                    LIMIT 10
                    """;

            List<Record> records = session.run(cypher).list();

            for (Record record : records) {
                StatsDTO.MajorHotDTO dto = new StatsDTO.MajorHotDTO();
                dto.setMajorName(record.get("majorName").asString());
                dto.setSchoolCount(record.get("schoolCount").asLong());
                dto.setPlanCount(record.get("planCount").asLong());
                result.add(dto);
            }
        } catch (Exception e) {
            // 出错时返回空列表
        }

        return result;
    }

    // ========== 院校好评榜 ==========

    private List<StatsDTO.SchoolRatingDTO> getTopRatedSchools(org.neo4j.driver.Session session) {
        List<StatsDTO.SchoolRatingDTO> result = new ArrayList<>();

        try {
            String cypher = """
                    MATCH (u:University)<-[r:RATED]-()
                    WITH u.name AS schoolName, coalesce(u.code, '') AS schoolCode,
                         avg(r.score) AS avgRating, count(r) AS ratingCount
                    WHERE ratingCount >= 1
                    RETURN schoolName, schoolCode, avgRating, ratingCount
                    ORDER BY avgRating DESC, ratingCount DESC
                    """;

            List<Record> records = session.run(cypher).list();

            for (Record record : records) {
                String schoolName = record.get("schoolName").asString();
                // 过滤掉乱码学校名称（不含中文字符的视为乱码）
                if (!containsChinese(schoolName)) {
                    continue;
                }

                StatsDTO.SchoolRatingDTO dto = new StatsDTO.SchoolRatingDTO();
                dto.setSchoolName(schoolName);
                dto.setSchoolCode(record.get("schoolCode").asString());
                dto.setAvgRating(record.get("avgRating").asDouble());
                dto.setRatingCount(record.get("ratingCount").asLong());
                result.add(dto);

                // 只保留前10条
                if (result.size() >= 10) break;
            }
        } catch (Exception e) {
            // 出错时返回空列表
        }

        return result;
    }

    // ========== 院校收藏榜 ==========

    private List<StatsDTO.SchoolFavoriteDTO> getTopFavoriteSchools(org.neo4j.driver.Session session) {
        List<StatsDTO.SchoolFavoriteDTO> result = new ArrayList<>();

        try {
            String cypher = """
                    MATCH (u:University)-[:HAS_DEPARTMENT]->(:Department)-[:OFFERS]->(ap:AdmissionPlan)<-[f:FAVORITES]-()
                    WITH u, count(DISTINCT f) AS favoriteCount
                    RETURN u.name AS schoolName, coalesce(u.code, '') AS schoolCode, favoriteCount
                    ORDER BY favoriteCount DESC
                    """;

            List<Record> records = session.run(cypher).list();

            for (Record record : records) {
                String schoolName = record.get("schoolName").asString();
                // 过滤掉乱码学校名称（不含中文字符的视为乱码）
                if (!containsChinese(schoolName)) {
                    continue;
                }

                StatsDTO.SchoolFavoriteDTO dto = new StatsDTO.SchoolFavoriteDTO();
                dto.setSchoolName(schoolName);
                dto.setSchoolCode(record.get("schoolCode").asString());
                dto.setFavoriteCount(record.get("favoriteCount").asLong());
                result.add(dto);

                // 只保留前10条
                if (result.size() >= 10) break;
            }
        } catch (Exception e) {
            // 出错时返回空列表
        }

        return result;
    }

    // 判断字符串是否包含中文字符
    private boolean containsChinese(String str) {
        if (str == null || str.isEmpty()) {
            return false;
        }
        for (char c : str.toCharArray()) {
            if (Character.UnicodeBlock.of(c) == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS ||
                Character.UnicodeBlock.of(c) == Character.UnicodeBlock.CJK_COMPATIBILITY_IDEOGRAPHS ||
                Character.UnicodeBlock.of(c) == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_A ||
                Character.UnicodeBlock.of(c) == Character.UnicodeBlock.GENERAL_PUNCTUATION) {
                // 包含中文标点符号也算
                return true;
            }
        }
        return false;
    }
}
