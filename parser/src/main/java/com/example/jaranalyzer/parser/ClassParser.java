package com.example.jaranalyzer.parser;

import com.example.jaranalyzer.model.ClassInfo;
import com.example.jaranalyzer.model.MethodCall;
import com.example.jaranalyzer.model.MethodInfo;
import com.google.gson.Gson;
import org.objectweb.asm.*;
import org.springframework.stereotype.Component;
import org.springframework.util.DigestUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Component
public class ClassParser {

    public static final List<String> IGNORE_NAME = Arrays.asList("<init>", "<clinit>");


    public ClassInfo parseClass(byte[] classBytes) {
        ClassReader classReader = new ClassReader(classBytes);
        ClassInfoCollector classInfoCollector = new ClassInfoCollector();

        // 使用ASM的ClassReader来解析class文件
        classReader.accept(classInfoCollector, 0);

        return classInfoCollector.getClassInfo();
    }

    public List<MethodInfo> parseMethods(byte[] classBytes) {
        ClassReader classReader = new ClassReader(classBytes);
        MethodInfoCollector methodInfoCollector = new MethodInfoCollector();

        classReader.accept(methodInfoCollector, 0);

        return methodInfoCollector.getMethodInfos();
    }

    public List<MethodCall> parseMethodCalls(byte[] classBytes, String jarId, String version) {
        return parseMethodCalls(classBytes, jarId, version, null);
    }

    public List<MethodCall> parseMethodCalls(byte[] classBytes, String jarId, String version, String packagePrefix) {
        ClassReader classReader = new ClassReader(classBytes);
        MethodCallCollector methodCallCollector = new MethodCallCollector(jarId, version, packagePrefix);

        classReader.accept(methodCallCollector, 0);

        return methodCallCollector.getMethodCalls();
    }

    // 收集类信息的ClassVisitor
    private static class ClassInfoCollector extends ClassVisitor {
        private ClassInfo classInfo = new ClassInfo();

        public ClassInfoCollector() {
            super(Opcodes.ASM9);
        }

        @Override
        public void visit(int version, int access, String name, String signature, String superName, String[] interfaces) {
            // 解析类名和包名
            String fullClassName = name.replace('/', '.');
            int lastDotIndex = fullClassName.lastIndexOf('.');
            String packageName = lastDotIndex > 0 ? fullClassName.substring(0, lastDotIndex) : "";
            String className = lastDotIndex > 0 ? fullClassName.substring(lastDotIndex + 1) : fullClassName;

            classInfo.setFullClassName(fullClassName);
            classInfo.setPackageName(packageName);
            classInfo.setClassName(className);
            classInfo.setSuperClassName(superName != null ? superName.replace('/', '.') : null);

            if (interfaces != null) {
                for (int i = 0; i < interfaces.length; i++) {
                    interfaces[i] = interfaces[i].replace('/', '.');
                }
            }
            Gson gson = new Gson();
            classInfo.setInterfaces(gson.toJson(interfaces));

            // 设置类的修饰符
            classInfo.setInterface((access & Opcodes.ACC_INTERFACE) != 0);
            classInfo.setAbstract((access & Opcodes.ACC_ABSTRACT) != 0);
            classInfo.setEnum((access & Opcodes.ACC_ENUM) != 0);
        }

        public ClassInfo getClassInfo() {
            return classInfo;
        }
    }

    // 收集方法信息的ClassVisitor
    private static class MethodInfoCollector extends ClassVisitor {
        private List<MethodInfo> methodInfos = new ArrayList<>();
        private String fullClassName;

        public MethodInfoCollector() {
            super(Opcodes.ASM9);
        }

        @Override
        public void visit(int version, int access, String name, String signature, String superName, String[] interfaces) {
            this.fullClassName = name.replace('/', '.');
        }

        @Override
        public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
            if (IGNORE_NAME.contains(name)) {
                return null;
            }
            MethodInfo methodInfo = new MethodInfo();
            methodInfo.setMethodName(name);
            methodInfo.setSignature(descriptor);
            methodInfo.setFullClassName(fullClassName);
            methodInfo.setMethodId(DigestUtils.md5DigestAsHex(methodInfo.getSignature().getBytes()));

