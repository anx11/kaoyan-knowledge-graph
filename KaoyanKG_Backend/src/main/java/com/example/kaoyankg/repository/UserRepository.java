package com.example.kaoyankg.repository;

import com.example.kaoyankg.entity.User;
import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Neo4j 用户数据访问层（影子节点仓库）
 *
 * 注意：本仓库仅用于操作图谱中的用户影子节点。
 * 用户账户信息在 MySQL 中管理。
 */
@Repository
public interface UserRepository extends Neo4jRepository<User, Long> {

    /**
     * 根据 MySQL 用户ID查找影子节点
     */
    Optional<User> findByUserId(Long userId);

    /**
     * 检查影子节点是否存在
     */
    boolean existsByUserId(Long userId);
}
