package com.example.kaoyankg.service;

import com.example.kaoyankg.entity.Department;
import com.example.kaoyankg.entity.Major;
import com.example.kaoyankg.entity.Province;
import com.example.kaoyankg.entity.University;
import com.example.kaoyankg.repository.CollegeRepository;
import com.example.kaoyankg.repository.MajorRepository;
import com.example.kaoyankg.repository.SchoolRepository;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

@Service
public class CsvExportService {

    private final SchoolRepository schoolRepository;
    private final CollegeRepository collegeRepository;
    private final MajorRepository majorRepository;

    public CsvExportService(SchoolRepository schoolRepository,
                            CollegeRepository collegeRepository,
                            MajorRepository majorRepository) {
        this.schoolRepository = schoolRepository;
        this.collegeRepository = collegeRepository;
        this.majorRepository = majorRepository;
    }

    /**
     * 导出全部图谱数据为 CSV 文件（Neo4j import 格式）
     *
     * @param outputDir 输出目录路径
     * @return 导出结果信息
     */
    public Map<String, Object> exportAllToCsv(String outputDir) {
        Map<String, Object> result = new HashMap<>();
        List<String> messages = new ArrayList<>();

        try {
            Path dirPath = Paths.get(outputDir);
            if (!Files.exists(dirPath)) {
                Files.createDirectories(dirPath);
            }

            // ========== 1. 导出节点 CSV ==========
            exportNodes(dirPath, messages);

            // ========== 2. 导出关系 CSV ==========
            exportRelationships(dirPath, messages);

            result.put("success", true);
            result.put("outputDir", outputDir);
            result.put("messages", messages);
        } catch (Exception e) {
            result.put("success", false);
            result.put("error", e.getMessage());
        }
        return result;
    }

    private void exportNodes(Path dirPath, List<String> messages) throws IOException {
        Set<String> universityIds = new HashSet<>();
        Set<String> provinceIds = new HashSet<>();
        Set<String> departmentIds = new HashSet<>();
        Set<String> majorIds = new HashSet<>();

        StringBuilder nodesBuilder = new StringBuilder();
        nodesBuilder.append(":ID,:LABEL,name,code,level,rank,type,description\n");

        // University 节点
        List<University> universities = schoolRepository.findAll();
        for (University u : universities) {
            String id = universityId(u);
            if (universityIds.add(id)) {
                nodesBuilder.append(String.format("%s,University,\"%s\",%s,%s,%s,%s,\"%s\"\n",
                        id,
                        escapeCsv(u.getName()),
                        escapeCsv(u.getCode()),
                        escapeCsv(u.getLevel()),
                        u.getRank() != null ? u.getRank() : "",
                        escapeCsv(u.getType()),
                        escapeCsv(u.getDescription())
                ));
            }
        }
        messages.add("University 节点: " + universityIds.size());

        // Province 节点
        for (University u : universities) {
            Province p = u.getProvince();
            if (p != null && provinceIds.add("province_" + p.getName())) {
                nodesBuilder.append(String.format("province_%s,Province,\"%s\"\n",
                        escapeCsv(p.getName()),
                        escapeCsv(p.getName())
                ));
            }
        }
        messages.add("Province 节点: " + provinceIds.size());

        // Department 节点
        List<Department> departments = collegeRepository.findAll();
        for (Department d : departments) {
            String id = "dept_" + d.getUni_dept_id();
            if (departmentIds.add(id)) {
                nodesBuilder.append(String.format("%s,Department,\"%s\"\n",
                        id,
                        escapeCsv(d.getName())
                ));
            }
        }
        messages.add("Department 节点: " + departmentIds.size());

        // Major 节点
        List<Major> majors = majorRepository.findAll();
        for (Major m : majors) {
            String id = "major_" + m.getCode();
            if (majorIds.add(id)) {
                nodesBuilder.append(String.format("%s,Major,\"%s\",%s,%s\n",
                        id,
                        escapeCsv(m.getName()),
                        escapeCsv(m.getCode()),
                        escapeCsv(m.getDegreeType())
                ));
            }
        }
        messages.add("Major 节点: " + majorIds.size());

        // 写入节点文件
        String nodesFile = dirPath.resolve("nodes.csv").toString();
        try (FileWriter writer = new FileWriter(nodesFile)) {
            writer.write(nodesBuilder.toString());
        }
        messages.add("节点文件已生成: " + nodesFile);
    }

