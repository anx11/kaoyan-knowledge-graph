package com.example.kaoyankg.service;

import com.example.kaoyankg.dto.ScoreLineDTO;
import com.example.kaoyankg.dto.ScoreTrendDTO;
import com.example.kaoyankg.repository.ScoreLineRepository;
import org.neo4j.driver.Driver;
import org.neo4j.driver.Record;
import org.neo4j.driver.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 历年分数线 Service
 */
@Service
public class ScoreLineService {

    @Autowired
    private ScoreLineRepository scoreLineRepository;

    @Autowired
    private Driver neo4jDriver;

    /**
     * 获取某招生方向的历年分数线
     */
    public List<ScoreLineDTO> getScoreLinesByPlanId(String planId) {
        List<Object> results = scoreLineRepository.findByPlanId(planId);
        return results.stream()
                .map(this::parseScoreLineDTO)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    /**
     * 获取某学校某专业的历年分数线趋势
     */
    public List<ScoreTrendDTO> getScoreTrendBySchoolAndMajor(String schoolName, String majorName) {
        List<Object> results = scoreLineRepository.findBySchoolAndMajor(schoolName, majorName);
        
        // 按专业方向分组
        Map<String, List<ScoreTrendDTO.ScoreDataPoint>> trendMap = new LinkedHashMap<>();
        
        for (Object result : results) {
            if (result instanceof Record record) {
                Integer year = record.get("year") != null && !record.get("year").isNull() 
                        ? record.get("year").asInt() : null;
                Integer score = record.get("score") != null && !record.get("score").isNull() 
                        ? record.get("score").asInt() : null;
                String direction = record.get("direction") != null && !record.get("direction").isNull() 
                        ? record.get("direction").asString() : "默认";
                
                if (year != null && score != null) {
                    String key = direction != null ? direction : "默认";
                    trendMap.computeIfAbsent(key, k -> new ArrayList<>())
                            .add(new ScoreTrendDTO.ScoreDataPoint(year, score, null));
                }
            }
        }
        
        // 转换为 DTO 列表
        List<ScoreTrendDTO> trends = new ArrayList<>();
        for (Map.Entry<String, List<ScoreTrendDTO.ScoreDataPoint>> entry : trendMap.entrySet()) {
            List<ScoreTrendDTO.ScoreDataPoint> sorted = entry.getValue().stream()
                    .sorted(Comparator.comparing(ScoreTrendDTO.ScoreDataPoint::getYear))
                    .collect(Collectors.toList());
            trends.add(new ScoreTrendDTO(schoolName, majorName, entry.getKey(), sorted, null));
        }
        
        return trends;
    }

    /**
     * 获取某学校所有专业的历年分数线趋势
     */
    public List<ScoreTrendDTO> getScoreTrendBySchool(String schoolName) {
        // 查询学校下所有招生方向的历年分数线
        // 注意：历年分数存储在 AdmissionPlan 节点的 score2023, score2024, score2025 属性上
        String cypher = """
            MATCH (univ:University {name: $schoolName})-[:HAS_DEPARTMENT]->(:Department)-[:OFFERS]->(ap:AdmissionPlan)-[:FOR_MAJOR]->(m:Major)
            WHERE ap.score2023 IS NOT NULL OR ap.score2024 IS NOT NULL OR ap.score2025 IS NOT NULL
            RETURN m.name AS majorName,
                   ap.direction AS direction,
                   ap.score2023 AS score2023,
                   ap.score2024 AS score2024,
                   ap.score2025 AS score2025
            LIMIT 20
            """;
        
        try (org.neo4j.driver.Session session = neo4jDriver.session()) {
            var results = session.run(cypher, Map.of("schoolName", schoolName)).list();
            
            // 按专业方向分组
            Map<String, List<ScoreTrendDTO.ScoreDataPoint>> trendMap = new LinkedHashMap<>();
            
            for (var record : results) {
                String majorName = record.get("majorName") != null ? record.get("majorName").asString() : "未知";
                String direction = record.get("direction") != null ? record.get("direction").asString() : "默认";
                String key = majorName + " - " + direction;
                
                // 从 AdmissionPlan 节点获取历年分数
                List<ScoreTrendDTO.ScoreDataPoint> dataPoints = new ArrayList<>();
                
                if (record.get("score2023") != null && !record.get("score2023").isNull()) {
                    dataPoints.add(new ScoreTrendDTO.ScoreDataPoint(2023, record.get("score2023").asInt(), null));
                }
                if (record.get("score2024") != null && !record.get("score2024").isNull()) {
                    dataPoints.add(new ScoreTrendDTO.ScoreDataPoint(2024, record.get("score2024").asInt(), null));
                }
                if (record.get("score2025") != null && !record.get("score2025").isNull()) {
                    dataPoints.add(new ScoreTrendDTO.ScoreDataPoint(2025, record.get("score2025").asInt(), null));
                }
                
                if (!dataPoints.isEmpty()) {
                    trendMap.put(key, dataPoints);
                }
            }
            
            // 转换为 DTO 列表
            List<ScoreTrendDTO> trends = new ArrayList<>();
            for (Map.Entry<String, List<ScoreTrendDTO.ScoreDataPoint>> entry : trendMap.entrySet()) {
                String[] parts = entry.getKey().split(" - ", 2);
                String majorName = parts[0];
                String direction = parts.length > 1 ? parts[1] : "默认";
                
                List<ScoreTrendDTO.ScoreDataPoint> sorted = entry.getValue().stream()
                        .sorted(Comparator.comparing(ScoreTrendDTO.ScoreDataPoint::getYear))
                        .collect(Collectors.toList());
                
                trends.add(new ScoreTrendDTO(schoolName, majorName, direction, sorted, null));
            }
            
            return trends;
        }
    }

    /**
     * 批量导入历年分数线
     */
    public void batchImportScoreLines(List<Map<String, Object>> batch) {
        scoreLineRepository.batchImportScoreLines(batch);
    }

    /**
     * 解析 ScoreLineDTO
     */
    private ScoreLineDTO parseScoreLineDTO(Object result) {
        if (!(result instanceof Record record)) {
            return null;
        }
        
        ScoreLineDTO dto = new ScoreLineDTO();
        dto.setYear(getIntValue(record, "year"));
        dto.setScore(getIntValue(record, "score"));
        dto.setMaxScore(getIntValue(record, "maxScore"));
        dto.setMinScore(getIntValue(record, "minScore"));
        dto.setAvgScore(getIntValue(record, "avgScore"));
        dto.setEnrollCount(getIntValue(record, "enrollCount"));
        dto.setType(getStringValue(record, "type"));
        
        return dto;
    }

    private Integer getIntValue(Record record, String key) {
        Value value = record.get(key);
        if (value == null || value.isNull()) {
            return null;
        }
        return value.asInt();
    }

    private String getStringValue(Record record, String key) {
        Value value = record.get(key);
        if (value == null || value.isNull()) {
            return null;
        }
        return value.asString();
    }
}
