package com.example.jaranalyzer.app;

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

    @Override
    public void run(ApplicationArguments args) {
        try {
            // 初始化华为云客户端（这里需要填写真实的华为云访问密钥和区域）
            String accessKey = "your-access-key";
            String secretKey = "your-secret-key";
            String region = "your-region";
            coreService.initHuaweiCloudClient(accessKey, secretKey, region);
            
            // 定义分析参数
            String repositoryId = "your-repository-id";
            String branch = "your-branch";
            String projectId = "your-project-id";
            String targetDirectory = "./downloaded-code";
            String jarTargetDirectory = "com/example/jaranalyzer";
            
            // 执行完整的分析流程
            coreService.analyzeCodeRepository(repositoryId, branch, projectId, targetDirectory, jarTargetDirectory);
            
            System.out.println("JAR包分析完成！");
            
        } catch (IOException | InterruptedException e) {
            e.printStackTrace();
        }
    }
}