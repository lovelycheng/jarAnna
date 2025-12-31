package com.example.jaranalyzer.core;

import com.example.jaranalyzer.cloud.HuaweiCloudClient;
import com.example.jaranalyzer.cloud.HuaweiCloudClientImpl;
import com.example.jaranalyzer.model.ClassInfo;
import com.example.jaranalyzer.model.JarInfo;
import com.example.jaranalyzer.model.MethodCall;
import com.example.jaranalyzer.model.MethodInfo;
import com.example.jaranalyzer.database.DataStorageService;
import com.example.jaranalyzer.database.service.VersionService;
import com.example.jaranalyzer.packager.CodePackager;
import com.example.jaranalyzer.parser.ClassParser;
import com.example.jaranalyzer.parser.JarParser;
import com.example.jaranalyzer.utils.CommonUtils;
import com.example.jaranalyzer.utils.VersionManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class CoreService {

    private final HuaweiCloudClient huaweiCloudClient;
    private final CodePackager codePackager;
    private final JarParser jarParser;
    private final ClassParser classParser;
    private final DataStorageService dataStorageService;
    private final VersionService versionService;

    @Autowired
    public CoreService(DataStorageService dataStorageService, VersionService versionService) {
        // 初始化各个模块的客户端和服务
        this.huaweiCloudClient = new HuaweiCloudClientImpl();
        this.codePackager = new CodePackager();
        this.jarParser = new JarParser();
        this.classParser = new ClassParser();
        this.dataStorageService = dataStorageService;
        this.versionService = versionService;
    }

    /**
     * 初始化华为云客户端
     * @param accessKey 华为云访问密钥
     * @param secretKey 华为云秘密密钥
     * @param region 区域
     */
    public void initHuaweiCloudClient(String accessKey, String secretKey, String region) {
        huaweiCloudClient.init(accessKey, secretKey, region);
    }

    /**
     * 完整的分析流程：下载代码 -> 打包 -> 解析 -> 保存数据
     * @param repositoryId 代码仓ID
     * @param branch 分支
     * @param projectId 项目ID
     * @param targetDirectory 下载目标目录
     * @param jarTargetDirectory JAR包目标分析目录
     * @throws IOException IO异常
     * @throws InterruptedException 中断异常
     */
    public void analyzeCodeRepository(String repositoryId, String branch, String projectId,
                                      String targetDirectory, String jarTargetDirectory) 
            throws IOException, InterruptedException {
        
        // 1. 下载代码仓
        System.out.println("开始下载代码仓...");
        File downloadDir = new File(targetDirectory);
        if (!downloadDir.exists()) {
            downloadDir.mkdirs();
        }
        
        List<File> downloadedFiles = huaweiCloudClient.downloadCodeRepository(repositoryId, branch, downloadDir);
        System.out.println("代码仓下载完成，共下载 " + downloadedFiles.size() + " 个文件");

        // 2. 生成新版本号
        String newVersion = VersionManager.generateVersion();
        System.out.println("生成新版本号: " + newVersion);

        // 3. 打包项目生成JAR文件
        System.out.println("开始打包项目...");
        List<File> jarFiles = codePackager.packageProject(downloadDir, true);
        System.out.println("项目打包完成，生成 " + jarFiles.size() + " 个JAR文件");

        // 4. 解析JAR文件并保存数据
        for (File jarFile : jarFiles) {
            analyzeJarFile(jarFile, jarTargetDirectory, newVersion, repositoryId, branch);
        }

        // 5. 创建新版本并激活
        versionService.createNewVersion("JAR分析版本: " + newVersion);
        System.out.println("版本 " + newVersion + " 已创建并激活");
    }

    /**
     * 分析单个JAR文件
     * @param jarFile JAR文件
     * @param targetDirectory 目标分析目录
     * @param version 版本号
     * @param repositoryId 代码仓ID
     * @param branch 分支
     * @throws IOException IO异常
     */
    public void analyzeJarFile(File jarFile, String targetDirectory, String version,
                               String repositoryId, String branch) 
            throws IOException {
        
        System.out.println("开始分析JAR文件: " + jarFile.getName());

        // 1. 创建JAR信息
        JarInfo jarInfo = new JarInfo();
        jarInfo.setJarId(CommonUtils.generateUUID());
        jarInfo.setJarName(jarFile.getName());
        jarInfo.setJarPath(jarFile.getAbsolutePath());
        jarInfo.setVersion(version);
        jarInfo.setCreateTime(LocalDateTime.now());
        jarInfo.setAnalyzeTime(LocalDateTime.now());
        jarInfo.setSourceRepo(repositoryId);
        jarInfo.setSourceBranch(branch);
        
        // 2. 解析JAR文件中的类
        Map<String, byte[]> classFiles = jarParser.parseJarFileWithNames(
                jarFile.getAbsolutePath(), targetDirectory);
        
        // 3. 保存JAR信息
        dataStorageService.storeJarInfo(jarInfo);
        
        // 4. 解析每个类文件
        for (Map.Entry<String, byte[]> entry : classFiles.entrySet()) {
            String className = entry.getKey();
            byte[] classBytes = entry.getValue();
            
            // 5. 解析类信息
            ClassInfo classInfo = classParser.parseClass(classBytes);
            classInfo.setJarId(jarInfo.getJarId());
            classInfo.setVersion(version);
            
            // 6. 解析方法信息
            List<MethodInfo> methodInfos = classParser.parseMethods(classBytes);
            for (MethodInfo methodInfo : methodInfos) {
                methodInfo.setJarId(jarInfo.getJarId());
                methodInfo.setVersion(version);
            }
            
            // 7. 解析方法调用链
            List<MethodCall> methodCalls = classParser.parseMethodCalls(classBytes, jarInfo.getJarId(), version);
            
            // 8. 保存类信息
            dataStorageService.storeClassInfo(classInfo);
            
            // 9. 保存方法信息
            dataStorageService.storeMethodInfos(methodInfos);
            
            // 10. 保存方法调用链
            dataStorageService.storeMethodCalls(methodCalls);
        }
        
        System.out.println("JAR文件分析完成: " + jarFile.getName());
    }
}