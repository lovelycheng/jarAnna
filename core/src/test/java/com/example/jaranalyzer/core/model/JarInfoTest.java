package com.example.jaranalyzer.core.model;

import com.example.jaranalyzer.model.JarInfo;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

public class JarInfoTest {

    @Test
    public void testJarInfoCreation() {
        // 创建测试数据
        String jarId = "test-jar-id";
        String jarName = "test.jar";
        String jarPath = "/path/to/test.jar";
        String version = "1.0.0";
        LocalDateTime createTime = LocalDateTime.now();
        LocalDateTime analyzeTime = LocalDateTime.now();
        String sourceRepo = "https://github.com/test/repo.git";
        String sourceBranch = "master";
        String sourceCommitId = "abc123";

        // 创建JarInfo对象
        JarInfo jarInfo = new JarInfo(jarId, jarName, jarPath, version, createTime, analyzeTime);
        jarInfo.setSourceRepo(sourceRepo);
        jarInfo.setSourceBranch(sourceBranch);
        jarInfo.setSourceCommitId(sourceCommitId);

        // 验证属性设置正确
        assertEquals(jarId, jarInfo.getJarId());
        assertEquals(jarName, jarInfo.getJarName());
        assertEquals(jarPath, jarInfo.getJarPath());
        assertEquals(version, jarInfo.getVersion());
        assertEquals(createTime, jarInfo.getCreateTime());
        assertEquals(analyzeTime, jarInfo.getAnalyzeTime());
        assertEquals(sourceRepo, jarInfo.getSourceRepo());
        assertEquals(sourceBranch, jarInfo.getSourceBranch());
        assertEquals(sourceCommitId, jarInfo.getSourceCommitId());
    }

    @Test
    public void testJarInfoDefaultValues() {
        // 创建只有必要参数的JarInfo对象
        String jarId = "test-jar-id";
        String jarName = "test.jar";
        String jarPath = "/path/to/test.jar";
        String version = "1.0.0";
        LocalDateTime createTime = LocalDateTime.now();
        LocalDateTime analyzeTime = LocalDateTime.now();

        JarInfo jarInfo = new JarInfo(jarId, jarName, jarPath, version, createTime, analyzeTime);

        // 验证默认值
        assertNull(jarInfo.getSourceRepo());
        assertNull(jarInfo.getSourceBranch());
        assertNull(jarInfo.getSourceCommitId());
    }

    @Test
    public void testJarInfoSettersAndGetters() {
        // 创建JarInfo对象
        JarInfo jarInfo = new JarInfo();

        // 设置属性
        String jarId = "test-jar-id";
        String jarName = "test.jar";
        String jarPath = "/path/to/test.jar";
        String version = "1.0.0";
        LocalDateTime createTime = LocalDateTime.now();
        LocalDateTime analyzeTime = LocalDateTime.now();
        String sourceRepo = "https://github.com/test/repo.git";
        String sourceBranch = "master";
        String sourceCommitId = "abc123";

        jarInfo.setJarId(jarId);
        jarInfo.setJarName(jarName);
        jarInfo.setJarPath(jarPath);
        jarInfo.setVersion(version);
        jarInfo.setCreateTime(createTime);
        jarInfo.setAnalyzeTime(analyzeTime);
        jarInfo.setSourceRepo(sourceRepo);
        jarInfo.setSourceBranch(sourceBranch);
        jarInfo.setSourceCommitId(sourceCommitId);

        // 验证属性设置正确
        assertEquals(jarId, jarInfo.getJarId());
        assertEquals(jarName, jarInfo.getJarName());
        assertEquals(jarPath, jarInfo.getJarPath());
        assertEquals(version, jarInfo.getVersion());
        assertEquals(createTime, jarInfo.getCreateTime());
        assertEquals(analyzeTime, jarInfo.getAnalyzeTime());
        assertEquals(sourceRepo, jarInfo.getSourceRepo());
        assertEquals(sourceBranch, jarInfo.getSourceBranch());
        assertEquals(sourceCommitId, jarInfo.getSourceCommitId());
    }
}
