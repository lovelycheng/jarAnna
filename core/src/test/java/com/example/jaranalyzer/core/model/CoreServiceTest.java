package com.example.jaranalyzer.core.model;

import com.example.jaranalyzer.Main;
import com.example.jaranalyzer.core.CoreService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.io.File;
import java.io.IOException;


@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        classes = Main.class)
@ActiveProfiles("test")
public class CoreServiceTest {

    @Autowired
    CoreService coreService;

    @Test
    public void test() throws IOException {
        File jarFile = new File("C:\\Users\\e-tong.cheng\\AppData\\Local\\Temp\\TestGitRepository9369347204236311367\\vehicle-admin-service\\target\\vehicle-admin-service.jar");


        coreService.analyzeJarFile(jarFile,"BOOT-INF/classes/com/smart","20260106","7328337","release");
    }

}
