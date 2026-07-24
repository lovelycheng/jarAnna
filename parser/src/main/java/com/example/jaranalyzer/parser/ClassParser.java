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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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
     * 同时通过返回MethodVisitor访问方法注解，用于识别HTTP/MQ入口
     */
    private static class MethodInfoCollector extends ClassVisitor {
        private List<MethodInfo> methodInfos = new ArrayList<>();
        private String fullClassName;
        private final Gson gson = new Gson();

        // 入口注解识别规则
        private static final List<String> HTTP_ANNOTATIONS = Arrays.asList(
                "org/springframework/web/bind/annotation/RequestMapping",
                "org/springframework/web/bind/annotation/GetMapping",
                "org/springframework/web/bind/annotation/PostMapping",
                "org/springframework/web/bind/annotation/PutMapping",
                "org/springframework/web/bind/annotation/DeleteMapping",
                "org/springframework/web/bind/annotation/PatchMapping"
        );
        private static final List<String> MQ_ANNOTATIONS = Arrays.asList(
                "org/springframework/amqp/rabbit/annotation/RabbitListener",
                "org/springframework/amqp/rabbit/annotation/RabbitHandler"
        );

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
            final MethodInfo methodInfo = new MethodInfo();
            methodInfo.setMethodName(name);
            methodInfo.setSignature(descriptor);
            methodInfo.setFullClassName(fullClassName);
            methodInfo.setMethodId(DigestUtils.md5DigestAsHex((fullClassName + "." + name + descriptor).getBytes()));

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
            methodInfo.setParameterTypes(gson.toJson(parameterTypes));

            Type returnType = Type.getReturnType(descriptor);
            methodInfo.setReturnType(returnType.getClassName());

            // 默认入口类型
            methodInfo.setEntryType("method");

            methodInfos.add(methodInfo);

            // 返回MethodVisitor以访问方法注解和方法体指令
            // 同时收集：1) 注解信息 2) 方法体指令（用于计算 method_body_hash）
            return new MethodVisitor(Opcodes.ASM9) {
                private final List<Map<String, Object>> annotations = new ArrayList<>();
                // 方法体指令累积器：记录所有影响方法行为的指令，用于计算 hash
                // 忽略调试信息（行号、局部变量名）和 frame（stack map）
                private final StringBuilder bodyInstructions = new StringBuilder();
                // Label 序号化：Label 对象的 toString 是内存地址，会变化，
                // 用递增序号代替，保证相同指令序列产生相同 hash
                private int labelCounter = 0;

                @Override
                public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
                    if (descriptor == null) {
                        return null;
                    }
                    // descriptor 形如 "Lorg/springframework/web/bind/annotation/GetMapping;"
                    String type = descriptor;
                    if (type.startsWith("L") && type.endsWith(";")) {
                        type = type.substring(1, type.length() - 1);
                    }
                    final String annotationType = type;

                    final Map<String, Object> annotationMap = new LinkedHashMap<>();
                    annotationMap.put("type", annotationType.replace('/', '.'));
                    annotations.add(annotationMap);

                    // 判断入口类型
                    if (HTTP_ANNOTATIONS.contains(annotationType)) {
                        methodInfo.setEntryType("http_entry");
                    } else if (MQ_ANNOTATIONS.contains(annotationType)) {
                        methodInfo.setEntryType("mq_entry");
                    }

                    return new AnnotationVisitor(Opcodes.ASM9) {
                        @Override
                        public void visit(String name, Object value) {
                            annotationMap.put(name, value);
                        }

                        @Override
                        public AnnotationVisitor visitArray(String name) {
                            // 处理数组类型属性（如 path、value、method 等）
                            final List<Object> arr = new ArrayList<>();
                            annotationMap.put(name, arr);
                            return new AnnotationVisitor(Opcodes.ASM9) {
                                @Override
                                public void visit(String name, Object value) {
                                    arr.add(value);
                                }
                            };
                        }

                        @Override
                        public AnnotationVisitor visitAnnotation(String name, String descriptor) {
                            final Map<String, Object> nested = new LinkedHashMap<>();
                            annotationMap.put(name, nested);
                            return new AnnotationVisitor(Opcodes.ASM9) {
                                @Override
                                public void visit(String name, Object value) {
                                    nested.put(name, value);
                                }
                            };
                        }
                    };
                }

                // ===== 方法体指令收集（用于计算 method_body_hash）=====
                // 收集所有影响方法行为的指令，忽略调试信息和 frame

                @Override
                public void visitCode() {
                    bodyInstructions.append("CODE;");
                }

                @Override
                public void visitInsn(int opcode) {
                    bodyInstructions.append("I:").append(opcode).append(';');
                }

                @Override
                public void visitIntInsn(int opcode, int operand) {
                    bodyInstructions.append("II:").append(opcode).append(',').append(operand).append(';');
                }

                @Override
                public void visitVarInsn(int opcode, int var) {
                    bodyInstructions.append("V:").append(opcode).append(',').append(var).append(';');
                }

                @Override
                public void visitTypeInsn(int opcode, String type) {
                    bodyInstructions.append("T:").append(opcode).append(',').append(type).append(';');
                }

                @Override
                public void visitFieldInsn(int opcode, String owner, String name, String descriptor) {
                    bodyInstructions.append("F:").append(opcode).append(',').append(owner).append(',')
                            .append(name).append(',').append(descriptor).append(';');
                }

                @Override
                public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean isInterface) {
                    bodyInstructions.append("M:").append(opcode).append(',').append(owner).append(',')
                            .append(name).append(',').append(descriptor).append(',').append(isInterface).append(';');
                }

                @Override
                public void visitInvokeDynamicInsn(String name, String descriptor, Handle handle, Object... bootstrapMethodArguments) {
                    bodyInstructions.append("D:").append(name).append(',').append(descriptor).append(';');
                }

                @Override
                public void visitJumpInsn(int opcode, Label label) {
                    // label 用序号代替，保证相同指令序列产生相同 hash
                    bodyInstructions.append("J:").append(opcode).append(',').append(labelCounter++).append(';');
                }

                @Override
                public void visitLdcInsn(Object value) {
                    bodyInstructions.append("L:").append(value).append(';');
                }

                @Override
                public void visitIincInsn(int var, int increment) {
                    bodyInstructions.append("INC:").append(var).append(',').append(increment).append(';');
                }

                @Override
                public void visitTableSwitchInsn(int min, int max, Label dflt, Label... labels) {
                    bodyInstructions.append("TS:").append(min).append(',').append(max).append(';');
                }

                @Override
                public void visitLookupSwitchInsn(Label dflt, int[] keys, Label[] labels) {
                    bodyInstructions.append("LS:").append(java.util.Arrays.toString(keys)).append(';');
                }

                @Override
                public void visitMultiANewArrayInsn(String descriptor, int dims) {
                    bodyInstructions.append("MA:").append(descriptor).append(',').append(dims).append(';');
                }

                @Override
                public void visitLabel(Label label) {
                    bodyInstructions.append("LBL:").append(labelCounter++).append(';');
                }

                // 忽略以下方法（调试信息或 frame，不影响方法行为）：
                // - visitLineNumber(int line, Label start)
                // - visitLocalVariable(String name, String descriptor, String signature, Label start, Label end, int index)
                // - visitLocalVariableAnnotation(...)
                // - visitFrame(int type, int numLocal, Object[] local, int numStack, Object[] stack)
                // - visitParameter(String name, int access)
                // - visitParameterAnnotation(int parameter, String descriptor, boolean visible)

                @Override
                public void visitEnd() {
                    if (!annotations.isEmpty()) {
                        methodInfo.setAnnotations(gson.toJson(annotations));
                    }
                    // 计算方法体指令的 md5
                    // 抽象方法和原生方法没有方法体，bodyInstructions 为空，hash 也设为 null
                    if (bodyInstructions.length() > 0) {
                        methodInfo.setMethodBodyHash(
                                DigestUtils.md5DigestAsHex(bodyInstructions.toString().getBytes()));
                    }
                }
            };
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
        // 类的继承信息（在 visit 时记录，在 visitEnd 时生成继承边）
        private String superName;
        private String[] interfaces;

        public MethodCallCollector(String jarId, String version, String packagePrefix) {
            super(Opcodes.ASM9);
            this.jarId = jarId;
            this.version = version;
            this.packagePrefix = packagePrefix;
        }

        @Override
        public void visit(int version, int access, String name, String signature, String superName, String[] interfaces) {
            this.currentClassName = name.replace('/', '.');
            this.superName = superName != null ? superName.replace('/', '.') : null;
            this.interfaces = interfaces;
            if (this.interfaces != null) {
                for (int i = 0; i < this.interfaces.length; i++) {
                    this.interfaces[i] = this.interfaces[i].replace('/', '.');
                }
            }
        }

        @Override
        public void visitEnd() {
            // 生成 INHERITS/IMPLEMENTS 边（类级别，caller=子类名, callee=父类名）
            // 这些边用于影响分析时追踪继承链：改父类方法 → 找到子类重写方法
            if (packagePrefix != null && !packagePrefix.isEmpty()) {
                if (!currentClassName.startsWith(packagePrefix)) {
                    return;
                }
            }

            // INHERITS 边：子类 → 父类
            // 排除 java.lang.Object（所有类都继承它，没有意义）
            if (superName != null && !superName.equals("java.lang.Object")) {
                MethodCall inheritEdge = new MethodCall();
                inheritEdge.setCallerFullMethod(currentClassName);
                inheritEdge.setCalleeFullMethod(superName);
                inheritEdge.setJarId(jarId);
                inheritEdge.setVersion(version);
                inheritEdge.setCallType("INHERITS");
                methodCalls.add(inheritEdge);
            }

            // IMPLEMENTS 边：实现类 → 接口
            if (interfaces != null) {
                for (String iface : interfaces) {
                    MethodCall implEdge = new MethodCall();
                    implEdge.setCallerFullMethod(currentClassName);
                    implEdge.setCalleeFullMethod(iface);
                    implEdge.setJarId(jarId);
                    implEdge.setVersion(version);
                    implEdge.setCallType("IMPLEMENTS");
                    methodCalls.add(implEdge);
                }
            }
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
