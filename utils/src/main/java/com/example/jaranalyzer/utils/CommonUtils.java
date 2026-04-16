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
        
        // 处理包含环境变量设置的命令（如 "set JAVA_HOME=...&mvn ..."）
        if (command.contains("&") && command.toLowerCase().contains("set ")) {
            // 将命令分割为环境变量设置和实际命令
            String[] parts = command.split("&", 2);
            if (parts.length == 2) {
                // 解析环境变量设置
                String envPart = parts[0].trim();
                String actualCommand = parts[1].trim();
                
                // 处理多个环境变量设置
                String[] envVars = envPart.split("&");
                for (String envVar : envVars) {
                    if (envVar.trim().toLowerCase().startsWith("set ")) {
                        String[] keyValue = envVar.trim().substring(4).split("=", 2);
                        if (keyValue.length == 2) {
                            processBuilder.environment().put(keyValue[0].trim(), keyValue[1].trim());
                        }
                    }
                }
                
                // 执行实际命令
                processBuilder.command("cmd.exe", "/c", actualCommand);
            } else {
                processBuilder.command("cmd.exe", "/c", command);
            }
        } else {
            processBuilder.command("cmd.exe", "/c", command);
        }
        
        if (workingDirectory != null) {
            processBuilder.directory(workingDirectory);
        }
        processBuilder.redirectErrorStream(true);
        
        Process process = processBuilder.start();
        
        // 读取输出流，防止进程因缓冲区满而阻塞
        Thread outputReader = new Thread(() -> {
            try (java.io.BufferedReader reader = new java.io.BufferedReader(
                    new java.io.InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    // 可以选择打印输出，或者记录到日志
                    System.out.println(line);
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        });
        outputReader.start();
        
        return process;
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