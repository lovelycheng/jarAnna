package com.example.jaranalyzer.core;

import cn.hutool.core.io.FileUtil;
import com.example.jaranalyzer.cloud.HuaweiCloudClient;
import com.example.jaranalyzer.cloud.HuaweiCloudClientImpl;
import com.example.jaranalyzer.model.ClassInfo;
import com.example.jaranalyzer.model.JarInfo;
import com.example.jaranalyzer.model.MethodCall;
import com.example.jaranalyzer.model.MethodInfo;
import com.example.jaranalyzer.model.dto.HttpInterfaceImpactDTO;
import com.example.jaranalyzer.model.dto.ImpactAnalysisDTO;
import com.example.jaranalyzer.database.DataStorageService;
import com.example.jaranalyzer.packager.CodePackager;
import com.example.jaranalyzer.parser.ClassParser;
import com.example.jaranalyzer.parser.JarParser;
import com.example.jaranalyzer.utils.CommonUtils;
import com.example.jaranalyzer.utils.VersionManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 核心服务层
 * 协调整个代码分析流程，包括：
 * 1. 从华为云下载代码仓库
 * 2. 使用Maven/Gradle打包项目
 * 3. 解析JAR文件提取类和方法的字节码信息
 * 4. 通过ASM框架分析字节码获取方法调用关系
 * 5. 保存分析数据到数据库
 * 6. 提供分支差异分析和HTTP接口影响分析功能
 */
@Service
@Slf4j
public class CoreService {

    private final HuaweiCloudClient huaweiCloudClient;
    private final CodePackager codePackager;
    private final JarParser jarParser;
    private final ClassParser classParser;
    private final DataStorageService dataStorageService;
    private final BranchDiffAnalyzer branchDiffAnalyzer;

    @Autowired
    public CoreService(DataStorageService dataStorageService, BranchDiffAnalyzer branchDiffAnalyzer,HuaweiCloudClient huaweiCloudClient,CodePackager codePackager) {
        this.huaweiCloudClient = huaweiCloudClient;
        this.codePackager = codePackager;
        this.jarParser = new JarParser();
        this.classParser = new ClassParser();
        this.dataStorageService = dataStorageService;
        this.branchDiffAnalyzer = branchDiffAnalyzer;
    }


    /**
     * 完整的分析流程：下载代码 -> 打包 -> 解析 -> 保存数据
     * 这是整个系统的入口方法，串联起所有的分析步骤
     * 
     * @param repositoryId 代码仓ID，用于从华为云定位具体的代码仓库
     * @param branch 分支名称，指定要分析哪个分支的代码
     * @param jarTargetDirectory JAR包目标分析目录，通常是BOOT-INF/classes
     * @param prefix 要分析的包名前缀，用于过滤只分析特定包下的类，如"com.smart"
     * @throws IOException IO异常
     * @throws InterruptedException 中断异常
     */
    public void analyzeCodeRepository(String repositoryId, String branch, String jarTargetDirectory, String prefix)
            throws Exception {
        
        // 步骤1：从华为云下载代码仓库到本地临时目录
        System.out.println("开始下载代码仓...");
        File downloadDir = FileUtil.getTmpDir();
        if (!downloadDir.exists()) {
            downloadDir.mkdirs();
        }
        
        File downloadedFiles = huaweiCloudClient.downloadCodeRepository(repositoryId, branch, downloadDir);
        System.out.println("代码仓下载完成");

        // 步骤2：生成新版本号，每次分析都会生成唯一的版本号用于区分不同分析结果
        String newVersion = VersionManager.generateVersion();
        System.out.println("生成新版本号: " + newVersion);

        // 步骤3：打包项目生成JAR文件，支持Maven和Gradle两种项目类型
        System.out.println("开始打包项目...");
        List<File> jarFiles = codePackager.packageProject(downloadedFiles, true);
        System.out.println("项目打包完成，生成 " + jarFiles.size() + " 个JAR文件");

        // 步骤4：遍历每个JAR文件进行解析和数据分析
        for (File jarFile : jarFiles) {
            analyzeJarFile(jarFile, jarTargetDirectory, newVersion, repositoryId, branch, prefix);
        }

    }


