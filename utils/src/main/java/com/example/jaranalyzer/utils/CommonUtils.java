package com.example.jaranalyzer.utils;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

public class CommonUtils {

    // 生成UUID作为唯一标识符
    public static String generateUUID() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    // 创建临时目录
    public static File createTempDirectory(String prefix) throws IOException {
        Path tempDir = Files.createTempDirectory(prefix);
        return tempDir.toFile();
    }

    // 删除目录（递归删除所有文件和子目录）
    public static boolean deleteDirectory(File directory) {
        if (directory == null || !directory.exists()) {
            return false;
        }

        File[] files = directory.listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.isDirectory()) {
                    deleteDirectory(file);
                } else {
                    file.delete();
                }
            }
        }

        return directory.delete();
    }

    // 获取文件扩展名
    public static String getFileExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return "";
        }
        return fileName.substring(fileName.lastIndexOf(".") + 1);
    }

    // 获取文件名（不包含扩展名）
    public static String getFileNameWithoutExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return fileName;
        }
        return fileName.substring(0, fileName.lastIndexOf("."));
    }

    // 检查文件是否存在
    public static boolean fileExists(String filePath) {
        if (filePath == null) {
            return false;
        }
        return Files.exists(Paths.get(filePath));
    }

    // 创建目录（如果不存在）
    public static boolean createDirectory(String directoryPath) throws IOException {
        if (directoryPath == null) {
            return false;
        }
        Path path = Paths.get(directoryPath);
        if (!Files.exists(path)) {
            Files.createDirectories(path);
            return true;
        }
        return path.toFile().isDirectory();
    }

    // 执行系统命令
    public static Process executeCommand(String command, File workingDirectory) throws IOException, InterruptedException {
        ProcessBuilder processBuilder = new ProcessBuilder();
        processBuilder.command("cmd.exe", "/c", command);
        if (workingDirectory != null) {
            processBuilder.directory(workingDirectory);
        }
        processBuilder.redirectErrorStream(true);
        return processBuilder.start();
    }

    // 获取文件大小（字节）
    public static long getFileSize(String filePath) throws IOException {
        Path path = Paths.get(filePath);
        if (Files.exists(path) && Files.isRegularFile(path)) {
            return Files.size(path);
        }
        return -1;
    }
}