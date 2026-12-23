package com.example.kaoyankg.dto;

import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * ECharts 图谱专用扁平化 DTO
 * nodes：节点列表（学校/学院/专业）
 * links：连线列表（学校-学院 / 学院-专业）
 */
@Data
public class GraphDataDTO {

    private List<Map<String, Object>> nodes;
    private List<Map<String, Object>> links;
}
