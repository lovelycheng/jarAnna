package com.example.jaranalyzer;

import com.example.jaranalyzer.core.CoreService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.io.IOException;

@SpringBootApplication(scanBasePackages = "com.example.jaranalyzer")
public class Main implements ApplicationRunner {

    private final CoreService coreService;

    @Autowired
    public Main(CoreService coreService) {
        this.coreService = coreService;
    }

    public static void main(String[] args) {
        SpringApplication.run(Main.class, args);
    }

    //huawei:
    //  cloud:
    //    secretAccessKey: pBc1y8cCV4CtAw94fogONhrqLkFK5zY3OBITromJ
    //    accessKeyId: MHS6HNVFKLE5OD4DWVGV
    //    userName: public-devcloud-project
    //    userId: 0172be857fa24c458820841ee7392ce2
    //    userNumId: 700389496
    //    customFieldName: '测试阶段'
    //    pmoId: c926d5e4a97f461a8c5f8bf76b3a89fb

    @Override
    public void run(ApplicationArguments args) {
        try {
            // 初始化华为云客户端（这里需要填写真实的华为云访问密钥和区域）
            String accessKey = "MHS6HNVFKLE5OD4DWVGV";
            String secretKey = "pBc1y8cCV4CtAw94fogONhrqLkFK5zY3OBITromJ";
            String region = "cn-east-3";
            coreService.initHuaweiCloudClient(accessKey, secretKey, region);
            
            // 定义分析参数
            String repositoryId = "7328337";
            String branch = "release";
            String projectId = "6f744097761e49dfb2ef709cb2482d92";
            String targetDirectory = "./downloaded-code";
            String jarTargetDirectory = "com/smart";
            
            // 执行完整的分析流程
            coreService.analyzeCodeRepository(repositoryId, branch, projectId, targetDirectory, jarTargetDirectory);
            
            System.out.println("JAR包分析完成！");
            
        } catch (IOException | InterruptedException e) {
            e.printStackTrace();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}