package com.example.jaranalyzer.core.model;

import com.example.jaranalyzer.Main;
import com.example.jaranalyzer.core.CoreService;
import com.example.jaranalyzer.database.DataStorageService;
import com.example.jaranalyzer.packager.CodePackager;
import com.example.jaranalyzer.parser.ClassParser;
import com.example.jaranalyzer.parser.JarParser;
import com.example.jaranalyzer.utils.VersionManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.io.File;
import java.io.IOException;
import java.util.List;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        classes = Main.class)
@ActiveProfiles("test")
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

    // @Test
    // public void testInitHuaweiCloudClient() throws IOException, InterruptedException {
    //     String accessKey = "MHS6HNVFKLE5OD4DWVGV";
    //     String secretKey = "pBc1y8cCV4CtAw94fogONhrqLkFK5zY3OBITromJ";
    //     String region = "cn-east-3";

    //     String repositoryId = "7328337";
    //     String branch = "release"; 
    //     String projectId = "6f744097761e49dfb2ef709cb2482d92";
    //     String targetDirectory = "./downloaded-code";
    //     String jarTargetDirectory = "com/smart";
    //     File downloadedFiles = new File(
    //             "C:\\Users\\e-tong.cheng\\AppData\\Local\\Temp\\downloaded-code6650833835971300996");

    //     // 2. 生成新版本号
    //     String newVersion = VersionManager.generateVersion();
    //     System.out.println("生成新版本号: " + newVersion);

    //     // 3. 打包项目生成JAR文件
    //     System.out.println("开始打包项目...");
    //     List<File> jarFiles = codePackager.packageProject(downloadedFiles, true);
    //     System.out.println("项目打包完成，生成 " + jarFiles.size() + " 个JAR文件");
    //     System.out.println("jar地址 " + jarFiles.get(0).getAbsolutePath());
    //     // 4. 解析JAR文件并保存数据
    //     // for (File jarFile : jarFiles) {
    //     //     analyzeJarFile(jarFile, jarTargetDirectory, newVersion, repositoryId, branch);
    //     // }

    // }

    @Test
    public void test() throws IOException {
        File jarFile = new File(
                "C:\\Users\\e-tong.cheng\\AppData\\Local\\Temp\\downloaded-code6650833835971300996\\vehicle-admin-service\\target\\vehicle-admin-service.jar");

        coreService.analyzeJarFile(jarFile, "BOOT-INF/classes/com/smart", "20260416", "7328337", "release");
    }

}
