package com.example.kaoyankg.service;

import com.example.kaoyankg.entity.sql.SqlUser;
import com.example.kaoyankg.repository.sql.SqlUserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * 用户服务层 - 双数据库架构
 *
 * 核心原则：
 * - MySQL：用户账户信息的唯一数据源（登录、注册、资料修改）
 * - Neo4j：仅作为影子节点，通过 userId 关联 FAVORITES 和 RATED 关系
 */
@Service
public class UserService {

    @Autowired
    private SqlUserRepository sqlUserRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    /**
     * 重置用户密码 - 操作 MySQL
     */
    public void resetPassword(String username, String password) {
        SqlUser user = sqlUserRepository.findByUsername(username).orElse(null);
        if (user != null) {
            user.setPassword(passwordEncoder.encode(password));
            sqlUserRepository.save(user);
        }
    }

    /**
     * 更新用户角色 - 操作 MySQL
     */
    public void updateRole(String username, String role) {
        SqlUser user = sqlUserRepository.findByUsername(username).orElse(null);
        if (user != null) {
            user.setRole(role);
            sqlUserRepository.save(user);
        }
    }
}
