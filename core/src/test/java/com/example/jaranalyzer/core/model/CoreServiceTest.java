package com.example.jaranalyzer.core.model;

import com.example.jaranalyzer.Main;
import com.example.jaranalyzer.core.CoreService;
import com.example.jaranalyzer.database.DataStorageService;
import com.example.jaranalyzer.database.mapper.MethodCallMapper;
import com.example.jaranalyzer.database.mapper.MethodInfoMapper;
import com.example.jaranalyzer.model.MethodCall;
import com.example.jaranalyzer.model.MethodInfo;
import com.example.jaranalyzer.model.dto.ImpactAnalysisDTO;
import com.example.jaranalyzer.packager.CodePackager;
import com.example.jaranalyzer.parser.ClassParser;
import com.example.jaranalyzer.parser.JarParser;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;

import java.io.File;
import java.io.IOException;
import java.util.List;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        classes = Main.class)
@ActiveProfiles("test")
@Sql(scripts = "classpath:db_schema.sql", executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
public class CoreServiceTest {

    @Autowired
    CoreService coreService;
    @Autowired
    private CodePackager codePackager;
    @Autowired
    private JarParser jarParser;
    @Autowired
    private ClassParser classParser;
    @Autowired
    private DataStorageService dataStorageService;
    @Autowired
    private MethodInfoMapper methodInfoMapper;
    @Autowired
    private MethodCallMapper methodCallMapper;

    @Test
    public void test() throws IOException {
        // 用 jarAnna 项目自己构建出的 JAR 来测试
        File jarFile = new File(
                "/Users/chengtong/trae-workspace/jarAnna/app/target/app-1.0-SNAPSHOT.jar");

        coreService.analyzeJarFile(
                jarFile,
                "BOOT-INF/classes",
                "test_local_001",
                "local-repo",
                "master",
                "com.example.jaranalyzer");

        // ===== 验证入口识别和调用链路连通性 =====
        String version = "test_local_001";

        System.out.println("\n========== 入口识别统计 ==========");
        LambdaQueryWrapper<MethodInfo> entryWrapper = new LambdaQueryWrapper<>();
        entryWrapper.eq(MethodInfo::getVersion, version)
                    .ne(MethodInfo::getEntryType, "method");
        List<MethodInfo> entries = methodInfoMapper.selectList(entryWrapper);
        System.out.println("识别到的入口方法数: " + entries.size());
        for (MethodInfo m : entries) {
            System.out.println("  [" + m.getEntryType() + "] " +
                    m.getFullClassName() + "." + m.getMethodName() + m.getSignature());
            System.out.println("    annotations: " + m.getAnnotations());
        }

        System.out.println("\n========== 入口类型分布 ==========");
        for (String type : new String[]{"http_entry", "mq_entry", "method"}) {
            LambdaQueryWrapper<MethodInfo> w = new LambdaQueryWrapper<>();
            w.eq(MethodInfo::getVersion, version).eq(MethodInfo::getEntryType, type);
            Long c = methodInfoMapper.selectCount(w);
            System.out.println("  " + type + ": " + c);
        }

        System.out.println("\n========== 调用链路连通性验证 ==========");
        int connected = 0, broken = 0;
        for (MethodInfo entry : entries) {
            String fullMethod = entry.getFullClassName() + "." + entry.getMethodName() + entry.getSignature();
            LambdaQueryWrapper<MethodCall> cw = new LambdaQueryWrapper<>();
            cw.eq(MethodCall::getCallerFullMethod, fullMethod)
              .eq(MethodCall::getVersion, version);
            Long outDeg = methodCallMapper.selectCount(cw);
            if (outDeg > 0) {
                connected++;
                System.out.println("  [OK] " + fullMethod + " → " + outDeg + " 条出边");
            } else {
                broken++;
                System.out.println("  [BROKEN] " + fullMethod + " → 0 条出边（链路断开）");
            }
        }
        System.out.println("连通入口数: " + connected + " / 断开入口数: " + broken);

        System.out.println("\n========== 样本调用关系（前 5 条） ==========");
        LambdaQueryWrapper<MethodCall> sw = new LambdaQueryWrapper<>();
        sw.eq(MethodCall::getVersion, version).last("LIMIT 5");
        List<MethodCall> samples = methodCallMapper.selectList(sw);
        for (MethodCall c : samples) {
            System.out.println("  " + c.getCallerFullMethod() + "  →  " + c.getCalleeFullMethod());
        }
    }

    /**
     * 测试综合影响分析：快照对比 + 影响接口追踪
     *
     * 场景：用 jarAnna 项目自身的两个版本 JAR 模拟"迭代开始/结束"快照
     * - 旧 JAR：git commit 5a69507（Phase 1-3 改动之前）→ test_old_snapshot
     * - 新 JAR：当前工作区代码（包含 method_body_hash、analyzeImpact、/impact 端点等）→ test_new_snapshot
     * - 对比两个快照，应该能看到三类变更：新增/删除/方法体变更
     */
    @Test
    public void testAnalyzeImpact() throws IOException {
        File oldJar = new File("/tmp/app-old.jar");
        File newJar = new File(
                "/Users/chengtong/trae-workspace/jarAnna/app/target/app-1.0-SNAPSHOT.jar");

        String oldVersion = "test_old_snapshot";
        String newVersion = "test_new_snapshot";
        String repoId = "local-repo";
        String branch = "master";

        // ===== 1. 分析旧版本 JAR（迭代开始快照）=====
        System.out.println("\n========== 1. 分析旧版本 JAR（迭代开始快照）==========");
        coreService.analyzeJarFile(oldJar, "BOOT-INF/classes", oldVersion, repoId, branch,
                "com.example.jaranalyzer");
        printVersionStats(oldVersion, "旧版本");

        // ===== 2. 分析新版本 JAR（迭代结束快照）=====
        System.out.println("\n========== 2. 分析新版本 JAR（迭代结束快照）==========");
        coreService.analyzeJarFile(newJar, "BOOT-INF/classes", newVersion, repoId, branch,
                "com.example.jaranalyzer");
        printVersionStats(newVersion, "新版本");

        // ===== 3. 调用 analyzeImpact 做快照对比 =====
        System.out.println("\n========== 3. 综合影响分析 ==========");
        // commitLimit=0：跳过华为云 commit 查询（jarAnna 不在华为云上）
        ImpactAnalysisDTO result = coreService.analyzeImpact(
                repoId, oldVersion, newVersion, branch, 0);

        // ===== 4. 打印结果 =====
        System.out.println("\n========== 影响分析结果 ==========");
        System.out.println("analysisId: " + result.getAnalysisId());
        System.out.println("sourceVersion: " + result.getSourceVersion());
        System.out.println("targetVersion: " + result.getTargetVersion());
        System.out.println();
        System.out.println("总变更方法数: " + result.getTotalChangedMethods());
        System.out.println("  - 新增: " + result.getTotalAddedMethods());
        System.out.println("  - 删除: " + result.getTotalRemovedMethods());
        System.out.println("  - 方法体变更: " + result.getTotalBodyChangedMethods());
        System.out.println("受影响接口数: " + result.getTotalAffectedInterfaces());

        // 按变更类型分组打印
        System.out.println("\n--- 新增方法（前 10 条）---");
        result.getChangedMethods().stream()
                .filter(m -> "added".equals(m.getChangeType()))
                .limit(10)
                .forEach(m -> System.out.println("  [+] " + m.getFullMethodName()));

        System.out.println("\n--- 删除方法（前 10 条）---");
        result.getChangedMethods().stream()
                .filter(m -> "removed".equals(m.getChangeType()))
                .limit(10)
                .forEach(m -> System.out.println("  [-] " + m.getFullMethodName()));

        System.out.println("\n--- 方法体变更（前 10 条）---");
        result.getChangedMethods().stream()
                .filter(m -> "body_changed".equals(m.getChangeType()))
                .limit(10)
                .forEach(m -> System.out.println("  [~] " + m.getFullMethodName()));

        System.out.println("\n--- 受影响接口 ---");
        for (ImpactAnalysisDTO.ChangedMethodImpact impact : result.getChangedMethods()) {
            if (!impact.getAffectedInterfaces().isEmpty()) {
                for (ImpactAnalysisDTO.AffectedInterface iface : impact.getAffectedInterfaces()) {
                    System.out.println("  " + iface.getHttpMethod() + " " + iface.getPath()
                            + " ← " + impact.getChangeType() + ": " + impact.getFullMethodName());
                }
            }
        }

        // ===== 5. 基本断言 =====
        org.junit.jupiter.api.Assertions.assertTrue(result.getTotalChangedMethods() > 0,
                "应该检测到变更方法（我们改了很多代码）");
        org.junit.jupiter.api.Assertions.assertTrue(result.getTotalAddedMethods() > 0,
                "应该有新增方法（analyzeImpact、CommitInfo 等）");
        org.junit.jupiter.api.Assertions.assertTrue(result.getTotalBodyChangedMethods() > 0,
                "应该有方法体变更（ClassParser、BranchDiffAnalyzer 等）");
    }

    /**
     * 打印某版本的统计信息：方法数、入口数、有 hash 的方法数
     */
    private void printVersionStats(String version, String label) {
        LambdaQueryWrapper<MethodInfo> baseWrapper = new LambdaQueryWrapper<>();
        baseWrapper.eq(MethodInfo::getVersion, version);
        Long totalMethods = methodInfoMapper.selectCount(baseWrapper);

        LambdaQueryWrapper<MethodInfo> entryWrapper = new LambdaQueryWrapper<>();
        entryWrapper.eq(MethodInfo::getVersion, version)
                    .ne(MethodInfo::getEntryType, "method");
        Long entryCount = methodInfoMapper.selectCount(entryWrapper);

        LambdaQueryWrapper<MethodInfo> hashWrapper = new LambdaQueryWrapper<>();
        hashWrapper.eq(MethodInfo::getVersion, version)
                   .isNotNull(MethodInfo::getMethodBodyHash);
        Long hashCount = methodInfoMapper.selectCount(hashWrapper);

        LambdaQueryWrapper<MethodCall> callWrapper = new LambdaQueryWrapper<>();
        callWrapper.eq(MethodCall::getVersion, version);
        Long callCount = methodCallMapper.selectCount(callWrapper);

        System.out.println(label + " [" + version + "]: " + totalMethods + " 方法, "
                + entryCount + " 入口, " + hashCount + " 有hash, " + callCount + " 调用关系");
    }

}