    /**
     * 分析单个JAR文件的核心逻辑
     * 1. 创建JarInfo记录JAR文件的基本信息
     * 2. 解析JAR中的class文件，提取类信息、方法信息、方法调用关系
     * 3. 批量保存所有数据到数据库
     * 
     * @param jarFile JAR文件对象
     * @param targetDirectory 目标分析目录，用于过滤要分析的类
     * @param version 版本号，关联本次分析的所有数据
     * @param repositoryId 代码仓ID
     * @param branch 分支名称
     * @param packagePrefix 要分析的包名前缀，如"com.smart"，为null或空表示分析所有类
     * @throws IOException IO异常
     */
    public void analyzeJarFile(File jarFile, String targetDirectory, String version,
                               String repositoryId, String branch, String packagePrefix) 
            throws IOException {
        
        System.out.println("开始分析JAR文件: " + jarFile.getName());
        if (packagePrefix != null && !packagePrefix.isEmpty()) {
            System.out.println("只分析包名前缀为: " + packagePrefix + " 的类");
        }

        // 步骤1：创建JarInfo对象，保存JAR文件的基本信息
        JarInfo jarInfo = new JarInfo();
        jarInfo.setJarId(CommonUtils.generateUUID());
        jarInfo.setJarName(jarFile.getName());
        jarInfo.setJarPath(jarFile.getAbsolutePath());
        jarInfo.setVersion(version);
        jarInfo.setCreateTime(LocalDateTime.now());
        jarInfo.setAnalyzeTime(LocalDateTime.now());
        jarInfo.setSourceRepo(repositoryId);
        jarInfo.setSourceBranch(branch);
        
        // 步骤2：使用JarParser解析JAR文件，返回目标目录下的所有类文件（字节码）
        Map<String, byte[]> classFiles = jarParser.parseJarFileWithNames(
                jarFile.getAbsolutePath(), targetDirectory);
        
        // 步骤3：保存JAR信息到数据库
        dataStorageService.storeJarInfo(jarInfo);
        
        int analyzedClassCount = 0;
        int skippedClassCount = 0;
        
        // 步骤4：批量收集数据，避免频繁操作数据库
        List<ClassInfo> allClassInfos = new ArrayList<>();
        List<MethodInfo> allMethodInfos = new ArrayList<>();
        List<MethodCall> allMethodCalls = new ArrayList<>();
        
        // 步骤5：遍历每个类文件进行解析
        for (Map.Entry<String, byte[]> entry : classFiles.entrySet()) {
            
            String className = entry.getKey();
            byte[] classBytes = entry.getValue();
            
            // 步骤5a：包名过滤，只分析指定包名前缀的类
            if (packagePrefix != null && !packagePrefix.isEmpty()) {
                if (!className.startsWith(packagePrefix)) {
                    skippedClassCount++;
                    continue;
                }
            }
            
            analyzedClassCount++;
            String classId = CommonUtils.generateUUID();
            // 步骤5b：使用ClassParser解析类信息（类名、包名、修饰符等）
            ClassInfo classInfo = classParser.parseClass(classBytes);
            classInfo.setJarId(jarInfo.getJarId());
            classInfo.setVersion(version);
            classInfo.setClassId(classId);
            allClassInfos.add(classInfo);
            
            // 步骤5c：使用ClassParser解析方法信息（方法名、参数、返回类型、修饰符等）
            List<MethodInfo> methodInfos = classParser.parseMethods(classBytes);
            for (MethodInfo methodInfo : methodInfos) {
                methodInfo.setJarId(jarInfo.getJarId());
                methodInfo.setVersion(version);
                methodInfo.setClassId(classId);
            }
            allMethodInfos.addAll(methodInfos);
            
            // 步骤5d：使用ClassParser的ASM MethodVisitor解析方法体中的方法调用指令
            List<MethodCall> methodCalls = classParser.parseMethodCalls(
                    classBytes, jarInfo.getJarId(), version, packagePrefix);
            allMethodCalls.addAll(methodCalls);
        }
        
        // 步骤6：批量保存所有数据到数据库，提高性能
        System.out.println("开始批量保存数据...");
        long startTime = System.currentTimeMillis();
        
        dataStorageService.storeClassInfos(allClassInfos);
        dataStorageService.storeMethodInfos(allMethodInfos);
        dataStorageService.storeMethodCalls(allMethodCalls);
        
        long endTime = System.currentTimeMillis();
        System.out.println("数据保存完成，耗时: " + (endTime - startTime) + "ms");
        
        System.out.println("JAR文件分析完成: " + jarFile.getName());
        System.out.println("分析类数量: " + analyzedClassCount + ", 跳过类数量: " + skippedClassCount);
        System.out.println("保存类信息: " + allClassInfos.size() + " 条");
        System.out.println("保存方法信息: " + allMethodInfos.size() + " 条");
        System.out.println("保存方法调用链: " + allMethodCalls.size() + " 条");
    }

