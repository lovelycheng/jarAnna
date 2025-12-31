package com.example.jaranalyzer.database.service;

import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class VersionService {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // 获取当前活跃版本
    public String getCurrentVersion() {
        String query = "SELECT version FROM version_info WHERE is_active = TRUE ORDER BY create_time DESC LIMIT 1";
        return jdbcTemplate.queryForObject(query, String.class);
    }

    // 创建新版本
    public String createNewVersion(String description) {
        String version = generateVersion();
        String versionId = UUID.randomUUID().toString();

        // 使用事务管理
        jdbcTemplate.execute((org.springframework.jdbc.core.ConnectionCallback<Void>) con -> {
            con.setAutoCommit(false);
            try {
                // 1. 将当前活跃版本设置为非活跃
                String updateActive = "UPDATE version_info SET is_active = FALSE WHERE is_active = TRUE";
                con.createStatement().executeUpdate(updateActive);

                // 2. 插入新版本记录
                String insertVersion = "INSERT INTO version_info (version_id, version, description, create_time, is_active) VALUES (?, ?, ?, ?, TRUE)";
                try (java.sql.PreparedStatement stmt = con.prepareStatement(insertVersion)) {
                    stmt.setString(1, versionId);
                    stmt.setString(2, version);
                    stmt.setString(3, description);
                    stmt.setTimestamp(4, Timestamp.valueOf(LocalDateTime.now()));
                    stmt.executeUpdate();
                }

                con.commit();
            } catch (Exception e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(true);
            }
            return null;
        });

        return version;
    }

    // 检查版本是否存在
    public boolean versionExists(String version) {
        String query = "SELECT COUNT(*) FROM version_info WHERE version = ?";
        Integer count = jdbcTemplate.queryForObject(query, new Object[]{version}, Integer.class);
        return count != null && count > 0;
    }

    // 激活指定版本
    public void activateVersion(String version) {
        // 使用事务管理
        jdbcTemplate.execute((org.springframework.jdbc.core.ConnectionCallback<Void>) con -> {
            con.setAutoCommit(false);
            try {
                // 1. 将当前活跃版本设置为非活跃
                String updateActive = "UPDATE version_info SET is_active = FALSE WHERE is_active = TRUE";
                con.createStatement().executeUpdate(updateActive);

                // 2. 激活指定版本
                String updateVersion = "UPDATE version_info SET is_active = TRUE WHERE version = ?";
                try (java.sql.PreparedStatement stmt = con.prepareStatement(updateVersion)) {
                    stmt.setString(1, version);
                    int rowsUpdated = stmt.executeUpdate();

                    if (rowsUpdated == 0) {
                        throw new RuntimeException("Version not found: " + version);
                    }
                }

                con.commit();
            } catch (Exception e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(true);
            }
            return null;
        });
    }

    // 生成新的版本号（使用时间戳格式）
    private String generateVersion() {
        return LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
    }
}