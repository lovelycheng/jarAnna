package com.example.jaranalyzer.parser;

import cn.hutool.core.io.IoUtil;
import com.example.jaranalyzer.model.ClassInfo;
import com.example.jaranalyzer.model.enums.ServiceType;
import com.google.gson.Gson;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * ClassParser注解解析功能测试
 */
//@SpringBootTest
public class ClassParserAnnotationTest {

    private ClassParser classParser = new ClassParser();
    private Gson gson = new Gson();

    @Test
    public void testRestControllerAnnotation() throws IOException {
        // 测试@RestController注解识别
        byte[] classBytes = loadTestClass("test/TestRestController.class");
        ClassInfo classInfo = classParser.parseClass(classBytes);
        
        assertNotNull(classInfo);
        assertEquals(ServiceType.CONTROLLER.getCode(), classInfo.getServiceType());
        
        List<String> annotations = gson.fromJson(classInfo.getAnnotations(), List.class);
        assertTrue(annotations.contains("org.springframework.web.bind.annotation.RestController"));
    }

    @Test
    public void testServiceAnnotation() throws IOException {
        // 测试@Service注解识别
        byte[] classBytes = loadTestClass("test/TestService.class");
        ClassInfo classInfo = classParser.parseClass(classBytes);
        
        assertNotNull(classInfo);
        assertEquals(ServiceType.FACADE.getCode(), classInfo.getServiceType());
        
        List<String> annotations = gson.fromJson(classInfo.getAnnotations(), List.class);
        assertTrue(annotations.contains("org.springframework.stereotype.Service"));
    }

    @Test
    public void testRepositoryAnnotation() throws IOException {
        // 测试@Repository注解识别
        byte[] classBytes = loadTestClass("test/TestRepository.class");
        ClassInfo classInfo = classParser.parseClass(classBytes);
        
        assertNotNull(classInfo);
        assertEquals(ServiceType.REPOSITORY.getCode(), classInfo.getServiceType());
        
        List<String> annotations = gson.fromJson(classInfo.getAnnotations(), List.class);
        assertTrue(annotations.contains("org.springframework.stereotype.Repository"));
    }

    @Test
    public void testComponentAnnotation() throws IOException {
        // 测试@Component注解识别
        byte[] classBytes = loadTestClass("test/TestComponent.class");
        ClassInfo classInfo = classParser.parseClass(classBytes);
        
        assertNotNull(classInfo);
        assertEquals(ServiceType.COMPONENT.getCode(), classInfo.getServiceType());
        
        List<String> annotations = gson.fromJson(classInfo.getAnnotations(), List.class);
        assertTrue(annotations.contains("org.springframework.stereotype.Component"));
    }

    @Test
    public void testMultipleAnnotations() throws IOException {
        // 测试多个注解的情况（优先级测试）
        byte[] classBytes = loadTestClass("test/TestMultipleAnnotations.class");
        ClassInfo classInfo = classParser.parseClass(classBytes);
        
        assertNotNull(classInfo);
        // Controller优先级高于Service
        assertEquals(ServiceType.CONTROLLER.getCode(), classInfo.getServiceType());
        
        List<String> annotations = gson.fromJson(classInfo.getAnnotations(), List.class);
        assertTrue(annotations.contains("org.springframework.web.bind.annotation.RestController"));
        assertTrue(annotations.contains("org.springframework.stereotype.Service"));
    }

    @Test
    public void testNoAnnotations() throws IOException {
        // 测试没有注解的类
        byte[] classBytes = loadTestClass("test/TestNoAnnotations.class");
        ClassInfo classInfo = classParser.parseClass(classBytes);
        
        assertNotNull(classInfo);
        assertEquals(ServiceType.OTHER.getCode(), classInfo.getServiceType());
        
        List<String> annotations = gson.fromJson(classInfo.getAnnotations(), List.class);
        assertTrue(annotations.isEmpty());
    }

    @Test
    public void testServiceTypeFromAnnotations() {
        // 测试ServiceType枚举的fromAnnotations方法
        List<String> controllerAnnotations = Arrays.asList(
            "org.springframework.web.bind.annotation.RestController"
        );
        assertEquals(ServiceType.CONTROLLER, ServiceType.fromAnnotations(controllerAnnotations));
        
        List<String> serviceAnnotations = Arrays.asList(
            "org.springframework.stereotype.Service"
        );
        assertEquals(ServiceType.FACADE, ServiceType.fromAnnotations(serviceAnnotations));
        
        List<String> mixedAnnotations = Arrays.asList(
            "org.springframework.stereotype.Service",
            "org.springframework.web.bind.annotation.RestController"
        );
        // Controller优先级更高
        assertEquals(ServiceType.CONTROLLER, ServiceType.fromAnnotations(mixedAnnotations));
        
        List<String> emptyAnnotations = Arrays.asList();
        assertEquals(ServiceType.UNKNOWN, ServiceType.fromAnnotations(emptyAnnotations));
    }

    /**
     * 加载测试类字节码
     * 注意：这个方法需要实际的测试类文件，这里只是示例
     */
    private byte[] loadTestClass(String className) throws IOException {
        // 在实际测试中，需要准备测试用的class文件
        // 这里返回null，实际使用时需要实现
        InputStream inputStream = getClass().getClassLoader().getResourceAsStream(className);
        if (inputStream == null) {
            throw new IOException("Test class not found: " + className);
        }
        return IoUtil.readBytes(inputStream);
    }
}