    /**
     * 分支差异分析入口
     * 对比两个分支的代码差异，找出新增、删除、变更的方法，并追踪这些变更影响的接口
     * 
     * @param repositoryId 代码仓ID
     * @param sourceBranch 源分支（基准分支）
     * @param targetBranch 目标分支（变更分支）
     * @return 影响分析结果，包含变更方法和受影响接口的详细信息
     */
    public ImpactAnalysisDTO analyzeBranchDiff(String repositoryId, String sourceBranch, String targetBranch) {
        log.info("开始分析分支差异: repositoryId={}, sourceBranch={}, targetBranch={}", 
                repositoryId, sourceBranch, targetBranch);
        return branchDiffAnalyzer.analyzeBranchDiff(repositoryId, sourceBranch, targetBranch);
    }

    /**
     * HTTP接口影响分析入口
     * 专门分析代码变更对HTTP接口的影响，会追踪从变更方法到HTTP接口的完整调用链
     * 
     * @param repositoryId 代码仓ID
     * @param sourceBranch 源分支（基准分支）
     * @param targetBranch 目标分支（变更分支）
     * @return HTTP接口影响分析结果，包含受影响接口及其调用链信息
     */
    public HttpInterfaceImpactDTO analyzeHttpInterfaceImpact(String repositoryId, String sourceBranch, String targetBranch) {
        log.info("开始分析HTTP接口影响: repositoryId={}, sourceBranch={}, targetBranch={}",
                repositoryId, sourceBranch, targetBranch);
        return branchDiffAnalyzer.analyzeHttpInterfaceImpact(repositoryId, sourceBranch, targetBranch);
    }

    /**
     * 综合影响分析：快照对比 + merge commit 日志
     *
     * <p>工作方式：
     * <ul>
     *   <li>迭代开始时创建 release JAR 的调用链快照（sourceVersion）</li>
     *   <li>迭代结束时创建 release JAR 的调用链快照（targetVersion）</li>
     *   <li>对比两个快照差异（新增/删除/方法体变更）</li>
     *   <li>结合 release 分支最近 N 次 merge commit 的提交日志</li>
     *   <li>生成受影响的接口信息 + commit 上下文</li>
     * </ul>
     *
     * @param repositoryId 代码仓 ID
     * @param sourceVersion 基准版本号（迭代开始快照）
     * @param targetVersion 目标版本号（迭代结束快照）
     * @param branch release 分支名（用于查 commit）
     * @param commitLimit 最近 N 次 commit（1-100，0 表示不查 commit）
     * @return 综合影响分析结果
     */
    public ImpactAnalysisDTO analyzeImpact(String repositoryId,
                                           String sourceVersion,
                                           String targetVersion,
                                           String branch,
                                           int commitLimit) {
        log.info("开始综合影响分析: repositoryId={}, sourceVersion={}, targetVersion={}, branch={}, commitLimit={}",
                repositoryId, sourceVersion, targetVersion, branch, commitLimit);
        return branchDiffAnalyzer.analyzeImpact(repositoryId, sourceVersion, targetVersion, branch, commitLimit);
    }

