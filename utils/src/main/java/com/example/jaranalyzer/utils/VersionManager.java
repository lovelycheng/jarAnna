package com.example.jaranalyzer.utils;

import java.time.LocalDateTime;

public class VersionManager {

    // 生成新的版本号（使用时间戳格式）
    public static String generateVersion() {
        return LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
    }

    // 生成带前缀的版本号
    public static String generateVersion(String prefix) {
        return prefix + "-" + generateVersion();
    }
}