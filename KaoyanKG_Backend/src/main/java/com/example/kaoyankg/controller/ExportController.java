package com.example.kaoyankg.controller;

import com.example.kaoyankg.service.CsvExportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/export")
public class ExportController {

    @Autowired
    private CsvExportService csvExportService;

    /**
     * 导出全部图谱数据为 CSV 文件
     *
     * @param outputDir 可选参数，指定输出目录，默认 ~/neo4j_import
     */
    @GetMapping("/csv/all")
    public ResponseEntity<Map<String, Object>> exportAllCsv(
            @RequestParam(value = "outputDir", required = false) String outputDir) {

        String targetDir = (outputDir != null && !outputDir.isEmpty())
                ? outputDir
                : csvExportService.getDefaultExportDir();

        Map<String, Object> result = csvExportService.exportAllToCsv(targetDir);

        if (Boolean.TRUE.equals(result.get("success"))) {
            return ResponseEntity.ok(result);
        } else {
            return ResponseEntity.internalServerError().body(result);
        }
    }

    /**
     * 导出指定学校的图谱数据为 CSV 文件
     *
     * @param schoolName 学校名称
     * @param outputDir 可选参数，指定输出目录，默认 ~/neo4j_import
     */
    @GetMapping("/csv/school")
    public ResponseEntity<Map<String, Object>> exportSchoolCsv(
            @RequestParam("schoolName") String schoolName,
            @RequestParam(value = "outputDir", required = false) String outputDir) {

        String targetDir = (outputDir != null && !outputDir.isEmpty())
                ? outputDir
                : csvExportService.getDefaultExportDir();

        Map<String, Object> result = csvExportService.exportSchoolToCsv(schoolName, targetDir);

        if (Boolean.TRUE.equals(result.get("success"))) {
            return ResponseEntity.ok(result);
        } else {
            return ResponseEntity.internalServerError().body(result);
        }
    }

    /**
     * 获取默认导出目录
     */
    @GetMapping("/csv/default-dir")
    public ResponseEntity<Map<String, Object>> getDefaultDir() {
        return ResponseEntity.ok(Map.of(
                "success", true,
                "defaultDir", csvExportService.getDefaultExportDir()
        ));
    }
}
