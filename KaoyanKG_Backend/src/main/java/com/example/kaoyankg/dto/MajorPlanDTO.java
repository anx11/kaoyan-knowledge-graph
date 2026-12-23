package com.example.kaoyankg.dto;

import lombok.Data;

/**
 * 专业招生计划 DTO
 * 用于 SchoolDetailDTO.majors 列表
 */
@Data
public class MajorPlanDTO {

    /** 专业名称 */
    private String majorName;

    /** 专业代码 */
    private String majorCode;

    /** 学位类型：学术学位 / 专业学位 */
    private String degreeType;

    /** 研究方向 */
    private String direction;

    /** 学习模式：全日制 / 非全日制 */
    private String studyMode;

    /** 考试方式 */
    private String examMode;

    /** 招生人数 */
    private Long admissionCount;

    /** 初试科目 */
    private String examSubjects;

    /** 近三年历史分数线 JSON 字符串 */
    private String historyScores;

    /** 最新分数线（2025年） */
    private Integer scoreLine;

    /** 指导教师 */
    private String tutor;

    /** 专项计划 */
    private String specialPlan;
}
