package com.example.jaranalyzer;

import java.io.File;

import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.context.SpringBootTest;

import com.example.jaranalyzer.cloud.HuaweiCloudClient;
import org.springframework.test.context.junit4.SpringRunner;


@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        classes = MainApplication.class)
public class HuaweiCloudClientTest {

    @Autowired
    private HuaweiCloudClient huaweiCloudClient;

    @Test
    public void testDownloadFile() throws Exception {
        String accessKey = "MHS6HNVFKLE5OD4DWVGV";
        String secretKey = "pBc1y8cCV4CtAw94fogONhrqLkFK5zY3OBITromJ";
        String region = "cn-east-3";
//        huaweiCloudClient.init(accessKey, secretKey, region);
        String repositoryId = "7328337";
        String branch = "release";
        String projectId = "6f744097761e49dfb2ef709cb2482d92";
        String targetDirectory = "./downloaded-code";
        String jarTargetDirectory = "com/smart";

        File downloadDir = new File(targetDirectory);
        if (!downloadDir.exists()) {
            downloadDir.mkdirs();
        }

        huaweiCloudClient.downloadCodeRepository(repositoryId, branch, downloadDir);
    }
}
