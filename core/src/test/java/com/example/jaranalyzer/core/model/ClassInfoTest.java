package com.example.jaranalyzer.core.model;

import com.example.jaranalyzer.model.ClassInfo;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class ClassInfoTest {

    @Test
    public void testClassInfoCreation() {
        // 创建测试数据
        String classId = "test-class-id";
        String className = "TestClass";
        String packageName = "com.example.test";
        String fullClassName = "com.example.test.TestClass";
        String jarId = "test-jar-id";
        String superClassName = "java.lang.Object";
        boolean isInterface = false;
        boolean isAbstract = false;
        boolean isEnum = false;
        String version = "1.0.0";

        // 创建ClassInfo对象
        ClassInfo classInfo = new ClassInfo(classId, className, packageName, fullClassName, jarId, superClassName);
        classInfo.setInterface(isInterface);
        classInfo.setAbstract(isAbstract);
        classInfo.setEnum(isEnum);
        classInfo.setVersion(version);

        // 验证属性设置正确
        assertEquals(classId, classInfo.getClassId());
        assertEquals(className, classInfo.getClassName());
        assertEquals(packageName, classInfo.getPackageName());
        assertEquals(fullClassName, classInfo.getFullClassName());
        assertEquals(jarId, classInfo.getJarId());
        assertEquals(superClassName, classInfo.getSuperClassName());
        assertEquals(isInterface, classInfo.isInterface());
        assertEquals(isAbstract, classInfo.isAbstract());
        assertEquals(isEnum, classInfo.isEnum());
        assertEquals(version, classInfo.getVersion());
    }

    @Test
    public void testClassInfoDefaultValues() {
        // 创建只有必要参数的ClassInfo对象
        String classId = "test-class-id";
        String className = "TestClass";
        String packageName = "com.example.test";
        String fullClassName = "com.example.test.TestClass";
        String jarId = "test-jar-id";
        String superClassName = "java.lang.Object";

        ClassInfo classInfo = new ClassInfo(classId, className, packageName, fullClassName, jarId, superClassName);

        // 验证默认值
        assertFalse(classInfo.isInterface());
        assertFalse(classInfo.isAbstract());
        assertFalse(classInfo.isEnum());
        assertNull(classInfo.getVersion());
    }

    @Test
    public void testClassInfoSettersAndGetters() {
        // 创建ClassInfo对象
        ClassInfo classInfo = new ClassInfo();

        // 设置属性
        String classId = "test-class-id";
        String className = "TestClass";
        String packageName = "com.example.test";
        String fullClassName = "com.example.test.TestClass";
        String jarId = "test-jar-id";
        String superClassName = "java.lang.Object";
        boolean isInterface = true;
        boolean isAbstract = true;
        boolean isEnum = true;
        String version = "1.0.0";

        classInfo.setClassId(classId);
        classInfo.setClassName(className);
        classInfo.setPackageName(packageName);
        classInfo.setFullClassName(fullClassName);
        classInfo.setJarId(jarId);
        classInfo.setSuperClassName(superClassName);
        classInfo.setInterface(isInterface);
        classInfo.setAbstract(isAbstract);
        classInfo.setEnum(isEnum);
        classInfo.setVersion(version);

        // 验证属性设置正确
        assertEquals(classId, classInfo.getClassId());
        assertEquals(className, classInfo.getClassName());
        assertEquals(packageName, classInfo.getPackageName());
        assertEquals(fullClassName, classInfo.getFullClassName());
        assertEquals(jarId, classInfo.getJarId());
        assertEquals(superClassName, classInfo.getSuperClassName());
        assertEquals(isInterface, classInfo.isInterface());
        assertEquals(isAbstract, classInfo.isAbstract());
        assertEquals(isEnum, classInfo.isEnum());
        assertEquals(version, classInfo.getVersion());
    }
}
