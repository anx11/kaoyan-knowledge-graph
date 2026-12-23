package com.example.kaoyankg.dto;

import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 图谱检索统一返回结构
 * graph：ECharts 力导向图数据（nodes + links）
 * schools：按学校聚合的卡片列表
 */
@Data
public class GraphSearchResultDTO {

    private GraphDataDTO graph;
    private List<SchoolCardDTO> schools;
}
