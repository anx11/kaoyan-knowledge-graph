package com.example.kaoyankg.controller;

import com.example.kaoyankg.dto.CompareDTO;
import com.example.kaoyankg.dto.CompareRequest;
import com.example.kaoyankg.dto.Result;
import com.example.kaoyankg.service.CompareService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 院校对比 Controller
 */
@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/compare")
public class CompareController {

    private static final int MAX_SCHOOLS = 3;

    @Autowired
    private CompareService compareService;

    /**
     * 批量对比院校数据
     * 
     * @param request 包含学校名称列表和可选的专业名称
     * @return 对比结果列表
     */
    @PostMapping("/schools")
    public Result<List<CompareDTO>> compareSchools(@RequestBody CompareRequest request) {
        // 参数校验
        if (request == null || request.getSchoolNames() == null || request.getSchoolNames().isEmpty()) {
            return Result.error("请选择要对比的院校");
        }

        List<String> schoolNames = request.getSchoolNames();
        
        // 限制最多3所院校
        if (schoolNames.size() > MAX_SCHOOLS) {
            return Result.error("最多只能对比 " + MAX_SCHOOLS + " 所院校");
        }

        try {
            List<CompareDTO> results = compareService.compareSchools(
                schoolNames, 
                request.getMajorName()
            );
            return Result.success("对比成功", results);
        } catch (Exception e) {
            e.printStackTrace();
            String errorMsg = e.getMessage();
            if (errorMsg == null || errorMsg.isEmpty()) {
                errorMsg = e.getClass().getSimpleName();
            }
            return Result.error("对比失败: " + errorMsg);
        }
    }

    /**
     * 获取院校列表（用于搜索选择）
     * 
     * @param keyword 搜索关键字
     * @return 匹配的院校列表
     */
    @GetMapping("/search")
    public Result<List<String>> searchSchools(@RequestParam("keyword") String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return Result.error("请输入搜索关键字");
        }

        try {
            // 这里可以调用现有的院校搜索服务
            // 暂时返回空列表，前端可以使用已有的搜索接口
            return Result.success("搜索成功", List.of());
        } catch (Exception e) {
            return Result.error("搜索失败: " + e.getMessage());
        }
    }
}