            // 解析访问修饰符
            if ((access & Opcodes.ACC_PUBLIC) != 0) {
                methodInfo.setAccessModifier("public");
            } else if ((access & Opcodes.ACC_PROTECTED) != 0) {
                methodInfo.setAccessModifier("protected");
            } else if ((access & Opcodes.ACC_PRIVATE) != 0) {
                methodInfo.setAccessModifier("private");
            } else {
                methodInfo.setAccessModifier("default");
            }

            // 解析方法属性
            methodInfo.setStatic((access & Opcodes.ACC_STATIC) != 0);
            methodInfo.setAbstract((access & Opcodes.ACC_ABSTRACT) != 0);
            methodInfo.setFinal((access & Opcodes.ACC_FINAL) != 0);
            methodInfo.setNative((access & Opcodes.ACC_NATIVE) != 0);
            methodInfo.setSynchronized((access & Opcodes.ACC_SYNCHRONIZED) != 0);

            // 解析返回类型和参数类型
            Type[] argumentTypes = Type.getArgumentTypes(descriptor);
            String[] parameterTypes = new String[argumentTypes.length];
            for (int i = 0; i < argumentTypes.length; i++) {
                parameterTypes[i] = argumentTypes[i].getClassName();
            }
            Gson gson = new Gson();
            methodInfo.setParameterTypes(gson.toJson(parameterTypes));

            Type returnType = Type.getReturnType(descriptor);
            methodInfo.setReturnType(returnType.getClassName());

            methodInfos.add(methodInfo);
            return null; // 不需要访问方法体
        }

        public List<MethodInfo> getMethodInfos() {
            return methodInfos;
        }
    }

    // 收集方法调用信息的ClassVisitor和MethodVisitor
    private static class MethodCallCollector extends ClassVisitor {
        private List<MethodCall> methodCalls = new ArrayList<>();
        private String currentClassName;
        private String currentMethodName;
        private String currentMethodSignature;
        private String jarId;
        private String version;
        private String packagePrefix;

        public MethodCallCollector(String jarId, String version, String packagePrefix) {
            super(Opcodes.ASM9);
            this.jarId = jarId;
            this.version = version;
            this.packagePrefix = packagePrefix;
        }

        @Override
        public void visit(int version, int access, String name, String signature, String superName, String[] interfaces) {
            this.currentClassName = name.replace('/', '.');
        }

        @Override
        public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
            this.currentMethodName = name;
            this.currentMethodSignature = descriptor;

            // 使用MethodVisitor来解析方法体中的指令
            return new MethodVisitor(Opcodes.ASM9) {
                @Override
                public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean isInterface) {
                    // 解析方法调用指令
                    String calleeClass = owner.replace('/', '.');
                    
                    // 包名过滤：如果设置了包名前缀，只记录被调用方法也在指定包下的调用
                    if (packagePrefix != null && !packagePrefix.isEmpty()) {
                        if (!calleeClass.startsWith(packagePrefix)) {
                            return;
                        }
                    }
                    
                    String callerMethod = currentClassName + "." + currentMethodName + currentMethodSignature;
                    String calleeMethod = calleeClass + "." + name + descriptor;

                    MethodCall methodCall = new MethodCall();
                    methodCall.setCallerFullMethod(callerMethod);
                    methodCall.setCalleeFullMethod(calleeMethod);
                    methodCall.setJarId(jarId);
                    methodCall.setVersion(version);

                    // 根据opcode确定调用类型
                    String callType;
                    if (opcode == Opcodes.INVOKEVIRTUAL) {
                        callType = "VIRTUAL";
                    } else if (opcode == Opcodes.INVOKESTATIC) {
                        callType = "STATIC";
                    } else if (opcode == Opcodes.INVOKESPECIAL) {
                        callType = "SPECIAL";
                    } else if (opcode == Opcodes.INVOKEINTERFACE) {
                        callType = "INTERFACE";
                    } else if (opcode == Opcodes.INVOKEDYNAMIC) {
                        callType = "DYNAMIC";
                    } else {
                        callType = "UNKNOWN";
                    }
                    methodCall.setCallType(callType);

                    methodCalls.add(methodCall);
                }
            };
        }

        public List<MethodCall> getMethodCalls() {
            return methodCalls;
        }
    }
}