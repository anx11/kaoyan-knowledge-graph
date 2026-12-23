package com.example.kaoyankg.controller;

import com.example.kaoyankg.dto.GraphDataDTO;
import com.example.kaoyankg.dto.GraphSearchResultDTO;
import com.example.kaoyankg.dto.HotMajorDTO;
import com.example.kaoyankg.dto.ScoreTrendDTO;
import com.example.kaoyankg.dto.SchoolDetailDTO;
import com.example.kaoyankg.service.GraphService;
import com.example.kaoyankg.service.ScoreLineService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/graph")
public class GraphController {

    @Autowired
    private GraphService graphService;

    @Autowired
    private ScoreLineService scoreLineService;

    @GetMapping("/school")
    public ResponseEntity<Map<String, Object>> getSchoolGraph(
            @RequestParam("schoolName") String schoolName) {
        Map<String, Object> response = new HashMap<>();
        try {
            GraphDataDTO data = graphService.getSchoolGraph(schoolName);
            response.put("success", true);
            response.put("data", data);
            response.put("nodeCount", data.getNodes().size());
            response.put("linkCount", data.getLinks().size());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "查询图谱失败：" + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    @GetMapping("/school/detail")
    public ResponseEntity<Map<String, Object>> getSchoolDetail(
            @RequestParam("schoolName") String schoolName) {
        Map<String, Object> response = new HashMap<>();
        try {
            SchoolDetailDTO data = graphService.getSchoolDetail(schoolName);
            response.put("success", true);
            response.put("data", data);
            response.put("majorCount", data.getMajors() != null ? data.getMajors().size() : 0);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "查询学校详情失败：" + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * 按关键词搜索图谱生态（支持专业/方向关键词）
     * 返回：ECharts 图谱数据 + 按学校聚合的卡片列表
     */
    @GetMapping("/search")
    public ResponseEntity<Map<String, Object>> searchGraph(
            @RequestParam("keyword") String keyword) {
        Map<String, Object> response = new HashMap<>();
        try {
            GraphSearchResultDTO data = graphService.searchGraphByKeyword(keyword);
            response.put("success", true);
            response.put("data", data);
            response.put("nodeCount", data.getGraph().getNodes().size());
            response.put("linkCount", data.getGraph().getLinks().size());
            response.put("schoolCount", data.getSchools().size());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "图谱检索失败：" + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * 获取专业热度排行榜 TOP 10
     * 按开设该专业的院校数量降序排列
     */
    @GetMapping("/hot-majors")
    public ResponseEntity<Map<String, Object>> getHotMajors() {
        Map<String, Object> response = new HashMap<>();
        try {
            List<HotMajorDTO> data = graphService.getHotMajorRank();
            response.put("success", true);
            response.put("data", data);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "查询热度排行失败：" + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    /**
     * 获取某学校某专业的历年分数线趋势
     */
    @GetMapping("/score-trend")
    public ResponseEntity<Map<String, Object>> getScoreTrend(
            @RequestParam("schoolName") String schoolName,
            @RequestParam(value = "majorName", required = false) String majorName) {
        Map<String, Object> response = new HashMap<>();
        try {
            List<ScoreTrendDTO> data;
            if (majorName != null && !majorName.isEmpty()) {
                data = scoreLineService.getScoreTrendBySchoolAndMajor(schoolName, majorName);
            } else {
                data = scoreLineService.getScoreTrendBySchool(schoolName);
            }
            response.put("success", true);
            response.put("data", data);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "查询历年分数线失败：" + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }
}