    private void exportRelationships(Path dirPath, List<String> messages) throws IOException {
        StringBuilder relsBuilder = new StringBuilder();
        relsBuilder.append(":START_ID,:END_ID,:TYPE\n");

        Set<String> relKeys = new HashSet<>();

        // 1. University -> Province (LOCATED_IN)
        List<University> universities = schoolRepository.findAll();
        for (University u : universities) {
            Province p = u.getProvince();
            if (p != null) {
                String startId = universityId(u);
                String endId = "province_" + p.getName();
                String key = startId + "|" + endId + "|LOCATED_IN";
                if (relKeys.add(key)) {
                    relsBuilder.append(String.format("%s,%s,LOCATED_IN\n", startId, endId));
                }
            }
        }
        messages.add("LOCATED_IN 关系: " + relKeys.size());

        // 2. University -> Department (HAS_DEPARTMENT)
        for (University u : universities) {
            Set<Department> depts = u.getDepartments();
            if (depts != null) {
                for (Department d : depts) {
                    String startId = universityId(u);
                    String endId = "dept_" + d.getUni_dept_id();
                    String key = startId + "|" + endId + "|HAS_DEPARTMENT";
                    if (relKeys.add(key)) {
                        relsBuilder.append(String.format("%s,%s,HAS_DEPARTMENT\n", startId, endId));
                    }
                }
            }
        }
        messages.add("HAS_DEPARTMENT 关系: " + relKeys.size());

        // 写入关系文件
        String relsFile = dirPath.resolve("relationships.csv").toString();
        try (FileWriter writer = new FileWriter(relsFile)) {
            writer.write(relsBuilder.toString());
        }
        messages.add("关系文件已生成: " + relsFile);
    }

    /**
     * 导出指定学校的图谱数据为 CSV
     */
    public Map<String, Object> exportSchoolToCsv(String schoolName, String outputDir) {
        Map<String, Object> result = new HashMap<>();
        List<String> messages = new ArrayList<>();

        try {
            Path dirPath = Paths.get(outputDir);
            if (!Files.exists(dirPath)) {
                Files.createDirectories(dirPath);
            }

            // 查找学校
            List<University> schools = schoolRepository.findAll();
            University targetSchool = null;
            for (University u : schools) {
                if (u.getName().equals(schoolName)) {
                    targetSchool = u;
                    break;
                }
            }

            if (targetSchool == null) {
                result.put("success", false);
                result.put("error", "未找到学校: " + schoolName);
                return result;
            }

            StringBuilder nodesBuilder = new StringBuilder();
            StringBuilder relsBuilder = new StringBuilder();
            nodesBuilder.append(":ID,:LABEL,name,code\n");
            relsBuilder.append(":START_ID,:END_ID,:TYPE\n");

            Set<String> nodeIds = new HashSet<>();
            Set<String> relKeys = new HashSet<>();

            String schoolId = universityId(targetSchool);
            if (nodeIds.add(schoolId)) {
                nodesBuilder.append(String.format("%s,University,\"%s\",%s\n",
                        schoolId,
                        escapeCsv(targetSchool.getName()),
                        escapeCsv(targetSchool.getCode())
                ));
            }

            // 省份
            Province province = targetSchool.getProvince();
            if (province != null) {
                String provId = "province_" + province.getName();
                if (nodeIds.add(provId)) {
                    nodesBuilder.append(String.format("%s,Province,\"%s\"\n", provId, escapeCsv(province.getName())));
                }
                if (relKeys.add(schoolId + "|" + provId + "|LOCATED_IN")) {
                    relsBuilder.append(String.format("%s,%s,LOCATED_IN\n", schoolId, provId));
                }
            }

            // 院系
            Set<Department> depts = targetSchool.getDepartments();
            if (depts != null) {
                for (Department dept : depts) {
                    String deptId = "dept_" + dept.getUni_dept_id();
                    if (nodeIds.add(deptId)) {
                        nodesBuilder.append(String.format("%s,Department,\"%s\"\n", deptId, escapeCsv(dept.getName())));
                    }
                    if (relKeys.add(schoolId + "|" + deptId + "|HAS_DEPARTMENT")) {
                        relsBuilder.append(String.format("%s,%s,HAS_DEPARTMENT\n", schoolId, deptId));
                    }
                }
            }

            // 写入文件
            String safeSchoolName = schoolName.replaceAll("[^a-zA-Z0-9\\u4e00-\\u9fa5]", "_");
            String nodesFile = dirPath.resolve("nodes_" + safeSchoolName + ".csv").toString();
            String relsFile = dirPath.resolve("relationships_" + safeSchoolName + ".csv").toString();

            try (FileWriter writer = new FileWriter(nodesFile)) {
                writer.write(nodesBuilder.toString());
            }
            try (FileWriter writer = new FileWriter(relsFile)) {
                writer.write(relsBuilder.toString());
            }

            messages.add("学校节点: " + nodeIds.size());
            messages.add("关系: " + relKeys.size());
            messages.add("节点文件: " + nodesFile);
            messages.add("关系文件: " + relsFile);

            result.put("success", true);
            result.put("school", schoolName);
            result.put("outputDir", outputDir);
            result.put("messages", messages);

        } catch (Exception e) {
            result.put("success", false);
            result.put("error", e.getMessage());
        }
        return result;
    }

    /**
     * 生成院校节点导出 ID：优先使用 code，缺失时回退到院校名称
     */
    private String universityId(University u) {
        String key = (u.getCode() != null && !u.getCode().trim().isEmpty()) ? u.getCode() : u.getName();
        return "uni_" + key;
    }

    private String escapeCsv(String value) {
        if (value == null) return "";
        return value.replace("\"", "\"\"")
                    .replace("\n", " ")
                    .replace("\r", "");
    }

    /**
     * 获取默认导出目录
     */
    public String getDefaultExportDir() {
        String userHome = System.getProperty("user.home");
        return userHome + File.separator + "neo4j_import";
    }
}
