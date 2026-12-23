package com.example.kaoyankg.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 导入结果 DTO
 * 用于返回CSV导入的详细结果统计
 */
@Data
public class ImportResult {
    /** 总行数 */
    private long totalCount;

    /** 成功导入的行数 */
    private long successCount;

    /** 跳过的行数（重复数据） */
    private long skippedCount;

    /** 错误的行数 */
    private long errorCount;

    /** 错误信息列表（只保留前10条） */
    private List<String> errors = new ArrayList<>();

    /** 当前处理的批次 */
    private int currentBatch;

    /** 总批次数 */
    private int totalBatches;

    /** 是否完成 */
    private boolean completed;

    /** 当前处理状态描述 */
    private String statusMessage;

    public void incrementSuccess() {
        this.successCount++;
    }

    public void incrementSkipped() {
        this.skippedCount++;
    }

    public void incrementError() {
        this.errorCount++;
    }

    public void addError(String error) {
        if (this.errors.size() < 10) {
            this.errors.add(error);
        }
    }

    public void setProgress(int current, int total) {
        this.currentBatch = current;
        this.totalBatches = total;
    }

    public long getProcessedCount() {
        return successCount + skippedCount + errorCount;
    }

    public double getProgressPercent() {
        if (totalCount == 0) return 0;
        return (double) getProcessedCount() / totalCount * 100;
    }
}
