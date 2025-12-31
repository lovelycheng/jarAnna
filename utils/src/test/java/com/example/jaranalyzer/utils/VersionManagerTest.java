package com.example.jaranalyzer.utils;

import org.junit.Test;

import java.sql.SQLException;

import static org.junit.Assert.*;

public class VersionManagerTest {

    @Test
    public void testGenerateVersion() {
        // 测试版本号生成
        String version1 = VersionManager.generateVersion();
        String version2 = VersionManager.generateVersion();
        
        // 验证版本号不为空且格式正确（YYYYMMDDHHmmss）
        assertNotNull(version1);
        assertEquals(14, version1.length());
        assertTrue(version1.matches("\\d{14}"));
        
        assertNotNull(version2);
        assertEquals(14, version2.length());
        assertTrue(version2.matches("\\d{14}"));
    }

    @Test
    public void testGenerateVersionWithPrefix() {
        // 测试带前缀的版本号生成
        String prefix = "v";
        String version1 = VersionManager.generateVersion(prefix);
        String version2 = VersionManager.generateVersion(prefix);
        
        // 验证版本号不为空、包含前缀且格式正确
        assertNotNull(version1);
        assertTrue(version1.startsWith(prefix + "-"));
        assertTrue(version1.matches("v-\\d{14}"));
        
        assertNotNull(version2);
        assertTrue(version2.startsWith(prefix + "-"));
        assertTrue(version2.matches("v-\\d{14}"));
    }

    // 注意：以下测试需要数据库环境支持
    // 在实际运行时需要先初始化数据库并创建version_info表
    
    /*
    @Test
    public void testCreateNewVersion() throws SQLException {
        // 测试创建新版本
        String description = "Test version";
        String version = VersionManager.createNewVersion(description);
        
        // 验证版本创建成功
        assertNotNull(version);
        
        // 验证版本存在
        assertTrue(VersionManager.versionExists(version));
        
        // 验证版本为当前活跃版本
        String currentVersion = VersionManager.getCurrentVersion();
        assertEquals(version, currentVersion);
    }
    
    @Test
    public void testGetCurrentVersion() throws SQLException {
        // 先创建一个版本
        String version = VersionManager.createNewVersion("Test version for current");
        
        // 测试获取当前活跃版本
        String currentVersion = VersionManager.getCurrentVersion();
        assertEquals(version, currentVersion);
    }
    
    @Test
    public void testVersionExists() throws SQLException {
        // 先创建一个版本
        String version = VersionManager.createNewVersion("Test version for exists check");
        
        // 测试版本存在
        assertTrue(VersionManager.versionExists(version));
        
        // 测试版本不存在
        assertFalse(VersionManager.versionExists("non-existent-version"));
    }
    
    @Test
    public void testActivateVersion() throws SQLException {
        // 创建两个版本
        String version1 = VersionManager.createNewVersion("Version 1");
        String version2 = VersionManager.createNewVersion("Version 2");
        
        // 验证当前版本是version2
        assertEquals(version2, VersionManager.getCurrentVersion());
        
        // 激活version1
        VersionManager.activateVersion(version1);
        
        // 验证当前版本变为version1
        assertEquals(version1, VersionManager.getCurrentVersion());
    }
    */
}
