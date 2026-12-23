package com.example.kaoyankg.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RecommendResultDTO {

    private String schoolName;      // 学校名称
    private String schoolCode;       // 学校代码
    private String location;        // 所在地区
    private String level;          // 学科层次（保留字段）
    private String collegeName;    // 学院名称
    private String majorName;      // 专业名称
    private String direction;      // 研究方向

    // ========== 重构后的字段 ==========

    private Integer historyScore;  // 历年分数线（使用包装类，支持null）
    private String subjects;        // 初试科目
    private String recommendType;   // 推荐评估（保底/稳妥/冲刺/高危）

    private int parsedScore;        // 用户预估分数
    private Integer scoreDiff;      // 分差（使用包装类，支持null）

    // ========== 收藏功能字段 ==========
    private Boolean isFavorite;      // 是否已收藏（用于前端渲染星星状态）
    private String planKey;          // 收藏计划标识（schoolName + collegeName + majorName + direction，用于唯一标识）

    // ========== 新增字段：拟招生人数 & 指导教师 ==========
    private Integer admissionCount;  // 拟招生人数（从 Neo4j AdmissionPlan.admissionCount 获取）
    private String tutors;            // 指导教师（从 Neo4j AdmissionPlan.tutors 获取，格式为逗号分隔的导师姓名）

    // ========== 专业为空时的聚合字段 ==========
    // 当用户未选择专业时，后端按学校聚合返回多个专业，用换行符分隔
    private String majorNames;
}
