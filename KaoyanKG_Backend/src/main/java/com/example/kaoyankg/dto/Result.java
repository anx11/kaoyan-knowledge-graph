package com.example.kaoyankg.dto;

import lombok.Data;

/**
 * 通用返回结果封装
 * @param <T> data 类型
 */
@Data
public class Result<T> {
    private Integer code;  // 200=成功，500=失败
    private String message;
    private T data;

    public static <T> Result<T> success(String message, T data) {
        Result<T> r = new Result<>();
        r.setCode(200);
        r.setMessage(message);
        r.setData(data);
        return r;
    }

    public static <T> Result<T> error(String message) {
        Result<T> r = new Result<>();
        r.setCode(500);
        r.setMessage(message);
        return r;
    }
}
