package com.example.kaoyankg.dto;

import lombok.Data;
import java.util.List;

/**
 * 院校对比请求/响应对象
 */
@Data
public class CompareRequest {
    
    /**
     * 要对比的学校名称列表（最多3所）
     */
    private List<String> schoolNames;
    
    /**
     * 目标专业名称（可选，用于筛选特定专业的数据）
     */
    private String majorName;
}
