package com.example.kaoyankg.config;

import com.example.kaoyankg.dto.Result;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局异常处理器
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception e) {
        e.printStackTrace(); // 打印完整堆栈到控制台
        return Result.error("服务器内部错误: " + e.getClass().getSimpleName() + " - " + e.getMessage());
    }
}
