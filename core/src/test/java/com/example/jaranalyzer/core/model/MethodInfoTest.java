package com.example.jaranalyzer.core.model;

import com.example.jaranalyzer.model.MethodInfo;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class MethodInfoTest {

    @Test
    public void testMethodInfoCreation() {
        // 创建测试数据
        String methodId = "test-method-id";
        String methodName = "testMethod";
        String signature = "(Ljava/lang/String;I)V";
        String returnType = "void";
        String[] parameterTypes = new String[]{"java.lang.String", "int"};
        String classId = "test-class-id";
        String fullClassName = "com.example.test.TestClass";
        String accessModifier = "public";
        boolean isStatic = false;
        boolean isAbstract = false;
        boolean isFinal = false;
        boolean isNative = false;
        boolean isSynchronized = false;
        String version = "1.0.0";

        // 创建MethodInfo对象
        MethodInfo methodInfo = new MethodInfo(methodId, methodName, signature, returnType, parameterTypes, classId, fullClassName);
        methodInfo.setAccessModifier(accessModifier);
        methodInfo.setStatic(isStatic);
        methodInfo.setAbstract(isAbstract);
        methodInfo.setFinal(isFinal);
        methodInfo.setNative(isNative);
        methodInfo.setSynchronized(isSynchronized);
        methodInfo.setVersion(version);

        // 验证属性设置正确
        assertEquals(methodId, methodInfo.getMethodId());
        assertEquals(methodName, methodInfo.getMethodName());
        assertEquals(signature, methodInfo.getSignature());
        assertEquals(returnType, methodInfo.getReturnType());
        assertEquals(parameterTypes, methodInfo.getParameterTypes());
        assertEquals(classId, methodInfo.getClassId());
        assertEquals(fullClassName, methodInfo.getFullClassName());
        assertEquals(accessModifier, methodInfo.getAccessModifier());
        assertEquals(isStatic, methodInfo.isStatic());
        assertEquals(isAbstract, methodInfo.isAbstract());
        assertEquals(isFinal, methodInfo.isFinal());
        assertEquals(isNative, methodInfo.isNative());
        assertEquals(isSynchronized, methodInfo.isSynchronized());
        assertEquals(version, methodInfo.getVersion());
    }

    @Test
    public void testMethodInfoDefaultValues() {
        // 创建只有必要参数的MethodInfo对象
        String methodId = "test-method-id";
        String methodName = "testMethod";
        String signature = "(Ljava/lang/String;I)V";
        String returnType = "void";
        String[] parameterTypes = new String[0];
        String classId = "test-class-id";
        String fullClassName = "com.example.test.TestClass";

        MethodInfo methodInfo = new MethodInfo(methodId, methodName, signature, returnType, parameterTypes, classId, fullClassName);

        // 验证默认值
        assertNull(methodInfo.getAccessModifier());
        assertFalse(methodInfo.isStatic());
        assertFalse(methodInfo.isAbstract());
        assertFalse(methodInfo.isFinal());
        assertFalse(methodInfo.isNative());
        assertFalse(methodInfo.isSynchronized());
        assertNull(methodInfo.getVersion());
    }

    @Test
    public void testMethodInfoSettersAndGetters() {
        // 创建MethodInfo对象
        MethodInfo methodInfo = new MethodInfo();

        // 设置属性
        String methodId = "test-method-id";
        String methodName = "testMethod";
        String signature = "(Ljava/lang/String;I)V";
        String returnType = "void";
        String[] parameterTypes = new String[]{"java.lang.String", "int"};
        String classId = "test-class-id";
        String fullClassName = "com.example.test.TestClass";
        String accessModifier = "private";
        boolean isStatic = true;
        boolean isAbstract = true;
        boolean isFinal = true;
        boolean isNative = true;
        boolean isSynchronized = true;
        String version = "1.0.0";

        methodInfo.setMethodId(methodId);
        methodInfo.setMethodName(methodName);
        methodInfo.setSignature(signature);
        methodInfo.setReturnType(returnType);
        methodInfo.setParameterTypes(parameterTypes);
        methodInfo.setClassId(classId);
        methodInfo.setFullClassName(fullClassName);
        methodInfo.setAccessModifier(accessModifier);
        methodInfo.setStatic(isStatic);
        methodInfo.setAbstract(isAbstract);
        methodInfo.setFinal(isFinal);
        methodInfo.setNative(isNative);
        methodInfo.setSynchronized(isSynchronized);
        methodInfo.setVersion(version);

        // 验证属性设置正确
        assertEquals(methodId, methodInfo.getMethodId());
        assertEquals(methodName, methodInfo.getMethodName());
        assertEquals(signature, methodInfo.getSignature());
        assertEquals(returnType, methodInfo.getReturnType());
        assertEquals(parameterTypes, methodInfo.getParameterTypes());
        assertEquals(classId, methodInfo.getClassId());
        assertEquals(fullClassName, methodInfo.getFullClassName());
        assertEquals(accessModifier, methodInfo.getAccessModifier());
        assertEquals(isStatic, methodInfo.isStatic());
        assertEquals(isAbstract, methodInfo.isAbstract());
        assertEquals(isFinal, methodInfo.isFinal());
        assertEquals(isNative, methodInfo.isNative());
        assertEquals(isSynchronized, methodInfo.isSynchronized());
        assertEquals(version, methodInfo.getVersion());
    }

    @Test
    public void testEmptyParameterTypes() {
        // 创建没有参数的MethodInfo对象
        String methodId = "test-method-id";
        String methodName = "testMethod";
        String signature = "()V";
        String returnType = "void";
        String[] parameterTypes = new String[0];
        String classId = "test-class-id";
        String fullClassName = "com.example.test.TestClass";

        MethodInfo methodInfo = new MethodInfo(methodId, methodName, signature, returnType, parameterTypes, classId, fullClassName);

        // 验证参数类型为空数组
        assertNotNull(methodInfo.getParameterTypes());
        assertEquals(0, methodInfo.getParameterTypes().length);
    }
}
