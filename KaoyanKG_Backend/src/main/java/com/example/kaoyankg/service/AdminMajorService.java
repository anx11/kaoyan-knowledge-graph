package com.example.kaoyankg.service;

import com.example.kaoyankg.entity.Major;
import com.example.kaoyankg.repository.AdminMajorRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.neo4j.core.Neo4jTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * 专业管理 Service
 */
@Service
public class AdminMajorService {

    @Autowired
    private AdminMajorRepository majorRepository;

    @Autowired
    private Neo4jTemplate neo4jTemplate;

    /**
     * 获取所有专业列表
     */
    public List<Major> findAll() {
        return majorRepository.findAllMajors();
    }

    /**
     * 根据 code 查询单个专业
     */
    public Major findByCode(String code) {
        return majorRepository.findByCode(code).orElse(null);
    }

    /**
     * 根据名称模糊搜索专业
     */
    public List<Major> searchByName(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return findAll();
        }
        return majorRepository.searchByName(keyword.trim());
    }

    /**
     * 新增专业
     */
    @Transactional
    public Major create(Major major) {
        validateMajor(major);
        // 检查 code 是否已存在
        if (majorRepository.countByCode(major.getCode()) > 0) {
            throw new IllegalArgumentException("该专业代码已存在");
        }
        // 检查 name 是否已存在
        if (majorRepository.countByName(major.getName()) > 0) {
            throw new IllegalArgumentException("该专业名称已存在");
        }
        return neo4jTemplate.save(major);
    }

    /**
     * 更新专业信息
     */
    @Transactional
    public Major update(String oldCode, Map<String, Object> updates) {
        String newCode = updates.containsKey("code") ? (String) updates.get("code") : null;
        String newName = updates.containsKey("name") ? (String) updates.get("name") : null;

        // 如果改 code，检查新 code 是否被占用
        if (newCode != null && !newCode.equals(oldCode)) {
            if (majorRepository.countByCode(newCode) > 0) {
                throw new IllegalArgumentException("该专业代码已被使用");
            }
        }

        // 如果改 name，检查新 name 是否被占用
        if (newName != null) {
            Major existing = majorRepository.findByCode(oldCode).orElse(null);
            if (existing != null && !newName.equals(existing.getName()) && majorRepository.countByName(newName) > 0) {
                throw new IllegalArgumentException("该专业名称已被使用");
            }
        }

        // 构建更新 Cypher
        StringBuilder cypher = new StringBuilder("MATCH (m:Major {code: $oldCode}) SET ");
        boolean first = true;
        for (String key : updates.keySet()) {
            if (!"id".equals(key)) {
                if (!first) cypher.append(", ");
                cypher.append("m.").append(key).append(" = $").append(key);
                first = false;
            }
        }
        if (first) {
            throw new IllegalArgumentException("没有可更新的字段");
        }
        cypher.append(" RETURN m.code AS code, m.name AS name, m.degreeType AS degreeType");

        Map<String, Object> params = new java.util.HashMap<>(updates);
        params.put("oldCode", oldCode);

        return neo4jTemplate.findOne(cypher.toString(), params, Major.class).orElse(null);
    }

    /**
     * 删除专业
     */
    @Transactional
    public boolean delete(String code) {
        String cypher = """
            MATCH (m:Major {code: $code})
            WITH count(m) AS cnt
            DETACH DELETE m
            RETURN cnt AS deleted
            """;
        var result = neo4jTemplate.findOne(cypher, Map.of("code", code), Integer.class);
        return result.isPresent() && result.get() > 0;
    }

    private void validateMajor(Major major) {
        if (major.getCode() == null || major.getCode().trim().isEmpty()) {
            throw new IllegalArgumentException("专业代码不能为空");
        }
        if (major.getName() == null || major.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("专业名称不能为空");
        }
    }
}
