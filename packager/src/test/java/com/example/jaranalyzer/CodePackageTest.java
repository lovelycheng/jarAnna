package com.example.jaranalyzer;

import com.example.jaranalyzer.packager.CodePackager;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.File;
import java.io.IOException;
import java.util.List;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        classes = MainClassApplication.class)
public class CodePackageTest {

    CodePackager codePackager = new CodePackager();

    @Test
    public void mvnCleanInstall() throws IOException, InterruptedException {
        List<File> jarFiles = codePackager.packageMavenProject(new File("C:\\Users\\e-tong.cheng\\AppData\\Local\\Temp\\TestGitRepository9369347204236311367\\"),true);
    }

}
