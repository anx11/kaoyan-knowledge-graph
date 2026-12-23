package com.example.kaoyankg.controller;

import com.example.kaoyankg.dto.ImportResult;
import com.example.kaoyankg.dto.Result;
import com.example.kaoyankg.entity.Major;
import com.example.kaoyankg.entity.University;
import com.example.kaoyankg.entity.sql.SqlUser;
import com.example.kaoyankg.repository.sql.SqlUserRepository;
import com.example.kaoyankg.service.AdminMajorService;
import com.example.kaoyankg.service.AdminUniversityService;
import com.example.kaoyankg.service.CrawlerImportService;
import com.example.kaoyankg.service.UniversityMajorRelationService;
import com.example.kaoyankg.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * 管理员后台 Controller
 * 所有接口均校验 admin 权限
 */
@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private static final String ADMIN_ROLE = "admin";

    @Autowired
    private AdminUniversityService universityService;

    @Autowired
    private AdminMajorService majorService;

    @Autowired
    private UniversityMajorRelationService relationService;

    @Autowired
    private UserService userService;

    @Autowired
    private SqlUserRepository sqlUserRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private CrawlerImportService crawlerImportService;

    /**
     * 通用权限校验
     */
    private Result<?> checkAdmin(String username) {
        if (username == null || username.trim().isEmpty()) {
            return Result.error("未提供用户身份");
        }
        SqlUser user = sqlUserRepository.findByUsername(username.trim()).orElse(null);
        if (user == null) {
            return Result.error("用户不存在");
        }
        if (ADMIN_ROLE.equals(user.getRole())) {
            return null;
        }
        return Result.error("无管理员权限");
    }

    // ==================== 院校管理 ====================

    /**
     * 获取所有院校列表
     */
    @GetMapping("/universities")
    public Result<List<University>> listUniversities(
            @RequestHeader(value = "x-username", required = false) String username) {
        Result<?> auth = checkAdmin(username);
        if (auth != null) return Result.error(auth.getMessage());

        List<University> list = universityService.findAll();
        return Result.success("查询成功", list);
    }

    /**
     * 搜索院校（按名称模糊查询）
     */
    @GetMapping("/universities/search")
    public Result<List<University>> searchUniversities(
            @RequestHeader(value = "x-username", required = false) String username,
            @RequestParam("keyword") String keyword) {
        Result<?> auth = checkAdmin(username);
        if (auth != null) return Result.error(auth.getMessage());

        List<University> list = universityService.searchByName(keyword);
        return Result.success("查询成功", list);
    }

    /**
     * 新增院校
     */
    @PostMapping("/universities")
    public Result<University> createUniversity(
            @RequestHeader(value = "x-username", required = false) String username,
            @RequestBody University university) {
        Result<?> auth = checkAdmin(username);
        if (auth != null) return Result.error(auth.getMessage());

        try {
            University created = universityService.create(university);
            return Result.success("新增成功", created);
        } catch (IllegalArgumentException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 更新院校信息（按原名称匹配，新名称写入节点）
     */
    @PutMapping("/universities/{oldName}")
    public Result<University> updateUniversity(
            @RequestHeader(value = "x-username", required = false) String username,
            @PathVariable("oldName") String oldName,
            @RequestBody Map<String, Object> updates) {
        Result<?> auth = checkAdmin(username);
        if (auth != null) return Result.error(auth.getMessage());

        try {
            University updated = universityService.update(oldName, updates);
            if (updated == null) {
                return Result.error("院校不存在");
            }
            return Result.success("更新成功", updated);
        } catch (IllegalArgumentException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 删除院校（DETACH DELETE）
     */
    @DeleteMapping("/universities/{name}")
    public Result<Void> deleteUniversity(
            @RequestHeader(value = "x-username", required = false) String username,
            @PathVariable("name") String name) {
        Result<?> auth = checkAdmin(username);
        if (auth != null) return Result.error(auth.getMessage());

        boolean ok = universityService.delete(name);
        if (ok) {
            return Result.success("删除成功", null);
        } else {
            return Result.error("删除失败或院校不存在");
        }
    }

    // ==================== 专业管理 ====================

    /**
     * 获取所有专业列表
     */
    @GetMapping("/majors")
    public Result<List<Major>> listMajors(
            @RequestHeader(value = "x-username", required = false) String username) {
        Result<?> auth = checkAdmin(username);
        if (auth != null) return Result.error(auth.getMessage());

        List<Major> list = majorService.findAll();
        return Result.success("查询成功", list);
    }

    /**
     * 搜索专业（按名称模糊查询）
     */
    @GetMapping("/majors/search")
    public Result<List<Major>> searchMajors(
            @RequestHeader(value = "x-username", required = false) String username,
            @RequestParam("keyword") String keyword) {
        Result<?> auth = checkAdmin(username);
        if (auth != null) return Result.error(auth.getMessage());

        List<Major> list = majorService.searchByName(keyword);
        return Result.success("查询成功", list);
    }

    /**
     * 新增专业
     */
    @PostMapping("/majors")
    public Result<Major> createMajor(
            @RequestHeader(value = "x-username", required = false) String username,
            @RequestBody Major major) {
        Result<?> auth = checkAdmin(username);
        if (auth != null) return Result.error(auth.getMessage());

        try {
            Major created = majorService.create(major);
            return Result.success("新增成功", created);
        } catch (IllegalArgumentException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 更新专业信息（按原代码匹配，新代码写入节点）
     */
    @PutMapping("/majors/{oldCode}")
    public Result<Major> updateMajor(
            @RequestHeader(value = "x-username", required = false) String username,
            @PathVariable("oldCode") String oldCode,
            @RequestBody Map<String, Object> updates) {
        Result<?> auth = checkAdmin(username);
        if (auth != null) return Result.error(auth.getMessage());

        try {
            Major updated = majorService.update(oldCode, updates);
            if (updated == null) {
                return Result.error("专业不存在");
            }
            return Result.success("更新成功", updated);
        } catch (IllegalArgumentException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 删除专业（DETACH DELETE）
     */
    @DeleteMapping("/majors/{code}")
    public Result<Void> deleteMajor(
            @RequestHeader(value = "x-username", required = false) String username,
            @PathVariable("code") String code) {
        Result<?> auth = checkAdmin(username);
        if (auth != null) return Result.error(auth.getMessage());

        boolean ok = majorService.delete(code);
        if (ok) {
            return Result.success("删除成功", null);
        } else {
            return Result.error("删除失败或专业不存在");
        }
    }

    // ==================== 院校-专业关系管理 ====================

    /**
     * 查询某专业开设的学校列表
     */
    @GetMapping("/majors/{code}/universities")
    public Result<List<Map<String, Object>>> getUniversitiesByMajor(
            @RequestHeader(value = "x-username", required = false) String username,
            @PathVariable("code") String code) {
        Result<?> auth = checkAdmin(username);
        if (auth != null) return Result.error(auth.getMessage());

        List<Map<String, Object>> list = relationService.findUniversitiesByMajorCode(code);
        return Result.success("查询成功", list);
    }

    /**
     * 从某学校删除某专业
     */
    @DeleteMapping("/major-relation")
    public Result<Void> removeMajorFromUniversity(
            @RequestHeader(value = "x-username", required = false) String username,
            @RequestBody Map<String, String> body) {
        Result<?> auth = checkAdmin(username);
        if (auth != null) return Result.error(auth.getMessage());

        String universityName = body.get("universityName");
        String departmentName = body.get("departmentName");
        String direction = body.get("direction");
        String majorCode = body.get("majorCode");

        if (universityName == null || departmentName == null || direction == null || majorCode == null) {
            return Result.error("参数不完整");
        }

        boolean ok = relationService.removeMajorFromUniversity(universityName, departmentName, direction, majorCode);
        if (ok) {
            return Result.success("删除成功", null);
        } else {
            return Result.error("删除失败或记录不存在");
        }
    }

    // ==================== 用户管理 ====================

    /**
     * 获取所有用户列表
     */
    @GetMapping("/users")
    public Result<List<SqlUser>> listUsers(
            @RequestHeader(value = "x-username", required = false) String username) {
        Result<?> auth = checkAdmin(username);
        if (auth != null) return Result.error(auth.getMessage());

        List<SqlUser> all = sqlUserRepository.findAll();
        // 清除敏感信息返回
        all.forEach(u -> u.setPassword(null));
        return Result.success("查询成功", all);
    }

    /**
     * 删除用户
     */
    @DeleteMapping("/users/{username}")
    public Result<Void> deleteUser(
            @RequestHeader(value = "x-username", required = false) String username,
            @PathVariable("username") String usernameToDelete) {
        Result<?> auth = checkAdmin(username);
        if (auth != null) return Result.error(auth.getMessage());

        // 防止管理员删除自己
        if (username.trim().equals(usernameToDelete.trim())) {
            return Result.error("不能删除当前登录的管理员账号");
        }

        SqlUser user = sqlUserRepository.findByUsername(usernameToDelete.trim()).orElse(null);
        if (user == null) {
            return Result.error("用户不存在");
        }

        // 删除 MySQL 用户
        sqlUserRepository.delete(user);
        return Result.success("删除成功", null);
    }

    /**
     * 重置用户密码为默认密码 123456（需管理员权限）
     */
    @PutMapping("/users/{username}/reset-password")
    public Result<Void> resetPassword(
            @RequestHeader(value = "x-username", required = false) String username,
            @PathVariable("username") String usernameToReset) {
        Result<?> auth = checkAdmin(username);
        if (auth != null) return Result.error(auth.getMessage());

        // 防止管理员重置自己的密码
        if (username.trim().equals(usernameToReset.trim())) {
            return Result.error("不能重置当前登录的管理员账号密码");
        }

        SqlUser user = sqlUserRepository.findByUsername(usernameToReset.trim()).orElse(null);
        if (user == null) {
            return Result.error("用户不存在");
        }

        // 使用 BCrypt 加密默认密码
        user.setPassword(passwordEncoder.encode("123456"));
        sqlUserRepository.save(user);
        return Result.success("密码重置成功", null);
    }

    /**
     * 更新用户角色（需管理员权限）
     */
    @PutMapping("/users/{username}/role")
    public Result<Void> updateRole(
            @RequestHeader(value = "x-username", required = false) String username,
            @PathVariable("username") String usernameToUpdate,
            @RequestBody Map<String, String> body) {
        Result<?> auth = checkAdmin(username);
        if (auth != null) return Result.error(auth.getMessage());

        String newRole = body.get("role");
        if (newRole == null || (!newRole.equals("admin") && !newRole.equals("user"))) {
            return Result.error("无效的角色值");
        }

        // 防止管理员关闭自己的管理员权限
        if (username.trim().equals(usernameToUpdate.trim()) && "user".equals(newRole)) {
            return Result.error("不能关闭自己的管理员权限");
        }

        SqlUser user = sqlUserRepository.findByUsername(usernameToUpdate.trim()).orElse(null);
        if (user == null) {
            return Result.error("用户不存在");
        }

        user.setRole(newRole);
        sqlUserRepository.save(user);
        return Result.success("角色更新成功", null);
    }

    // ==================== 研招网数据导入 ====================

    /**
     * 上传并导入研招网爬虫CSV数据
     */
    @PostMapping("/import")
    public Result<ImportResult> importCrawlerData(
            @RequestHeader(value = "x-username", required = false) String username,
            @RequestParam("file") MultipartFile file) {
        Result<?> auth = checkAdmin(username);
        if (auth != null) {
            return Result.error(auth.getMessage());
        }

        if (file == null || file.isEmpty()) {
            return Result.error("请上传CSV文件");
        }

        String filename = file.getOriginalFilename();
        if (filename == null || !filename.toLowerCase().endsWith(".csv")) {
            return Result.error("只支持CSV格式的文件");
        }

        try {
            ImportResult result = crawlerImportService.importFromCrawlerCSV(file);
            if (result.isCompleted() && result.getErrorCount() == 0) {
                return Result.success("导入成功", result);
            } else if (result.isCompleted()) {
                return Result.success("导入完成（部分数据存在问题）", result);
            } else {
                return Result.error("导入过程中发生错误");
            }
        } catch (Exception e) {
            return Result.error("导入失败: " + e.getMessage());
        }
    }

    /**
     * 获取数据库当前统计信息
     */
    @GetMapping("/stats")
    public Result<Map<String, Long>> getDatabaseStats(
            @RequestHeader(value = "x-username", required = false) String username) {
        Result<?> auth = checkAdmin(username);
        if (auth != null) {
            return Result.error(auth.getMessage());
        }

        try {
            Map<String, Long> counts = crawlerImportService.getDatabaseStats();
            return Result.success("查询成功", counts);
        } catch (Exception e) {
            return Result.error("查询失败: " + e.getMessage());
        }
    }
}
