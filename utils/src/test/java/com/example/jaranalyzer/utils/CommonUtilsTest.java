package com.example.jaranalyzer.utils;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.Assert.*;

public class CommonUtilsTest {

    @Test
    public void testGenerateUUID() {
        // 测试UUID生成
        String uuid1 = CommonUtils.generateUUID();
        String uuid2 = CommonUtils.generateUUID();
        
        // 验证UUID不为空且没有连字符
        assertNotNull(uuid1);
        assertFalse(uuid1.contains("-"));
        assertEquals(32, uuid1.length());
        
        // 验证每次生成的UUID不同
        assertNotEquals(uuid1, uuid2);
    }

    @Test
    public void testCreateTempDirectory() throws IOException {
        // 测试创建临时目录
        String prefix = "test-temp-";
        File tempDir = CommonUtils.createTempDirectory(prefix);
        
        // 验证临时目录创建成功
        assertNotNull(tempDir);
        assertTrue(tempDir.exists());
        assertTrue(tempDir.isDirectory());
        assertTrue(tempDir.getName().startsWith(prefix));
        
        // 清理临时目录
        CommonUtils.deleteDirectory(tempDir);
    }

    @Test
    public void testDeleteDirectory() throws IOException {
        // 创建测试目录结构
        File testDir = new File("test-delete-dir");
        assertTrue(testDir.mkdir());
        
        File subDir = new File(testDir, "subdir");
        assertTrue(subDir.mkdir());
        
        File file = new File(subDir, "test.txt");
        assertTrue(file.createNewFile());
        
        // 测试删除目录
        assertTrue(CommonUtils.deleteDirectory(testDir));
        assertFalse(testDir.exists());
    }

    @Test
    public void testDeleteDirectoryNonExistent() {
        // 测试删除不存在的目录
        File nonExistentDir = new File("non-existent-dir");
        assertFalse(nonExistentDir.exists());
        assertFalse(CommonUtils.deleteDirectory(nonExistentDir));
    }

    @Test
    public void testGetFileExtension() {
        // 测试获取文件扩展名
        assertEquals("jar", CommonUtils.getFileExtension("test.jar"));
        assertEquals("java", CommonUtils.getFileExtension("TestClass.java"));
        assertEquals("", CommonUtils.getFileExtension("test"));
        assertEquals("", CommonUtils.getFileExtension(null));
        assertEquals("txt", CommonUtils.getFileExtension("test.file.txt"));
    }

    @Test
    public void testGetFileNameWithoutExtension() {
        // 测试获取不带扩展名的文件名
        assertEquals("test", CommonUtils.getFileNameWithoutExtension("test.jar"));
        assertEquals("TestClass", CommonUtils.getFileNameWithoutExtension("TestClass.java"));
        assertEquals("test", CommonUtils.getFileNameWithoutExtension("test"));
        assertNull(CommonUtils.getFileNameWithoutExtension(null));
        assertEquals("test.file", CommonUtils.getFileNameWithoutExtension("test.file.txt"));
    }

    @Test
    public void testFileExists() throws IOException {
        // 创建测试文件
        File testFile = new File("test-exists.txt");
        assertTrue(testFile.createNewFile());
        
        // 测试文件存在
        assertTrue(CommonUtils.fileExists("test-exists.txt"));
        assertFalse(CommonUtils.fileExists("non-existent-file.txt"));
        assertFalse(CommonUtils.fileExists(null));
        
        // 清理测试文件
        assertTrue(testFile.delete());
    }

    @Test
    public void testCreateDirectory() throws IOException {
        // 测试创建目录
        String testDirPath = "test-create-dir";
        assertTrue(CommonUtils.createDirectory(testDirPath));
        
        // 验证目录创建成功
        File testDir = new File(testDirPath);
        assertTrue(testDir.exists());
        assertTrue(testDir.isDirectory());
        
        // 测试创建已存在的目录
        assertTrue(CommonUtils.createDirectory(testDirPath));
        
        // 清理测试目录
        CommonUtils.deleteDirectory(testDir);
    }

    @Test
    public void testCreateNestedDirectory() throws IOException {
        // 测试创建嵌套目录
        String nestedDirPath = "level1/level2/level3";
        assertTrue(CommonUtils.createDirectory(nestedDirPath));
        
        // 验证目录创建成功
        File nestedDir = new File(nestedDirPath);
        assertTrue(nestedDir.exists());
        assertTrue(nestedDir.isDirectory());
        
        // 清理测试目录
        CommonUtils.deleteDirectory(new File("level1"));
    }

    @Test
    public void testGetFileSize() throws IOException {
        // 创建测试文件
        File testFile = new File("test-size.txt");
        Files.write(testFile.toPath(), "Hello, World!".getBytes());
        
        // 测试获取文件大小
        long fileSize = CommonUtils.getFileSize("test-size.txt");
        assertEquals(13, fileSize); // "Hello, World!" 有13个字节
        
        // 测试获取不存在文件的大小
        long nonExistentFileSize = CommonUtils.getFileSize("non-existent-file.txt");
        assertEquals(-1, nonExistentFileSize);
        
        // 清理测试文件
        assertTrue(testFile.delete());
    }
}
