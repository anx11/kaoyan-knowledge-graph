package com.example.kaoyankg;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 考研知识图谱后端服务 - 主启动类
 * 
 * @SpringBootApplication 注解是 Spring Boot 项目的核心注解，它整合了以下三个注解的功能：
 *   - @Configuration：标记该类为配置类，可使用 @Bean 定义 Spring Bean
 *   - @EnableAutoConfiguration：启用 Spring Boot 的自动配置机制
 *   - @ComponentScan：自动扫描并注册 @Component、@Repository、@Service、@Controller 等注解标记的类
 * 
 * 该类作为应用程序的入口点，负责启动整个 Spring Boot 应用上下文。
 */
@SpringBootApplication
public class KaoyanKgApplication {

    /**
     * 应用程序主方法 - 启动入口
     * 
     * @param args 命令行参数
     */
    public static void main(String[] args) {
        // 调用 SpringApplication.run() 方法启动 Spring Boot 应用
        // 该方法会创建应用上下文、初始化组件、启动内嵌服务器等
        SpringApplication.run(KaoyanKgApplication.class, args);
    }
}
