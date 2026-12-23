package com.example.kaoyankg.repository;

import com.example.kaoyankg.entity.ScoreLine;
import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.data.neo4j.repository.query.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

/**
 * 历年分数线 Repository
 */
@Repository
public interface ScoreLineRepository extends Neo4jRepository<ScoreLine, Long> {

    /**
     * 查询某招生方向的历年分数线
     * 
     * @param planId 招生方向ID
     * @return 历年分数线列表（按年份降序）
     */
    @Query("""
        MATCH (ap:AdmissionPlan {id: toInteger($planId)})-[r:HAS_SCORE]->(sl:ScoreLine)
        RETURN sl.id AS id,
               sl.year AS year,
               sl.score AS score,
               sl.maxScore AS maxScore,
               sl.minScore AS minScore,
               sl.avgScore AS avgScore,
               sl.enrollCount AS enrollCount,
               sl.type AS type,
               sl.note AS note
        ORDER BY sl.year DESC
        """)
    List<Object> findByPlanId(@Param("planId") String planId);

    /**
     * 查询某学校某专业的历年分数线
     * 
     * @param schoolName 学校名称
     * @param majorName 专业名称
     * @return 历年分数线列表
     */
    @Query("""
        MATCH (univ:University {name: $schoolName})-[:HAS_DEPARTMENT]->(:Department)-[:OFFERS]->(ap:AdmissionPlan)-[:FOR_MAJOR]->(m:Major {name: $majorName})
        OPTIONAL MATCH (ap)-[:HAS_SCORE]->(sl:ScoreLine)
        RETURN sl.year AS year,
               sl.score AS score,
               sl.maxScore AS maxScore,
               sl.minScore AS minScore,
               sl.avgScore AS avgScore,
               sl.enrollCount AS enrollCount,
               ap.direction AS direction
        ORDER BY sl.year DESC
        """)
    List<Object> findBySchoolAndMajor(@Param("schoolName") String schoolName, 
                                       @Param("majorName") String majorName);

    /**
     * 批量导入历年分数线（支持历史数据导入）
     * 
     * @param batch 分数线数据批次
     */
    @Query("""
        UNWIND $batch AS row
        // 创建或更新分数线节点
        MERGE (sl:ScoreLine {year: row.year, planId: row.planId})
        SET sl.score = row.score,
            sl.maxScore = row.maxScore,
            sl.minScore = row.minScore,
            sl.avgScore = row.avgScore,
            sl.enrollCount = row.enrollCount,
            sl.type = row.type,
            sl.note = row.note
        // 建立招生方向与分数线的关联关系
        WITH sl, row
        MATCH (ap:AdmissionPlan {id: toInteger(row.planId)})
        MERGE (ap)-[:HAS_SCORE]->(sl)
        """)
    void batchImportScoreLines(@Param("batch") List<Map<String, Object>> batch);
}
