package com.example.jaranalyzer.parser;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.util.*;
import java.util.jar.*;
import org.springframework.stereotype.Component;

/**
 * JAR文件解析器
 * 负责解析JAR文件，提取其中的class文件字节码
 * 
 * JAR（Java Archive）文件是ZIP格式的压缩包，包含Java类文件、资源文件等
 * 使用java.util.jar包来读取JAR文件内容
 * 
 * 核心功能：
 * 1. 列出JAR中特定目录下的所有class文件
 * 2. 提取class文件的字节码内容
 * 3. 解析时保留类名信息用于后续过滤和处理
 */
@Component
public class JarParser {

    private static final Logger log = LoggerFactory.getLogger(JarParser.class);

    /**
     * 解析JAR文件，提取目标目录下所有class文件的字节码
     * @param jarPath JAR文件路径
     * @param targetDirectory 目标目录，如"BOOT-INF/classes/com/smart"
     * @return class文件的字节码列表
     * @throws IOException IO异常
     */
    public List<byte[]> parseJarFile(String jarPath, String targetDirectory) throws IOException {
        List<byte[]> classFiles = new ArrayList<>();
        
        try (JarFile jarFile = new JarFile(jarPath)) {
            Enumeration<JarEntry> entries = jarFile.entries();
            
            while (entries.hasMoreElements()) {
                JarEntry entry = entries.nextElement();
                String entryName = entry.getName();
                
                // 检查是否是目标目录下的class文件
                if (entryName.startsWith(targetDirectory) && entryName.endsWith(".class") && !entry.isDirectory()) {
                    try (InputStream inputStream = jarFile.getInputStream(entry);
                         ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
                        byte[] buffer = new byte[1024];
                        int bytesRead;
                        while ((bytesRead = inputStream.read(buffer)) != -1) {
                            outputStream.write(buffer, 0, bytesRead);
                        }
                        byte[] classBytes = outputStream.toByteArray();
                        classFiles.add(classBytes);
                    }
                }
            }
        }
        
        return classFiles;
    }

    /**
     * 列出JAR文件中目标目录下所有class文件的名称
     * @param jarPath JAR文件路径
     * @param targetDirectory 目标目录
     * @return class文件的名称列表（包含完整路径）
     * @throws IOException IO异常
     */
    public List<String> listClassFiles(String jarPath, String targetDirectory) throws IOException {
        List<String> classFileNames = new ArrayList<>();
        
        try (JarFile jarFile = new JarFile(jarPath)) {
            Enumeration<JarEntry> entries = jarFile.entries();
            
            while (entries.hasMoreElements()) {
                JarEntry entry = entries.nextElement();
                String entryName = entry.getName();
                
                // 检查是否是目标目录下的class文件
                if (entryName.startsWith(targetDirectory) && entryName.endsWith(".class") && !entry.isDirectory()) {
                    classFileNames.add(entryName);
                }
            }
        }
        
        return classFileNames;
    }

    /**
     * 解析JAR文件，返回类名到字节码的映射
     * 与parseJarFile不同，这个方法会保留类名信息并转换为Java包名格式
     * 
     * @param jarPath JAR文件路径
     * @param targetDirectory 目标目录，如"BOOT-INF/classes"
     * @return Map，key为完整类名（如com.example.Test），value为字节码数组
     * @throws IOException IO异常
     */
    public Map<String, byte[]> parseJarFileWithNames(String jarPath, String targetDirectory) throws IOException {
        Map<String, byte[]> classFiles = new HashMap<>();
        
        try (JarFile jarFile = new JarFile(jarPath)) {
            Enumeration<JarEntry> entries = jarFile.entries();
            
            while (entries.hasMoreElements()) {
                JarEntry entry = entries.nextElement();
                String entryName = entry.getName();
                log.info("entryName = {}" , entryName);
                // 检查是否是目标目录下的class文件
                if (entryName.startsWith(targetDirectory) && entryName.endsWith(".class") && !entry.isDirectory()) {
                    try (InputStream inputStream = jarFile.getInputStream(entry);
                         ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
                        byte[] buffer = new byte[1024];
                        int bytesRead;
                        while ((bytesRead = inputStream.read(buffer)) != -1) {
                            outputStream.write(buffer, 0, bytesRead);
                        }
                        byte[] classBytes = outputStream.toByteArray();
                        // 获取类名（去除.class后缀和目录）
                        String className = entryName.substring("BOOT-INF/classes/".length());
                        className = className.substring(0, className.length() - 6).replace('/', '.');
                        classFiles.put(className, classBytes);
                    }
                }
            }
        }
        
        return classFiles;
    }
}