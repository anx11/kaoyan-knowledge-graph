package com.example.kaoyankg.service;

import com.example.kaoyankg.dto.ScoreLineDTO;
import com.example.kaoyankg.dto.ScoreTrendDTO;
import org.neo4j.driver.Driver;
import org.neo4j.driver.Record;
import org.neo4j.driver.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 历年分数线 Service
 * 分数线统一存储在 AdmissionPlan 节点的 score2023 / score2024 / score2025 属性上
 */
@Service
public class ScoreLineService {

    @Autowired
    private Driver neo4jDriver;

    /**
     * 获取某招生方向的历年分数线
     */
    public List<ScoreLineDTO> getScoreLinesByPlanId(String planId) {
        String cypher = """
            MATCH (ap:AdmissionPlan {id: $planId})
            RETURN ap.score2023 AS score2023,
                   ap.score2024 AS score2024,
                   ap.score2025 AS score2025
            """;

        List<ScoreLineDTO> result = new ArrayList<>();
        try (org.neo4j.driver.Session session = neo4jDriver.session()) {
            List<Record> records = session.run(cypher,
                    org.neo4j.driver.Values.parameters("planId", planId)).list();
            if (records.isEmpty()) {
                return result;
            }
            Record record = records.get(0);
            addScoreLine(result, 2025, getIntValue(record, "score2025"));
            addScoreLine(result, 2024, getIntValue(record, "score2024"));
            addScoreLine(result, 2023, getIntValue(record, "score2023"));
        }
        return result;
    }

    /**
     * 获取某学校某专业的历年分数线趋势
     */
    public List<ScoreTrendDTO> getScoreTrendBySchoolAndMajor(String schoolName, String majorName) {
        String cypher = """
            MATCH (univ:University {name: $schoolName})-[:HAS_DEPARTMENT]->(:Department)-[:OFFERS]->(ap:AdmissionPlan)-[:FOR_MAJOR]->(m:Major {name: $majorName})
            WHERE ap.score2023 IS NOT NULL OR ap.score2024 IS NOT NULL OR ap.score2025 IS NOT NULL
            RETURN DISTINCT ap.direction AS direction,
                   ap.score2023 AS score2023,
                   ap.score2024 AS score2024,
                   ap.score2025 AS score2025
            ORDER BY ap.direction
            """;

        Map<String, List<ScoreTrendDTO.ScoreDataPoint>> grouped = new LinkedHashMap<>();
        try (org.neo4j.driver.Session session = neo4jDriver.session()) {
            List<Record> records = session.run(cypher,
                    org.neo4j.driver.Values.parameters(
                            "schoolName", schoolName,
                            "majorName", majorName)).list();
            for (Record record : records) {
                String direction = getStringValue(record, "direction");
                if (direction == null || direction.isBlank()) {
                    direction = "默认";
                }
                List<ScoreTrendDTO.ScoreDataPoint> points = grouped.computeIfAbsent(direction, k -> new ArrayList<>());
                addPoint(points, 2023, getIntValue(record, "score2023"));
                addPoint(points, 2024, getIntValue(record, "score2024"));
                addPoint(points, 2025, getIntValue(record, "score2025"));
            }
        }

        return toTrendList(schoolName, majorName, grouped);
    }

    /**
     * 获取某学校所有专业的历年分数线趋势
     */
    public List<ScoreTrendDTO> getScoreTrendBySchool(String schoolName) {
        String cypher = """
            MATCH (univ:University {name: $schoolName})-[:HAS_DEPARTMENT]->(:Department)-[:OFFERS]->(ap:AdmissionPlan)-[:FOR_MAJOR]->(m:Major)
            WHERE ap.score2023 IS NOT NULL OR ap.score2024 IS NOT NULL OR ap.score2025 IS NOT NULL
            RETURN DISTINCT m.name AS majorName,
                   ap.direction AS direction,
                   ap.score2023 AS score2023,
                   ap.score2024 AS score2024,
                   ap.score2025 AS score2025
            ORDER BY m.name, ap.direction
            """;

        Map<String, List<ScoreTrendDTO.ScoreDataPoint>> trendMap = new LinkedHashMap<>();
        Map<String, String[]> meta = new LinkedHashMap<>();
        try (org.neo4j.driver.Session session = neo4jDriver.session()) {
            List<Record> records = session.run(cypher,
                    org.neo4j.driver.Values.parameters("schoolName", schoolName)).list();
            for (Record record : records) {
                String majorName = getStringValue(record, "majorName");
                String direction = getStringValue(record, "direction");
                if (majorName == null || majorName.isBlank()) {
                    majorName = "未知";
                }
                if (direction == null || direction.isBlank()) {
                    direction = "默认";
                }
                String key = majorName + " - " + direction;
                meta.putIfAbsent(key, new String[]{majorName, direction});
                List<ScoreTrendDTO.ScoreDataPoint> points = trendMap.computeIfAbsent(key, k -> new ArrayList<>());
                addPoint(points, 2023, getIntValue(record, "score2023"));
                addPoint(points, 2024, getIntValue(record, "score2024"));
                addPoint(points, 2025, getIntValue(record, "score2025"));
            }
        }

        List<ScoreTrendDTO> trends = new ArrayList<>();
        for (Map.Entry<String, List<ScoreTrendDTO.ScoreDataPoint>> entry : trendMap.entrySet()) {
            String[] m = meta.get(entry.getKey());
            List<ScoreTrendDTO.ScoreDataPoint> sorted = entry.getValue().stream()
                    .sorted(Comparator.comparing(ScoreTrendDTO.ScoreDataPoint::getYear))
                    .toList();
            if (!sorted.isEmpty()) {
                trends.add(new ScoreTrendDTO(schoolName, m[0], m[1], sorted, null));
            }
        }
        return trends;
    }

    private void addScoreLine(List<ScoreLineDTO> result, int year, Integer score) {
        if (score != null) {
            ScoreLineDTO dto = new ScoreLineDTO();
            dto.setYear(year);
            dto.setScore(score);
            result.add(dto);
        }
    }

    private void addPoint(List<ScoreTrendDTO.ScoreDataPoint> points, int year, Integer score) {
        if (score != null) {
            points.add(new ScoreTrendDTO.ScoreDataPoint(year, score, null));
        }
    }

    private List<ScoreTrendDTO> toTrendList(String schoolName, String majorName,
                                            Map<String, List<ScoreTrendDTO.ScoreDataPoint>> grouped) {
        List<ScoreTrendDTO> trends = new ArrayList<>();
        for (Map.Entry<String, List<ScoreTrendDTO.ScoreDataPoint>> entry : grouped.entrySet()) {
            List<ScoreTrendDTO.ScoreDataPoint> sorted = entry.getValue().stream()
                    .distinct()
                    .sorted(Comparator.comparing(ScoreTrendDTO.ScoreDataPoint::getYear))
                    .toList();
            if (!sorted.isEmpty()) {
                trends.add(new ScoreTrendDTO(schoolName, majorName, entry.getKey(), sorted, null));
            }
        }
        return trends;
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
