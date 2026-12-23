package com.example.kaoyankg.service;

import com.example.kaoyankg.entity.University;
import com.example.kaoyankg.repository.AdminUniversityRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.neo4j.core.Neo4jTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * 管理员院校管理 Service
 * 使用 Neo4jTemplate 执行原生 Cypher，保障 DELETE 时关系彻底清理
 * 注意：院校唯一标识为 name（对应 Neo4j 节点 ID）
 */
@Service
public class AdminUniversityService {

    @Autowired
    private AdminUniversityRepository universityRepository;

    @Autowired
    private Neo4jTemplate neo4jTemplate;

    /**
     * 获取所有院校列表
     */
    public List<University> findAll() {
        return universityRepository.findAllNodes();
    }

    /**
     * 根据名称模糊搜索院校
     */
    public List<University> searchByName(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return findAll();
        }
        return universityRepository.searchByName(keyword.trim());
    }

    /**
     * 根据 name 查询单个院校
     */
    public University findByName(String name) {
        return universityRepository.findByName(name).orElse(null);
    }

    /**
     * 新增院校
     */
    @Transactional
    public University create(University university) {
        if (university.getName() == null || university.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("院校名称不能为空");
        }
        // 检查是否已存在
        int cnt = universityRepository.countByName(university.getName());
        if (cnt > 0) {
            throw new IllegalArgumentException("该院校已存在");
        }
        if (university.getCode() != null && university.getCode().trim().isEmpty()) {
            university.setCode(null);
        }
        return neo4jTemplate.save(university);
    }

    /**
     * 更新院校信息
     * 支持改名场景：Neo4j 节点 ID（_id）不能直接更新，需重建节点
     */
    @Transactional
    public University update(String oldName, Map<String, Object> updates) {
        // 提取新的名称（如果有的话）
        String newName = updates.containsKey("name") ? (String) updates.get("name") : null;
        boolean isRenaming = newName != null && !newName.equals(oldName);

        if (isRenaming) {
            // 改名场景：先检查新名称是否已被占用
            int cnt = universityRepository.countByName(newName);
            if (cnt > 0) {
                throw new IllegalArgumentException("该院校名称已被使用");
            }
            // 用旧名称找到节点，删除后用新名称重建
            String cypher = """
                MATCH (u:University {name: $oldName})
                DETACH DELETE u
                RETURN $newName AS name
                """;
            neo4jTemplate.findOne(cypher, Map.of("oldName", oldName, "newName", newName), University.class);

            // 构建新节点属性
            University newNode = new University();
            newNode.setName(newName);
            if (updates.containsKey("code")) newNode.setCode((String) updates.get("code"));
            if (updates.containsKey("level")) newNode.setLevel((String) updates.get("level"));
            if (updates.containsKey("rank")) newNode.setRank(updates.get("rank") instanceof Integer ? (Integer) updates.get("rank") : null);
            if (updates.containsKey("type")) newNode.setType((String) updates.get("type"));
            if (updates.containsKey("description")) newNode.setDescription((String) updates.get("description"));
            return neo4jTemplate.save(newNode);
        } else {
            // 非改名场景：直接 SET 更新其他属性
            StringBuilder cypher = new StringBuilder("MATCH (u:University {name: $oldName}) SET ");
            boolean first = true;
            java.util.Set<String> allowedKeys = java.util.Set.of("code", "level", "rank", "type", "description");
            for (String key : updates.keySet()) {
                if (allowedKeys.contains(key)) {
                    if (!first) cypher.append(", ");
                    cypher.append("u.").append(key).append(" = $").append(key);
                    first = false;
                }
            }
            if (first) {
                throw new IllegalArgumentException("没有可更新的字段");
            }
            cypher.append(" RETURN coalesce(u.code, '') AS code, u.name AS name, coalesce(u.level, '') AS level, u.rank AS rank, coalesce(u.type, '') AS type, coalesce(u.description, '') AS description");

            java.util.Map<String, Object> params = new java.util.HashMap<>();
            for (String key : updates.keySet()) {
                if (java.util.Set.of("code", "level", "rank", "type", "description").contains(key)) {
                    params.put(key, updates.get(key));
                }
            }
            params.put("oldName", oldName);

            var result = neo4jTemplate.findOne(cypher.toString(), params, University.class);
            return result.orElse(null);
        }
    }

    /**
     * 删除院校（DETACH DELETE 清除节点及所有关系）
     */
    @Transactional
    public boolean delete(String name) {
        // 先计数，再删除（DETACH DELETE 后节点消失，count 必须放 RETURN 之前）
        String cypher = """
            MATCH (u:University {name: $name})
            WITH count(u) AS cnt
            DETACH DELETE u
            RETURN cnt AS deleted
            """;
        var result = neo4jTemplate.findOne(cypher, Map.of("name", name), Integer.class);
        return result.isPresent() && result.get() > 0;
    }
}
