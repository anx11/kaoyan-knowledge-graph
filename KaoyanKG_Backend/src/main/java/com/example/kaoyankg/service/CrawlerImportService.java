package com.example.kaoyankg.service;

import com.example.kaoyankg.dto.ImportResult;
import com.example.kaoyankg.repository.CrawlerImportRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/**
 * 爬虫数据导入 Service
 * 
 * 核心设计：
 * 1. 流式读取CSV（不全部加载到内存，防OOM）
 * 2. 每2000行打包一次批量写入
 * 3. 使用UNWIND进行批量数据库操作
 * 4. 使用MERGE实现增量更新（不删除已有数据）
 */
@Service
public class CrawlerImportService {

    private static final Logger log = LoggerFactory.getLogger(CrawlerImportService.class);

    /** 批量写入的阈值 */
    private static final int BATCH_SIZE = 2000;

    @Autowired
    private CrawlerImportRepository repository;

    /**
     * 从研招网爬虫CSV文件导入数据
     * 
     * @param file 上传的CSV文件
     * @return ImportResult 导入结果统计
     */
    public ImportResult importFromCrawlerCSV(MultipartFile file) {
        ImportResult result = new ImportResult();
        
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            
            // 第一步：读取表头
            String header = reader.readLine();
            if (header == null || header.trim().isEmpty()) {
                result.setStatusMessage("CSV文件为空");
                result.setCompleted(true);
                return result;
            }

            // 解析表头，建立字段索引映射
            String[] headers = parseCsvLine(header);
            Map<String, Integer> headerMap = buildHeaderIndexMap(headers);
            
            log.info("CSV表头: {}", Arrays.toString(headers));
            
            // 验证必要字段
            if (!validateHeaders(headerMap)) {
                result.setStatusMessage("CSV字段不完整，缺少必要字段");
                result.setCompleted(true);
                result.incrementError();
                return result;
            }

            // 初始化批次容器
            List<Map<String, Object>> universityBatch = new ArrayList<>(BATCH_SIZE);
            List<Map<String, Object>> departmentBatch = new ArrayList<>(BATCH_SIZE);
            List<Map<String, Object>> majorBatch = new ArrayList<>(BATCH_SIZE);
            List<Map<String, Object>> planBatch = new ArrayList<>(BATCH_SIZE);
            List<Map<String, Object>> universityDeptBatch = new ArrayList<>(BATCH_SIZE);
            List<Map<String, Object>> deptPlanBatch = new ArrayList<>(BATCH_SIZE);
            List<Map<String, Object>> planMajorBatch = new ArrayList<>(BATCH_SIZE);
            List<Map<String, Object>> provinceBatch = new ArrayList<>(BATCH_SIZE);
            List<Map<String, Object>> universityProvinceBatch = new ArrayList<>(BATCH_SIZE);

            // 用于去重的Set（内存占用可控）
            Set<String> seenUniversities = new HashSet<>();
            Set<String> seenDepartments = new HashSet<>();
            Set<String> seenMajors = new HashSet<>();
            Set<String> seenPlans = new HashSet<>();
            Set<String> seenProvinces = new HashSet<>();

            String line;
            int lineNumber = 1;
            int totalLines = countLines(file);

            result.setTotalCount(totalLines);
            result.setStatusMessage("开始解析CSV文件...");

            // 第二步：逐行读取并处理
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                
                // 跳过空行
                if (line.trim().isEmpty()) {
                    continue;
                }

                try {
                    // 解析CSV行
                    String[] values = parseCsvLine(line);
                    Map<String, String> row = parseRow(headerMap, headers, values);

                    // 生成唯一标识
                    String schoolName = row.get("schoolName");
                    String deptName = row.get("department");
                    String majorCode = row.get("majorCode");
                    String direction = row.get("direction");
                    String provinceName = row.get("province");
                    
                    if (schoolName == null || schoolName.trim().isEmpty()) {
                        continue;
                    }

                    // 生成唯一ID
                    String uniDeptId = generateUniqueId(schoolName, deptName);
                    String planId = generatePlanId(schoolName, deptName, majorCode, direction);

                    // 收集数据（去重）
                    collectUniversityData(universityBatch, seenUniversities, row);
                    collectDepartmentData(departmentBatch, seenDepartments, row, uniDeptId);
                    collectMajorData(majorBatch, seenMajors, row);
                    collectPlanData(planBatch, seenPlans, row, planId);
                    
                    // 收集关系数据
                    collectUniversityDepartmentRelation(universityDeptBatch, schoolName, uniDeptId);
                    collectDepartmentPlanRelation(deptPlanBatch, uniDeptId, planId);
                    collectPlanMajorRelation(planMajorBatch, planId, majorCode);
                    
                    // 省份数据（如果包含）
                    if (provinceName != null && !provinceName.trim().isEmpty()) {
                        collectProvinceData(provinceBatch, seenProvinces, provinceName);
                        collectUniversityProvinceRelation(universityProvinceBatch, schoolName, provinceName);
                    }

                    result.incrementSuccess();

                    // 达到批次阈值，执行批量写入并清空内存
                    if (planBatch.size() >= BATCH_SIZE) {
                        int currentBatch = (int) (result.getProcessedCount() / BATCH_SIZE);
                        result.setProgress(currentBatch, (int) (totalLines / BATCH_SIZE) + 1);
                        result.setStatusMessage("正在处理第 " + currentBatch + " 批次...");

                        flushBatch(universityBatch, departmentBatch, majorBatch, planBatch,
                                universityDeptBatch, deptPlanBatch, planMajorBatch,
                                provinceBatch, universityProvinceBatch);

                        // 清空批次容器
                        clearBatches(universityBatch, departmentBatch, majorBatch, planBatch,
                                universityDeptBatch, deptPlanBatch, planMajorBatch,
                                provinceBatch, universityProvinceBatch);

                        log.info("已处理 {} / {} 行", result.getProcessedCount(), totalLines);
                    }

                } catch (Exception e) {
                    result.incrementError();
                    result.addError("第" + lineNumber + "行解析错误: " + e.getMessage());
                    log.warn("第{}行解析失败: {}", lineNumber, e.getMessage());
                }
            }

