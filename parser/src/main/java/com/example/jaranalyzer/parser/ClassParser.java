package com.example.jaranalyzer.parser;

import com.example.jaranalyzer.model.ClassInfo;
import com.example.jaranalyzer.model.MethodCall;
import com.example.jaranalyzer.model.MethodInfo;
import com.example.jaranalyzer.model.enums.ServiceType;
import com.google.gson.Gson;
import org.objectweb.asm.*;
import org.springframework.stereotype.Component;
import org.springframework.util.DigestUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 类文件解析器
 * 使用ASM（Abstract Syntax Machine）框架解析Java字节码文件
 * 
 * ASM是一个Java字节码操作和分析框架，可以用来修改已有类或生成新类
 * 通过ClassReader读取字节码，然后使用ClassVisitor访问者模式逐个解析类结构
 * 
 * 核心功能：
 * 1. 解析类信息（类名、包名、修饰符、接口、父类等）
 * 2. 解析方法信息（方法名、参数、返回类型、修饰符等）
 * 3. 解析方法调用关系（通过MethodVisitor分析字节码指令）
 * 4. 解析类注解信息（识别Controller、Facade等服务类型）
 */
@Component
public class ClassParser {

    public static final List<String> IGNORE_NAME = Arrays.asList("<init>", "<clinit>");

    /**
     * 解析类信息
     * @param classBytes 类的字节码数组
     * @return 解析后的ClassInfo对象
     */
    public ClassInfo parseClass(byte[] classBytes) {
        ClassReader classReader = new ClassReader(classBytes);
        ClassInfoCollector classInfoCollector = new ClassInfoCollector();

        classReader.accept(classInfoCollector, 0);

        return classInfoCollector.getClassInfo();
    }

    /**
     * 解析方法信息
     * @param classBytes 类的字节码数组
     * @return 方法信息列表
     */
    public List<MethodInfo> parseMethods(byte[] classBytes) {
        ClassReader classReader = new ClassReader(classBytes);
        MethodInfoCollector methodInfoCollector = new MethodInfoCollector();

        classReader.accept(methodInfoCollector, 0);

        return methodInfoCollector.getMethodInfos();
    }

    /**
     * 解析方法调用关系（不带包名过滤）
     * @param classBytes 类的字节码数组
     * @param jarId JAR包ID
     * @param version 版本号
     * @return 方法调用关系列表
     */
    public List<MethodCall> parseMethodCalls(byte[] classBytes, String jarId, String version) {
        return parseMethodCalls(classBytes, jarId, version, null);
    }

    /**
     * 解析方法调用关系（带包名过滤）
     * 通过ASM的MethodVisitor访问方法体中的字节码指令，捕获所有方法调用
     * @param classBytes 类的字节码数组
     * @param jarId JAR包ID
     * @param version 版本号
     * @param packagePrefix 包名前缀过滤，只记录符合前缀的方法调用
     * @return 方法调用关系列表
     */
    public List<MethodCall> parseMethodCalls(byte[] classBytes, String jarId, String version, String packagePrefix) {
        ClassReader classReader = new ClassReader(classBytes);
        MethodCallCollector methodCallCollector = new MethodCallCollector(jarId, version, packagePrefix);

        classReader.accept(methodCallCollector, 0);

        return methodCallCollector.getMethodCalls();
    }

    /**
     * 类信息收集器
     * 继承ClassVisitor，使用访问者模式收集类级别的信息
     */
    private static class ClassInfoCollector extends ClassVisitor {
        private ClassInfo classInfo = new ClassInfo();
        private List<String> annotations = new ArrayList<>();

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

        @Override
        public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
            // 解析类上的注解
            // descriptor格式如: "Lorg/springframework/web/bind/annotation/RestController;"
            String annotationName = descriptor.replace('/', '.');
            if (annotationName.startsWith("L") && annotationName.endsWith(";")) {
                annotationName = annotationName.substring(1, annotationName.length() - 1);
            }
            annotations.add(annotationName);
            return null;
        }

        public ClassInfo getClassInfo() {
            // 设置注解列表
            Gson gson = new Gson();
            classInfo.setAnnotations(gson.toJson(annotations));
            
            // 根据注解判断服务类型
            ServiceType serviceType = ServiceType.fromAnnotations(annotations);
            classInfo.setServiceType(serviceType.getCode());
            
            return classInfo;
        }

    }


    /**
     * 方法信息收集器
     * 继承ClassVisitor，通过visitMethod方法收集每个方法的详细信息
     */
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

    /**
     * 方法调用关系收集器
     * 继承ClassVisitor，内部类MethodVisitor用于收集方法体内的字节码指令
     * 通过visitMethodInsn捕获所有方法调用指令（INVOKEVIRTUAL、INVOKESTATIC等）
     */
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
