package com.example.kaoyankg.entity.sql;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * MySQL 用户实体类 - 存储用户账户信息
 * 与 Neo4j 中的 User 节点分离，作为单一数据源（Source of Truth）
 */
@Entity
@Table(name = "users")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SqlUser {

    /**
     * MySQL 自增主键
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 用户名（登录账号，唯一）
     */
    @Column(unique = true, nullable = false)
    private String username;

    /**
     * 密码（BCrypt 加密存储）
     */
    @Column(nullable = false)
    private String password;

    /**
     * 昵称
     */
    private String nickname;

    /**
     * 登录令牌（UUID）
     */
    private String token;

    /**
     * 考研预估分
     */
    private Integer score;

    /**
     * 意向省份
     */
    private String province;

    /**
     * 目标专业
     */
    private String targetMajor;

    /**
     * 角色：user=普通用户，admin=管理员
     */
    private String role = "user";
}
