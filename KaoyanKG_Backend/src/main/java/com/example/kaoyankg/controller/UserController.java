package com.example.kaoyankg.controller;

import com.example.kaoyankg.dto.Result;
import com.example.kaoyankg.entity.User;
import com.example.kaoyankg.entity.sql.SqlUser;
import com.example.kaoyankg.repository.CrawlerImportRepository;
import com.example.kaoyankg.repository.UserRepository;
import com.example.kaoyankg.repository.sql.SqlUserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * 用户管理控制器
 * 采用双数据库架构：
 * - MySQL：存储用户账户信息（单一数据源）
 * - Neo4j：存储用户影子节点（用于图谱关系锚点）
 */
@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/user")
public class UserController {

    @Autowired
    private SqlUserRepository sqlUserRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private CrawlerImportRepository crawlerImportRepository;

    /**
     * 用户注册 - MySQL + Neo4j 双写
     */
    @PostMapping("/register")
    public Result<Void> register(@RequestBody SqlUser user) {
        if (user.getUsername() == null || user.getUsername().trim().isEmpty()) {
            return Result.error("用户名不能为空");
        }
        if (user.getPassword() == null || user.getPassword().trim().isEmpty()) {
            return Result.error("密码不能为空");
        }

        // 检查用户名是否已存在
        if (sqlUserRepository.existsByUsername(user.getUsername().trim())) {
            return Result.error("用户名已存在");
        }

        // 1. 先写入 MySQL（主数据源）
        SqlUser newUser = new SqlUser();
        newUser.setUsername(user.getUsername().trim());
        newUser.setPassword(passwordEncoder.encode(user.getPassword().trim()));
        newUser.setNickname(user.getNickname());
        newUser.setScore(user.getScore());
        newUser.setProvince(user.getProvince());
        newUser.setRole("user");
        SqlUser savedUser = sqlUserRepository.save(newUser);

        // 2. 后写入 Neo4j 影子节点（用 MySQL 的 ID 作为锚点）
        User shadowUser = new User();
        shadowUser.setUserId(savedUser.getId());
        userRepository.save(shadowUser);

        return Result.success("注册成功", null);
    }

    /**
     * 用户登录 - 从 MySQL 验证
     */
    @PostMapping("/login")
    public Result<SqlUser> login(@RequestBody SqlUser user) {
        if (user.getUsername() == null || user.getUsername().trim().isEmpty()) {
            return Result.error("用户名不能为空");
        }
        if (user.getPassword() == null || user.getPassword().trim().isEmpty()) {
            return Result.error("密码不能为空");
        }

        // 从 MySQL 查询用户
        SqlUser dbUser = sqlUserRepository.findByUsername(user.getUsername().trim()).orElse(null);
        if (dbUser == null) {
            return Result.error("用户名或密码错误");
        }

        // BCrypt 密码比对
        if (!passwordEncoder.matches(user.getPassword().trim(), dbUser.getPassword())) {
            return Result.error("用户名或密码错误");
        }

        // 生成 UUID 令牌并保存
        dbUser.setToken(UUID.randomUUID().toString());
        sqlUserRepository.save(dbUser);

        // 返回时不包含密码
        dbUser.setPassword(null);
        return Result.success("登录成功", dbUser);
    }

    /**
     * 修改个人资料 - 更新 MySQL
     */
    @PostMapping("/update")
    public Result<SqlUser> updateProfile(@RequestBody SqlUser updatedUser) {
        SqlUser dbUser = sqlUserRepository.findByUsername(updatedUser.getUsername()).orElse(null);
        if (dbUser == null) {
            return Result.error("用户不存在");
        }

        // 更新可选字段
        if (updatedUser.getNickname() != null && !updatedUser.getNickname().isEmpty()) {
            dbUser.setNickname(updatedUser.getNickname());
        }
        // 密码单独处理（需要加密）
        if (updatedUser.getPassword() != null && !updatedUser.getPassword().isEmpty()) {
            dbUser.setPassword(passwordEncoder.encode(updatedUser.getPassword()));
        }
        dbUser.setProvince(updatedUser.getProvince());
        dbUser.setScore(updatedUser.getScore());
        dbUser.setTargetMajor(updatedUser.getTargetMajor());

        sqlUserRepository.save(dbUser);

        // 返回时不包含密码
        dbUser.setPassword(null);
        return Result.success("更新成功", dbUser);
    }

    /**
     * 获取所有省份列表
     */
    @GetMapping("/provinces")
    public Result<List<String>> getProvinces() {
        List<String> provinces = crawlerImportRepository.getAllProvinces();
        return Result.success("获取省份列表成功", provinces);
    }
}
