package com.example.jaranalyzer.core.model;

import com.example.jaranalyzer.model.MethodCall;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class MethodCallTest {

    @Test
    public void testMethodCallCreation() {
        // 创建测试数据
        String callId = "test-call-id";
        String callerMethodId = "caller-method-id";
        String callerFullMethod = "com.example.test.TestClass.callerMethod()V";
        String calleeMethodId = "callee-method-id";
        String calleeFullMethod = "com.example.test.TestClass.calleeMethod()V";
        String jarId = "test-jar-id";
        int callLineNumber = 42;
        String callType = "VIRTUAL";
        String version = "1.0.0";

        // 创建MethodCall对象
        MethodCall methodCall = new MethodCall(callId, callerMethodId, callerFullMethod, calleeMethodId, calleeFullMethod, jarId);
        methodCall.setCallLineNumber(callLineNumber);
        methodCall.setCallType(callType);
        methodCall.setVersion(version);

        // 验证属性设置正确
        assertEquals(callId, methodCall.getCallId());
        assertEquals(callerMethodId, methodCall.getCallerMethodId());
        assertEquals(callerFullMethod, methodCall.getCallerFullMethod());
        assertEquals(calleeMethodId, methodCall.getCalleeMethodId());
        assertEquals(calleeFullMethod, methodCall.getCalleeFullMethod());
        assertEquals(jarId, methodCall.getJarId());
        assertEquals(callLineNumber, methodCall.getCallLineNumber());
        assertEquals(callType, methodCall.getCallType());
        assertEquals(version, methodCall.getVersion());
    }

    @Test
    public void testMethodCallDefaultValues() {
        // 创建只有必要参数的MethodCall对象
        String callId = "test-call-id";
        String callerMethodId = "caller-method-id";
        String callerFullMethod = "com.example.test.TestClass.callerMethod()V";
        String calleeMethodId = "callee-method-id";
        String calleeFullMethod = "com.example.test.TestClass.calleeMethod()V";
        String jarId = "test-jar-id";

        MethodCall methodCall = new MethodCall(callId, callerMethodId, callerFullMethod, calleeMethodId, calleeFullMethod, jarId);

        // 验证默认值
        assertEquals(0, methodCall.getCallLineNumber());
        assertNull(methodCall.getCallType());
        assertNull(methodCall.getVersion());
    }

    @Test
    public void testMethodCallSettersAndGetters() {
        // 创建MethodCall对象
        MethodCall methodCall = new MethodCall();

        // 设置属性
        String callId = "test-call-id";
        String callerMethodId = "caller-method-id";
        String callerFullMethod = "com.example.test.TestClass.callerMethod()V";
        String calleeMethodId = "callee-method-id";
        String calleeFullMethod = "com.example.test.TestClass.calleeMethod()V";
        String jarId = "test-jar-id";
        int callLineNumber = 42;
        String callType = "STATIC";
        String version = "1.0.0";

        methodCall.setCallId(callId);
        methodCall.setCallerMethodId(callerMethodId);
        methodCall.setCallerFullMethod(callerFullMethod);
        methodCall.setCalleeMethodId(calleeMethodId);
        methodCall.setCalleeFullMethod(calleeFullMethod);
        methodCall.setJarId(jarId);
        methodCall.setCallLineNumber(callLineNumber);
        methodCall.setCallType(callType);
        methodCall.setVersion(version);

        // 验证属性设置正确
        assertEquals(callId, methodCall.getCallId());
        assertEquals(callerMethodId, methodCall.getCallerMethodId());
        assertEquals(callerFullMethod, methodCall.getCallerFullMethod());
        assertEquals(calleeMethodId, methodCall.getCalleeMethodId());
        assertEquals(calleeFullMethod, methodCall.getCalleeFullMethod());
        assertEquals(jarId, methodCall.getJarId());
        assertEquals(callLineNumber, methodCall.getCallLineNumber());
        assertEquals(callType, methodCall.getCallType());
        assertEquals(version, methodCall.getVersion());
    }

    @Test
    public void testMethodCallWithoutMethodIds() {
        // 创建没有方法ID的MethodCall对象（用于测试缓存机制）
        String callId = "test-call-id";
        String callerFullMethod = "com.example.test.TestClass.callerMethod()V";
        String calleeFullMethod = "com.example.test.TestClass.calleeMethod()V";
        String jarId = "test-jar-id";

        MethodCall methodCall = new MethodCall(callId, null, callerFullMethod, null, calleeFullMethod, jarId);

        // 验证属性设置正确
        assertEquals(callId, methodCall.getCallId());
        assertNull(methodCall.getCallerMethodId());
        assertEquals(callerFullMethod, methodCall.getCallerFullMethod());
        assertNull(methodCall.getCalleeMethodId());
        assertEquals(calleeFullMethod, methodCall.getCalleeFullMethod());
        assertEquals(jarId, methodCall.getJarId());
    }
}
