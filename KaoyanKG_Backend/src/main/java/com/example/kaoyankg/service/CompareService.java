package com.example.kaoyankg.service;

import com.example.kaoyankg.dto.CompareDTO;
import org.neo4j.driver.Driver;
import org.neo4j.driver.Session;
import org.neo4j.driver.Result;
import org.neo4j.driver.Record;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 院校对比服务
 */
@Service
public class CompareService {

    private static final Logger log = LoggerFactory.getLogger(CompareService.class);

    private final Driver driver;

    public CompareService(Driver driver) {
        this.driver = driver;
    }

    /**
     * 批量对比多所院校的数据
     *
     * @param schoolNames 学校名称列表
     * @param majorName   专业名称（可选，null或空表示查全校数据）
     * @return 对比数据列表
     */
    public List<CompareDTO> compareSchools(List<String> schoolNames, String majorName) {
        if (schoolNames == null || schoolNames.isEmpty()) {
            log.warn("学校名称列表为空");
            return new ArrayList<>();
        }

        log.info("开始对比院校: schoolNames={}, majorName={}", schoolNames, majorName);

        // 安全处理：空字符串转为 null
        if (majorName != null && majorName.trim().isEmpty()) {
            majorName = null;
        }

        List<CompareDTO> results = new ArrayList<>();

        try (Session session = driver.session()) {
            String cypher = buildCompareCypher();
            log.info("执行的 Cypher:\n{}", cypher);

            // 使用 HashMap 确保可以正确传递 null 参数
            Map<String, Object> params = new HashMap<>();
            params.put("schoolNames", schoolNames);
            params.put("majorName", majorName);
            log.info("参数: schoolNames.size={}, majorName={}", schoolNames.size(), majorName);

            Result result = session.run(cypher, params);
            log.info("查询完成，开始处理结果...");

            int count = 0;
            while (result.hasNext()) {
                Record record = result.next();
                log.debug("处理第 {} 条记录: keys={}", count + 1, record.keys());
                CompareDTO dto = mapToCompareDTO(record);
                results.add(dto);
                count++;
            }

            log.info("对比完成，共获取 {} 所院校数据", results.size());

        } catch (Exception e) {
            log.error("执行 Cypher 查询时发生错误", e);
            throw new RuntimeException("数据库查询失败: " + e.getClass().getSimpleName() + " - " + e.getMessage(), e);
        }

        return results;
    }

    /**
     * 构建对比查询 Cypher
     * 使用简单的聚合方式确保查询稳定
     */
    private String buildCompareCypher() {
        StringBuilder cypher = new StringBuilder();

        // 匹配学校
        cypher.append("MATCH (u:University)\n");
        cypher.append("WHERE u.name IN $schoolNames\n");

        // 可选匹配招生计划（只匹配有效的）
        cypher.append("OPTIONAL MATCH (u)-[:HAS_DEPARTMENT]->(d:Department)-[:OFFERS]->(ap:AdmissionPlan)-[:FOR_MAJOR]->(m:Major)\n");

        // 可选匹配评分（User→University）和收藏（User→AdmissionPlan）
        cypher.append("OPTIONAL MATCH (u)<-[r:RATED]-()\n");
        cypher.append("OPTIONAL MATCH (ap)<-[f:FAVORITES]-()\n");

        // 聚合
        cypher.append("RETURN u.name AS schoolName,\n");
        cypher.append("       coalesce(u.code, '') AS schoolCode,\n");
        cypher.append("       coalesce(u.level, '') AS level,\n");
        cypher.append("       sum(ap.admissionCount) AS majorAdmissionCount,\n");
        cypher.append("       avg(ap.score2024) AS avgScoreLine,\n");
        cypher.append("       avg(r.score) AS avgRating,\n");
        cypher.append("       count(DISTINCT r) AS ratingCount,\n");
        cypher.append("       count(DISTINCT f) AS favoriteCount");

        return cypher.toString();
    }

    /**
     * 将查询结果映射到 DTO
     */
    private CompareDTO mapToCompareDTO(Record record) {
        CompareDTO dto = new CompareDTO();

        dto.setSchoolName(safeGetString(record, "schoolName"));
        dto.setSchoolCode(safeGetString(record, "schoolCode"));
        dto.setLevel(safeGetString(record, "level"));
        dto.setMajorAdmissionCount(safeGetInt(record, "majorAdmissionCount"));
        dto.setAvgScoreLine(safeGetDouble(record, "avgScoreLine"));
        dto.setAvgRating(safeGetDouble(record, "avgRating"));
        dto.setRatingCount(safeGetInt(record, "ratingCount"));
        dto.setFavoriteCount(safeGetInt(record, "favoriteCount"));

        return dto;
    }

    private String safeGetString(Record record, String key) {
        if (record.containsKey(key) && !record.get(key).isNull()) {
            try {
                return record.get(key).asString();
            } catch (Exception e) {
                log.warn("解析字符串字段 {} 失败: {}", key, e.getMessage());
                return null;
            }
        }
        return null;
    }

    private Integer safeGetInt(Record record, String key) {
        if (record.containsKey(key) && !record.get(key).isNull()) {
            try {
                Object value = record.get(key).asObject();
                if (value instanceof Number) {
                    return ((Number) value).intValue();
                }
                return Integer.parseInt(value.toString());
            } catch (Exception e) {
                log.warn("解析整数字段 {} 失败: {}", key, e.getMessage());
                return 0;
            }
        }
        return 0;
    }

    private Double safeGetDouble(Record record, String key) {
        if (record.containsKey(key) && !record.get(key).isNull()) {
            try {
                return record.get(key).asDouble();
            } catch (Exception e) {
                log.warn("解析浮点字段 {} 失败: {}", key, e.getMessage());
                return 0.0;
            }
        }
        return 0.0;
    }
}