            // 第三步：处理剩余数据
            if (!planBatch.isEmpty()) {
                result.setStatusMessage("处理最后一批数据...");
                flushBatch(universityBatch, departmentBatch, majorBatch, planBatch,
                        universityDeptBatch, deptPlanBatch, planMajorBatch,
                        provinceBatch, universityProvinceBatch);
                
                clearBatches(universityBatch, departmentBatch, majorBatch, planBatch,
                        universityDeptBatch, deptPlanBatch, planMajorBatch,
                        provinceBatch, universityProvinceBatch);
            }

            result.setCompleted(true);
            result.setStatusMessage("导入完成");

            // 输出统计信息
            Map<String, Long> counts = repository.getNodeCounts();
            log.info("========== 导入完成统计 ==========");
            log.info("成功处理: {} 行", result.getSuccessCount());
            log.info("失败: {} 行", result.getErrorCount());
            log.info("当前数据库节点数量: 大学={}, 院系={}, 专业={}, 招生方向={}, 省份={}",
                    counts.get("universities"), counts.get("departments"),
                    counts.get("majors"), counts.get("plans"), counts.get("provinces"));

        } catch (IOException e) {
            result.setStatusMessage("文件读取失败: " + e.getMessage());
            result.setCompleted(true);
            log.error("CSV导入失败", e);
        }

        return result;
    }

    // ==================== 数据收集方法 ====================

    private void collectUniversityData(List<Map<String, Object>> batch, Set<String> seen,
                                      Map<String, String> row) {
        String schoolName = row.get("schoolName");
        if (schoolName == null || seen.contains(schoolName)) {
            return;
        }
        seen.add(schoolName);
        batch.add(Map.of(
                "schoolName", schoolName,
                "level", nullToEmpty(row.get("schoolLevel")),
                "type", nullToEmpty(row.get("schoolType")),
                "rank", parseInt(row.get("schoolRank"))
        ));
    }

    private void collectDepartmentData(List<Map<String, Object>> batch, Set<String> seen,
                                      Map<String, String> row, String uniDeptId) {
        if (seen.contains(uniDeptId)) {
            return;
        }
        seen.add(uniDeptId);
        batch.add(Map.of(
                "uniDeptId", uniDeptId,
                "deptName", nullToEmpty(row.get("department")),
                "schoolName", row.get("schoolName")
        ));
    }

    private void collectMajorData(List<Map<String, Object>> batch, Set<String> seen,
                                 Map<String, String> row) {
        String majorCode = row.get("majorCode");
        if (majorCode == null || seen.contains(majorCode)) {
            return;
        }
        seen.add(majorCode);
        batch.add(Map.of(
                "majorCode", majorCode,
                "majorName", nullToEmpty(row.get("majorName")),
                "degreeType", nullToEmpty(row.get("degreeType"))
        ));
    }

    private void collectPlanData(List<Map<String, Object>> batch, Set<String> seen,
                                Map<String, String> row, String planId) {
        if (seen.contains(planId)) {
            return;
        }
        seen.add(planId);
        batch.add(Map.of(
                "planId", planId,
                "direction", nullToEmpty(row.get("direction")),
                "examMode", nullToEmpty(row.get("examMode")),
                "studyMode", nullToEmpty(row.get("studyMode")),
                "admissionCount", parseInt(row.get("admissionCount"))
        ));
    }

    private void collectUniversityDepartmentRelation(List<Map<String, Object>> batch,
                                                    String schoolName, String uniDeptId) {
        batch.add(Map.of(
                "schoolName", schoolName,
                "uniDeptId", uniDeptId
        ));
    }

    private void collectDepartmentPlanRelation(List<Map<String, Object>> batch,
                                               String uniDeptId, String planId) {
        batch.add(Map.of(
                "uniDeptId", uniDeptId,
                "planId", planId
        ));
    }

    private void collectPlanMajorRelation(List<Map<String, Object>> batch,
                                          String planId, String majorCode) {
        batch.add(Map.of(
                "planId", planId,
                "majorCode", majorCode
        ));
    }

    private void collectProvinceData(List<Map<String, Object>> batch, Set<String> seen,
                                    String provinceName) {
        if (seen.contains(provinceName)) {
            return;
        }
        seen.add(provinceName);
        batch.add(Map.of("provinceName", provinceName));
    }

    private void collectUniversityProvinceRelation(List<Map<String, Object>> batch,
                                                   String schoolName, String provinceName) {
        batch.add(Map.of(
                "schoolName", schoolName,
                "provinceName", provinceName
        ));
    }

    // ==================== 批次写入方法 ====================

    private void flushBatch(List<Map<String, Object>> universities,
                           List<Map<String, Object>> departments,
                           List<Map<String, Object>> majors,
                           List<Map<String, Object>> plans,
                           List<Map<String, Object>> universityDeptRelations,
                           List<Map<String, Object>> deptPlanRelations,
                           List<Map<String, Object>> planMajorRelations,
                           List<Map<String, Object>> provinces,
                           List<Map<String, Object>> universityProvinceRelations) {
        
        log.debug("写入批次: universities={}, departments={}, majors={}, plans={}",
                universities.size(), departments.size(), majors.size(), plans.size());

        // 1. 写入节点
        repository.batchUpsertUniversities(universities);
        repository.batchUpsertDepartments(departments);
        repository.batchUpsertMajors(majors);
        repository.batchUpsertAdmissionPlans(plans);
        repository.batchUpsertProvinces(provinces);

        // 2. 写入关系
        repository.batchCreateUniversityDepartmentRelations(universityDeptRelations);
        repository.batchCreateDepartmentPlanRelations(deptPlanRelations);
        repository.batchCreatePlanMajorRelations(planMajorRelations);
        repository.batchCreateUniversityProvinceRelations(universityProvinceRelations);
    }

    private void clearBatches(List<Map<String, Object>>... batches) {
        for (List<Map<String, Object>> batch : batches) {
            batch.clear();
        }
    }

    // ==================== 工具方法 ====================

    /**
     * 解析CSV行（处理带引号的字段）
     */
    private String[] parseCsvLine(String line) {
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            
            if (c == '"') {
                inQuotes = !inQuotes;
            } else if (c == ',' && !inQuotes) {
                result.add(current.toString().trim());
                current = new StringBuilder();
            } else {
                current.append(c);
            }
        }
        result.add(current.toString().trim());
        
        return result.toArray(new String[0]);
    }

    /**
     * 建立表头索引映射
     */
    private Map<String, Integer> buildHeaderIndexMap(String[] headers) {
        Map<String, Integer> map = new HashMap<>();
        for (int i = 0; i < headers.length; i++) {
            String header = normalizeHeader(headers[i]);
            map.put(header, i);
        }
        return map;
    }

    /**
     * 标准化表头名称
     */
    private String normalizeHeader(String header) {
        if (header == null) return "";
        return header.trim()
                .replace("学校名称", "schoolName")
                .replace("学校层次", "schoolLevel")
                .replace("学校类型", "schoolType")
                .replace("学校排名", "schoolRank")
                .replace("院系", "department")
                .replace("专业代码", "majorCode")
                .replace("专业名称", "majorName")
                .replace("学位类型", "degreeType")
                .replace("研究方向", "direction")
                .replace("考试方式", "examMode")
                .replace("学习方式", "studyMode")
                .replace("拟招生人数", "admissionCount")
                .replace("省份", "province")
                .replace("_", "")
                .toLowerCase();
    }

    /**
     * 解析行为Map
     */
    private Map<String, String> parseRow(Map<String, Integer> headerMap, 
                                          String[] headers, String[] values) {
        Map<String, String> row = new HashMap<>();
        for (Map.Entry<String, Integer> entry : headerMap.entrySet()) {
            int index = entry.getValue();
            if (index < values.length) {
                row.put(entry.getKey(), values[index]);
            }
        }
        return row;
    }

    /**
     * 验证必要字段
     */
    private boolean validateHeaders(Map<String, Integer> headerMap) {
        // 至少需要学校名称和专业代码
        return headerMap.containsKey("schoolname") && 
               (headerMap.containsKey("majorcode") || headerMap.containsKey("majorname"));
    }

    /**
     * 生成唯一ID：学校_院系
     */
    private String generateUniqueId(String schoolName, String deptName) {
        if (deptName == null || deptName.trim().isEmpty()) {
            return schoolName + "_默认院系";
        }
        return schoolName + "_" + deptName;
    }

    /**
     * 生成招生方向ID
     */
    private String generatePlanId(String schoolName, String deptName, 
                                   String majorCode, String direction) {
        String base = generateUniqueId(schoolName, deptName);
        if (majorCode != null) {
            base += "_" + majorCode;
        }
        if (direction != null && !direction.trim().isEmpty()) {
            base += "_" + direction;
        }
        // MD5保证ID长度可控
        return md5(base);
    }

    /**
     * MD5哈希
     */
    private String md5(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return input.hashCode() + "";
        }
    }

    /**
     * 统计文件总行数
     */
    private int countLines(MultipartFile file) {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            int count = 0;
            while (reader.readLine() != null) {
                count++;
            }
            return Math.max(0, count - 1); // 减去表头
        } catch (IOException e) {
            return 0;
        }
    }

    private String nullToEmpty(String s) {
        return s == null ? "" : s;
    }

    private Integer parseInt(String s) {
        if (s == null || s.trim().isEmpty()) {
            return 0;
        }
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /**
     * 获取数据库统计信息
     */
    public Map<String, Long> getDatabaseStats() {
        return repository.getNodeCounts();
    }
}