    /**
     * 使用Git Diff分析分支差异（新方法）
     * 
     * <p>直接通过git命令获取差异，不需要先打包JAR，速度更快。
     * 这是推荐的分支差异分析方法，相比传统方法有显著优势。
     * 
     * <h3>核心概念</h3>
     * <p><b>分析JAR包是整个流程的基础</b>：先有JAR的分析才有调用链路分析。
     * Git Diff的数据是更简单的方式获取到改动的文件，不然的话需要全量数据比较。
     * 
     * <h3>前置条件</h3>
     * <p>必须先调用{@link #analyzeCodeRepository}分析基准分支，生成方法调用关系数据：
     * <pre>{@code
     * // 1. 先分析基准分支（生成方法调用关系数据）
     * coreService.analyzeCodeRepository(repositoryId, sourceBranch, "BOOT-INF/classes", "com.smart");
     * String version = "v1.0.0_20260417_001"; // 基准分支的版本号
     * 
     * // 2. 然后可以使用Git Diff分析目标分支
     * ImpactAnalysisDTO result = coreService.analyzeBranchDiffWithGit(
     *     repositoryId, sourceBranch, targetBranch, version
     * );
     * }</pre>
     * 
     * <h3>执行流程</h3>
     * <ol>
     *   <li>下载代码仓库到本地临时目录</li>
     *   <li>使用git diff获取修改的文件和方法</li>
     *   <li>查询数据库获取方法调用关系（基于基准分支的分析结果）</li>
     *   <li>追踪变更方法到HTTP接口</li>
     *   <li>返回完整的分析结果</li>
     * </ol>
     * 
     * <h3>与传统方法对比</h3>
     * <table border="1">
     *   <tr>
     *     <th>对比项</th>
     *     <th>传统方法（analyzeBranchDiff）</th>
     *     <th>Git Diff方法（本方法）</th>
     *   </tr>
     *   <tr>
     *     <td>前置步骤</td>
     *     <td>需要分析两个分支的JAR包</td>
     *     <td>只需分析基准分支</td>
     *   </tr>
     *   <tr>
     *     <td>差异获取</td>
     *     <td>全量数据比较（慢）</td>
     *     <td>git diff增量获取（快）</td>
     *   </tr>
     *   <tr>
     *     <td>适用场景</td>
     *     <td>首次分析或需要完整数据</td>
     *     <td>快速分析分支差异</td>
     *   </tr>
     * </table>
     * 
     * <h3>性能优势</h3>
     * <ul>
     *   <li><b>速度快</b>：直接使用git diff，避免打包和字节码解析</li>
     *   <li><b>资源少</b>：不需要生成和处理大型JAR文件</li>
     *   <li><b>更精确</b>：直接分析源代码差异，避免字节码解析误差</li>
     * </ul>
     * 
     * @param repositoryId 代码仓ID，用于从华为云定位具体的代码仓库
     * @param sourceBranch 源分支（基准分支），必须已通过analyzeCodeRepository分析
     * @param targetBranch 目标分支（变更分支），可以是本地分支或远程分支
     * @param version 分析版本号，基准分支的分析版本号，用于查询方法调用关系
     * @return 影响分析结果，包含变更方法和受影响接口的详细信息
     * @throws Exception 如果下载代码或分析过程失败
     * @see BranchDiffAnalyzer#analyzeBranchDiffWithGit
     * @see GitDiffService
     */
    public ImpactAnalysisDTO analyzeBranchDiffWithGit(String repositoryId, String sourceBranch, 
                                                      String targetBranch, String version) throws Exception {
        log.info("开始Git Diff分析: repositoryId={}, sourceBranch={}, targetBranch={}", 
                repositoryId, sourceBranch, targetBranch);
        
        // 步骤1：下载代码仓库到本地临时目录
        log.info("开始下载代码仓...");
        File downloadDir = FileUtil.getTmpDir();
        if (!downloadDir.exists()) {
            downloadDir.mkdirs();
        }
        
        File repositoryPath = huaweiCloudClient.downloadCodeRepository(repositoryId, targetBranch, downloadDir);
        log.info("代码仓下载完成: {}", repositoryPath.getAbsolutePath());
        
        // 步骤2：使用Git Diff分析分支差异
        ImpactAnalysisDTO result = branchDiffAnalyzer.analyzeBranchDiffWithGit(
                repositoryPath.getAbsolutePath(), 
                repositoryId, 
                sourceBranch, 
                targetBranch, 
                version
        );
        
        log.info("Git Diff分析完成: 变更方法={}, 受影响接口={}", 
                result.getTotalChangedMethods(), result.getTotalAffectedInterfaces());
        
        return result;
    }
}