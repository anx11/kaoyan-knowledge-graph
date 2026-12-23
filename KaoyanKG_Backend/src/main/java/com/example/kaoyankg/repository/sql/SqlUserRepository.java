package com.example.kaoyankg.repository.sql;

import com.example.kaoyankg.entity.sql.SqlUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * MySQL 用户 JPA 仓库
 */
@Repository
public interface SqlUserRepository extends JpaRepository<SqlUser, Long> {

    /**
     * 根据用户名查找用户
     */
    Optional<SqlUser> findByUsername(String username);

    /**
     * 检查用户名是否存在
     */
    boolean existsByUsername(String username);
}
