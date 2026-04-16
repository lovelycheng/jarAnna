package com.example.jaranalyzer.parser;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.util.*;
import java.util.jar.*;
import org.springframework.stereotype.Component;

@Component
public class JarParser {

    private static final Logger log = LoggerFactory.getLogger(JarParser.class);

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
                        String className = entryName.substring(0, entryName.length() - 6).replace('/', '.');
                        classFiles.put(className, classBytes);
                    }
                }
            }
        }
        
        return classFiles;
    }
}