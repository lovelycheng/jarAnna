package com.example.jaranalyzer.packager;

import com.example.jaranalyzer.utils.CommonUtils;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 代码打包器
 * 负责将项目代码打包成JAR文件
 * 
 * 支持两种项目类型：
 * 1. Maven项目：通过pom.xml管理依赖和构建
 * 2. Gradle项目：通过build.gradle管理依赖和构建
 * 
 * 核心功能：
 * 1. 检测项目类型
 * 2. 执行打包命令（Maven或Gradle）
 * 3. 查找生成的JAR文件
 */
@Slf4j
@Component
public class CodePackager {

    public enum ProjectType {
        MAVEN, GRADLE, UNKNOWN
    }

    /**
     * 检测项目类型
     * @param projectDirectory 项目目录
     * @return 项目类型
     */
    public ProjectType detectProjectType(File projectDirectory) {
        if (projectDirectory == null || !projectDirectory.exists()) {
            return ProjectType.UNKNOWN;
        }

        // 检查是否有pom.xml文件（Maven项目）
        File pomXml = new File(projectDirectory, "pom.xml");
        if (pomXml.exists()) {
            return ProjectType.MAVEN;
        }

        // 检查是否有build.gradle文件（Gradle项目）
        File buildGradle = new File(projectDirectory, "build.gradle");
        File buildGradleKts = new File(projectDirectory, "build.gradle.kts");
        if (buildGradle.exists() || buildGradleKts.exists()) {
            return ProjectType.GRADLE;
        }

        return ProjectType.UNKNOWN;
    }

    /**
     * 打包Maven项目
     * @param projectDirectory 项目目录
     * @param skipTests 是否跳过测试
     * @return 生成的jar包列表
     */
    public List<File> packageMavenProject(File projectDirectory, boolean skipTests) throws IOException, InterruptedException {
        // 构建Maven打包命令
        StringBuilder mvnCommand = new StringBuilder("set JAVA_HOME=C:\\Program Files\\Java\\jdk1.8.0_191&D:\\apache-maven-3.9.4-bin\\apache-maven-3.9.4\\bin\\mvn clean package");
        if (skipTests) {
            mvnCommand.append(" -DskipTests");
        }

        // 执行Maven打包命令
        log.info("Maven打包命令：{}", mvnCommand);
        Process process = CommonUtils.executeCommand(mvnCommand.toString(), projectDirectory);
        int exitCode = process.waitFor();

        if (exitCode != 0) {
            throw new RuntimeException("Maven打包失败，退出码: " + exitCode);
        }

        // 查找生成的jar包
        return findJarFiles(projectDirectory);
    }

    /**
     * 打包Gradle项目
     * @param projectDirectory 项目目录
     * @param skipTests 是否跳过测试
     * @return 生成的jar包列表
     */
    public List<File> packageGradleProject(File projectDirectory, boolean skipTests) throws IOException, InterruptedException {
        // 构建Gradle打包命令
        StringBuilder gradleCommand = new StringBuilder("./gradlew clean build");
        if (skipTests) {
            gradleCommand.append(" -x test");
        }

        // 执行Gradle打包命令
        Process process = CommonUtils.executeCommand(gradleCommand.toString(), projectDirectory);
        int exitCode = process.waitFor();

        if (exitCode != 0) {
            throw new RuntimeException("Gradle打包失败，退出码: " + exitCode);
        }

        // 查找生成的jar包
        return findJarFiles(projectDirectory);
    }

    /**
     * 自动打包项目（根据项目类型）
     * @param projectDirectory 项目目录
     * @param skipTests 是否跳过测试
     * @return 生成的jar包列表
     */
    public List<File> packageProject(File projectDirectory, boolean skipTests) throws IOException, InterruptedException {
        ProjectType projectType = detectProjectType(projectDirectory);

        switch (projectType) {
            case MAVEN:
                return packageMavenProject(projectDirectory, skipTests);
            case GRADLE:
                return packageGradleProject(projectDirectory, skipTests);
            default:
                throw new RuntimeException("不支持的项目类型，无法打包");
        }
    }

    /**
     * 查找项目中的jar包文件
     * @param projectDirectory 项目目录
     * @return jar包文件列表
     */
    private List<File> findJarFiles(File projectDirectory) throws IOException {
        List<File> jarFiles = new ArrayList<>();

        // 查找target目录（Maven项目）
        File targetDir = new File(projectDirectory, "target");
        if (targetDir.exists() && targetDir.isDirectory()) {
            jarFiles.addAll(findJarFilesInDirectory(targetDir));
        }

        // 查找build/libs目录（Gradle项目）
        File buildLibsDir = new File(projectDirectory, "build/libs");
        if (buildLibsDir.exists() && buildLibsDir.isDirectory()) {
            jarFiles.addAll(findJarFilesInDirectory(buildLibsDir));
        }

        // 递归查找所有子目录中的jar包（处理多模块项目）
        try (Stream<Path> paths = Files.walk(Paths.get(projectDirectory.getAbsolutePath()))) {
            List<File> allJarFiles = paths
                    .filter(Files::isRegularFile)
                    .map(Path::toFile)
                    .filter(file -> file.getName().endsWith(".jar"))
                    .collect(Collectors.toList());

            // 去重并添加到结果列表
            for (File jarFile : allJarFiles) {
                if (!jarFiles.contains(jarFile)) {
                    jarFiles.add(jarFile);
                }
            }
        }

        return jarFiles;
    }

    /**
     * 在指定目录中查找jar包文件
     * @param directory 目录
     * @return jar包文件列表
     */
    private List<File> findJarFilesInDirectory(File directory) {
        List<File> jarFiles = new ArrayList<>();

        File[] files = directory.listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.isFile() && file.getName().endsWith(".jar") && !file.getName().contains("-sources.jar") && !file.getName().contains("-javadoc.jar")) {
                    jarFiles.add(file);
                }
            }
        }

        return jarFiles;
    }
}