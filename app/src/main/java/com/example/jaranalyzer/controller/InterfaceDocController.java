package com.example.jaranalyzer.controller;

import com.example.jaranalyzer.database.mapper.MethodInfoMapper;
import com.example.jaranalyzer.database.mapper.MethodCallMapper;
import com.example.jaranalyzer.model.MethodInfo;
import com.example.jaranalyzer.model.MethodCall;
import com.example.jaranalyzer.model.dto.ApiResponse;
import com.example.jaranalyzer.model.dto.HttpInterfaceDTO;
import com.example.jaranalyzer.model.dto.CallChainDTO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

/**
 * HTTP/MQ 接口文档控制器
 * 提供接口列表查询、详情查看、调用链路展示等功能
 *
 * 入口识别基于方法注解（存储在 method_info.annotations 字段）：
 *  - HTTP 入口：@RequestMapping / @GetMapping / @PostMapping / @PutMapping / @DeleteMapping / @PatchMapping
 *  - MQ 入口：  @RabbitListener / @RabbitHandler
 */
@RestController
@RequestMapping("/api/interfaces")
@CrossOrigin(origins = "*")
public class InterfaceDocController {

    @Autowired
    private MethodInfoMapper methodInfoMapper;

    @Autowired
    private MethodCallMapper methodCallMapper;

    private final Gson gson = new Gson();

    /** HTTP 入口注解前缀（全限定类名） */
    private static final Set<String> HTTP_ANNOTATIONS = new HashSet<>(Arrays.asList(
            "org.springframework.web.bind.annotation.RequestMapping",
            "org.springframework.web.bind.annotation.GetMapping",
            "org.springframework.web.bind.annotation.PostMapping",
            "org.springframework.web.bind.annotation.PutMapping",
            "org.springframework.web.bind.annotation.DeleteMapping",
            "org.springframework.web.bind.annotation.PatchMapping"
    ));

    /** MQ 入口注解前缀（全限定类名） */
    private static final Set<String> MQ_ANNOTATIONS = new HashSet<>(Arrays.asList(
            "org.springframework.amqp.rabbit.annotation.RabbitListener",
            "org.springframework.amqp.rabbit.annotation.RabbitHandler"
    ));

    /**
     * 获取所有 HTTP/MQ 接口列表
     *
     * @param version 版本号（可选）
     * @param keyword 搜索关键词（可选）
     * @param entryType 入口类型过滤（可选）：http_entry / mq_entry
     * @return 接口列表
     */
    @GetMapping
    public ApiResponse<List<HttpInterfaceDTO>> getInterfaces(
            @RequestParam(required = false) String version,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String entryType) {

        LambdaQueryWrapper<MethodInfo> wrapper = new LambdaQueryWrapper<>();

        if (version != null && !version.isEmpty()) {
            wrapper.eq(MethodInfo::getVersion, version);
        }

        // 只查入口方法（entry_type 非 method 且非空）
        wrapper.isNotNull(MethodInfo::getEntryType)
               .ne(MethodInfo::getEntryType, "method");

        if (entryType != null && !entryType.isEmpty()) {
            wrapper.eq(MethodInfo::getEntryType, entryType);
        }

        if (keyword != null && !keyword.isEmpty()) {
            wrapper.and(w -> w
                .like(MethodInfo::getMethodName, keyword)
                .or()
                .like(MethodInfo::getFullClassName, keyword)
                .or()
                .like(MethodInfo::getAnnotations, keyword)
            );
        }

        wrapper.orderByDesc(MethodInfo::getVersion)
               .orderByAsc(MethodInfo::getFullClassName);

        List<MethodInfo> methods = methodInfoMapper.selectList(wrapper);

        List<HttpInterfaceDTO> interfaces = methods.stream()
            .map(this::convertToDTO)
            .collect(Collectors.toList());

        return ApiResponse.success(interfaces);
    }

    /**
     * 获取接口详情
     *
     * @param className 类名
     * @param methodName 方法名
     * @param version 版本号
     * @return 接口详情
     */
    @GetMapping("/{className}/{methodName}")
    public ApiResponse<HttpInterfaceDTO> getInterfaceDetail(
            @PathVariable String className,
            @PathVariable String methodName,
            @RequestParam(required = false) String version) {

        LambdaQueryWrapper<MethodInfo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MethodInfo::getFullClassName, className)
               .eq(MethodInfo::getMethodName, methodName);

        if (version != null && !version.isEmpty()) {
            wrapper.eq(MethodInfo::getVersion, version);
        }

        wrapper.last("LIMIT 1");
        MethodInfo method = methodInfoMapper.selectOne(wrapper);

        if (method == null) {
            return ApiResponse.error("接口不存在");
        }

        return ApiResponse.success(convertToDTO(method));
    }

    /**
     * 获取接口的调用链路
     * 使用方法完整标识（类名.方法名+描述符）作为节点 ID，保证与 method_call 表中的 caller_full_method / callee_full_method 一致
     *
     * 链路过滤策略：
     * 1. 排除噪声方法（getter/setter/toString/equals/hashCode/&lt;init&gt;/&lt;clinit&gt;）
     * 2. 默认只保留业务包下的方法，业务包自适应识别（从同版本 method_info 统计 top N 包前缀）
     * 3. 用户可通过 packagePrefix 参数显式指定业务包（逗号分隔，如 "com.example.a,com.example.b"）
     *
     * @param className 类名
     * @param methodName 方法名
     * @param version 版本号
     * @param packagePrefix 业务包前缀（可选，逗号分隔；不传则自适应识别）
     * @param maxDepth 最大深度（可选，默认 5）
     * @return 调用链路数据
     */
    @GetMapping("/{className}/{methodName}/call-chain")
    public ApiResponse<CallChainDTO> getCallChain(
            @PathVariable String className,
            @PathVariable String methodName,
            @RequestParam(required = false) String version,
            @RequestParam(required = false) String packagePrefix,
            @RequestParam(required = false, defaultValue = "5") int maxDepth) {

        // 先查出 MethodInfo，拿到完整的 signature，拼出和数据库 caller_full_method 一致的标识
        LambdaQueryWrapper<MethodInfo> lookup = new LambdaQueryWrapper<>();
        lookup.eq(MethodInfo::getFullClassName, className)
              .eq(MethodInfo::getMethodName, methodName);
        if (version != null && !version.isEmpty()) {
            lookup.eq(MethodInfo::getVersion, version);
        }
        lookup.last("LIMIT 1");
        MethodInfo entryMethod = methodInfoMapper.selectOne(lookup);

        if (entryMethod == null) {
            return ApiResponse.error("接口不存在");
        }

        // 关键：完整方法标识 = 类名 + "." + 方法名 + 方法描述符（与 ClassParser 写入数据库时一致）
        String entryFullMethod = buildFullMethodId(entryMethod);
        String entryType = entryMethod.getEntryType() != null ? entryMethod.getEntryType() : "method";

        // 识别业务包：用户显式指定 > 自适应识别
        List<String> businessPackages = resolveBusinessPackages(version, packagePrefix);

        CallChainDTO callChain = buildCallChain(entryFullMethod, entryType, version,
                businessPackages, maxDepth);

        return ApiResponse.success(callChain);
    }

    /**
     * 获取所有版本列表
     *
     * @return 版本列表
     */
    @GetMapping("/versions")
    public ApiResponse<List<String>> getVersions() {
        LambdaQueryWrapper<MethodInfo> wrapper = new LambdaQueryWrapper<>();
        wrapper.select(MethodInfo::getVersion)
               .groupBy(MethodInfo::getVersion)
               .orderByDesc(MethodInfo::getVersion);

        List<MethodInfo> methods = methodInfoMapper.selectList(wrapper);

        List<String> versions = methods.stream()
            .map(MethodInfo::getVersion)
            .collect(Collectors.toList());

        return ApiResponse.success(versions);
    }

    // ===================== 内部方法 =====================

    /**
     * 构建方法的完整唯一标识：类名.方法名+方法描述符
     * 必须与 {@code ClassParser.MethodCallCollector} 中写入 caller_full_method / callee_full_method 的格式完全一致
     */
    private String buildFullMethodId(MethodInfo method) {
        return method.getFullClassName() + "." + method.getMethodName() + method.getSignature();
    }

    /**
     * 转换 MethodInfo 为 HttpInterfaceDTO
     */
    private HttpInterfaceDTO convertToDTO(MethodInfo method) {
        HttpInterfaceDTO dto = new HttpInterfaceDTO();
        dto.setId(String.valueOf(method.getId()));
        dto.setClassName(method.getFullClassName());
        dto.setMethodName(method.getMethodName());
        dto.setSignature(method.getSignature());
        dto.setReturnType(method.getReturnType());
        dto.setAccessModifier(method.getAccessModifier());
        dto.setVersion(method.getVersion());
        dto.setParameters(parseParameters(method.getSignature()));

        String entryType = method.getEntryType() != null ? method.getEntryType() : "method";
        dto.setEntryType(entryType);

        // 从注解中解析 HTTP method 和 path（或 MQ 队列名）
        AnnotationInfo annInfo = parseAnnotationInfo(method.getAnnotations(), method.getMethodName());
        dto.setHttpMethod(annInfo.httpMethod);
        dto.setPath(annInfo.path);
        dto.setDescription(generateDescription(method, annInfo));

        return dto;
    }

    /**
     * 从 annotations JSON 中解析出 httpMethod 和 path
     * annotations 格式：[{"type":"...","value":"/api/foo","method":["GET"]}, ...]
     */
    private AnnotationInfo parseAnnotationInfo(String annotationsJson, String fallbackMethodName) {
        AnnotationInfo info = new AnnotationInfo();
        if (annotationsJson == null || annotationsJson.isEmpty()) {
            info.httpMethod = inferHttpMethod(fallbackMethodName);
            info.path = "";
            return info;
        }

        List<Map<String, Object>> annotations;
        try {
            annotations = gson.fromJson(annotationsJson,
                    new TypeToken<List<Map<String, Object>>>(){}.getType());
        } catch (Exception e) {
            info.httpMethod = inferHttpMethod(fallbackMethodName);
            info.path = "";
            return info;
        }

        if (annotations == null) {
            info.httpMethod = inferHttpMethod(fallbackMethodName);
            info.path = "";
            return info;
        }

        for (Map<String, Object> ann : annotations) {
            String type = (String) ann.get("type");
            if (type == null) continue;

            if (HTTP_ANNOTATIONS.contains(type)) {
                info.httpMethod = resolveHttpMethod(type, ann, fallbackMethodName);
                info.path = resolvePath(ann);
                return info;
            } else if (MQ_ANNOTATIONS.contains(type)) {
                info.httpMethod = "MQ";
                info.path = resolveMqQueue(ann);
                return info;
            }
        }

        // 没匹配到入口注解，回退
        info.httpMethod = inferHttpMethod(fallbackMethodName);
        info.path = "";
        return info;
    }

    private String resolveHttpMethod(String annotationType, Map<String, Object> ann, String fallbackMethodName) {
        // @RequestMapping 可能带 method 属性
        Object methodAttr = ann.get("method");
        if (methodAttr instanceof List && !((List<?>) methodAttr).isEmpty()) {
            Object m = ((List<?>) methodAttr).get(0);
            String s = m == null ? null : m.toString();
            // ASM 里 method 属性是枚举引用，形如 "Lorg/springframework/web/bind/annotation/RequestMethod;GET"
            if (s != null) {
                int idx = s.lastIndexOf(';');
                if (idx >= 0 && idx + 1 < s.length()) {
                    return s.substring(idx + 1);
                }
                return s;
            }
        }
        // 直接通过注解类型推断
        if (annotationType.endsWith("GetMapping")) return "GET";
        if (annotationType.endsWith("PostMapping")) return "POST";
        if (annotationType.endsWith("PutMapping")) return "PUT";
        if (annotationType.endsWith("DeleteMapping")) return "DELETE";
        if (annotationType.endsWith("PatchMapping")) return "PATCH";
        if (annotationType.endsWith("RequestMapping")) return inferHttpMethod(fallbackMethodName);
        return inferHttpMethod(fallbackMethodName);
    }

    @SuppressWarnings("unchecked")
    private String resolvePath(Map<String, Object> ann) {
        // Spring 注解里 path 和 value 互为别名，优先 path
        Object path = ann.get("path");
        Object value = ann.get("value");
        Object selected = path != null ? path : value;
        if (selected == null) return "";
        if (selected instanceof List) {
            List<Object> list = (List<Object>) selected;
            return list.isEmpty() ? "" : String.valueOf(list.get(0));
        }
        return String.valueOf(selected);
    }

    @SuppressWarnings("unchecked")
    private String resolveMqQueue(Map<String, Object> ann) {
        // @RabbitListener 常用属性：queues / queue / value
        Object queues = ann.get("queues");
        Object queue = ann.get("queue");
        Object value = ann.get("value");
        Object selected = queues != null ? queues : (queue != null ? queue : value);
        if (selected == null) return "";
        if (selected instanceof List) {
            List<Object> list = (List<Object>) selected;
            return list.isEmpty() ? "" : String.valueOf(list.get(0));
        }
        return String.valueOf(selected);
    }

    /** 推断 HTTP 方法类型（无注解信息时回退使用） */
    private String inferHttpMethod(String methodName) {
        String lowerName = methodName.toLowerCase();
        if (lowerName.startsWith("get") || lowerName.startsWith("find") ||
            lowerName.startsWith("list") || lowerName.startsWith("query") ||
            lowerName.startsWith("search")) {
            return "GET";
        } else if (lowerName.startsWith("post") || lowerName.startsWith("create") ||
                   lowerName.startsWith("add") || lowerName.startsWith("save") ||
                   lowerName.startsWith("upload")) {
            return "POST";
        } else if (lowerName.startsWith("put") || lowerName.startsWith("update") ||
                   lowerName.startsWith("edit")) {
            return "PUT";
        } else if (lowerName.startsWith("delete") || lowerName.startsWith("remove")) {
            return "DELETE";
        }
        return "POST";
    }

    /** 生成接口描述 */
    private String generateDescription(MethodInfo method, AnnotationInfo annInfo) {
        StringBuilder desc = new StringBuilder();
        desc.append(method.getAccessModifier()).append(" ");

        if (method.getIsStatic()) {
            desc.append("static ");
        }

        desc.append(method.getReturnType()).append(" ");
        desc.append(method.getMethodName());
        desc.append(method.getSignature());

        if (annInfo.path != null && !annInfo.path.isEmpty()) {
            desc.append("  [").append(annInfo.httpMethod).append(" ").append(annInfo.path).append("]");
        }

        return desc.toString();
    }

    /** 解析参数列表 */
    private List<String> parseParameters(String signature) {
        if (signature == null || signature.isEmpty()) {
            return new ArrayList<>();
        }

        int start = signature.indexOf("(");
        int end = signature.lastIndexOf(")");

        if (start == -1 || end == -1) {
            return new ArrayList<>();
        }

        String paramStr = signature.substring(start + 1, end);

        if (paramStr.isEmpty()) {
            return new ArrayList<>();
        }

        return Arrays.asList(paramStr.split(","));
    }

    /**
     * 构建调用链路
     * 使用 BFS 算法遍历方法调用关系，构建完整的调用链路图
     *
     * 过滤策略：
     * 1. 排除噪声方法（getter/setter/toString/equals/hashCode/&lt;init&gt;/&lt;clinit&gt;）
     * 2. 默认只保留 businessPackages 下的方法（业务代码），框架代码不展开
     * 3. root 节点本身不参与业务包过滤（避免 root 被自己过滤掉），但其出边需要过滤
     *
     * 关键：节点 ID = 方法完整标识（类名.方法名+描述符），与 method_call 表中的 caller_full_method / callee_full_method 完全一致
     *
     * @param entryFullMethod 入口方法完整标识
     * @param entryType 入口类型
     * @param version 版本号
     * @param businessPackages 业务包前缀列表（为空表示不过滤）
     * @param maxDepth 最大深度
     */
    private CallChainDTO buildCallChain(String entryFullMethod, String entryType, String version,
                                        List<String> businessPackages, int maxDepth) {
        CallChainDTO dto = new CallChainDTO();
        dto.setRootMethod(entryFullMethod);
        dto.setNodes(new ArrayList<>());
        dto.setEdges(new ArrayList<>());

        CallChainDTO.CallNode rootNode = new CallChainDTO.CallNode();
        rootNode.setId(entryFullMethod);
        rootNode.setMethodName(entryFullMethod);
        rootNode.setLevel(0);
        rootNode.setType("entry");
        rootNode.setEntryType(entryType);
        dto.getNodes().add(rootNode);

        Set<String> visited = new HashSet<>();
        visited.add(entryFullMethod);

        Queue<String> queue = new LinkedList<>();
        queue.offer(entryFullMethod);

        int level = 0;

        while (!queue.isEmpty() && level < maxDepth) {
            int size = queue.size();
            level++;

            for (int i = 0; i < size; i++) {
                String currentMethod = queue.poll();

                LambdaQueryWrapper<MethodCall> wrapper = new LambdaQueryWrapper<>();
                wrapper.eq(MethodCall::getCallerFullMethod, currentMethod);

                if (version != null && !version.isEmpty()) {
                    wrapper.eq(MethodCall::getVersion, version);
                }

                List<MethodCall> calls = methodCallMapper.selectList(wrapper);

                for (MethodCall call : calls) {
                    String calleeMethod = call.getCalleeFullMethod();

                    // 过滤 1：噪声方法（getter/setter/toString 等）
                    if (isNoiseMethod(calleeMethod)) {
                        continue;
                    }

                    // 过滤 2：非业务包方法（框架代码不展开）
                    if (businessPackages != null && !businessPackages.isEmpty()
                            && !isInBusinessPackages(calleeMethod, businessPackages)) {
                        continue;
                    }

                    boolean isNew = !visited.contains(calleeMethod);
                    if (isNew) {
                        visited.add(calleeMethod);

                        CallChainDTO.CallNode node = new CallChainDTO.CallNode();
                        node.setId(calleeMethod);
                        node.setMethodName(extractSimpleLabel(call.getCalleeFullMethod()));
                        node.setLevel(level);
                        node.setType("method");
                        dto.getNodes().add(node);

                        queue.offer(calleeMethod);
                    }

                    CallChainDTO.CallEdge edge = new CallChainDTO.CallEdge();
                    edge.setSource(currentMethod);
                    edge.setTarget(calleeMethod);
                    edge.setLabel("calls");
                    dto.getEdges().add(edge);
                }
            }
        }

        return dto;
    }

    /**
     * 判断方法是否为噪声方法（不应出现在调用链路中）
     * 包括：Lombok 生成的 getter/setter、Object 继承方法、构造方法、toString/equals/hashCode
     *
     * @param fullMethod 完整方法标识（类名.方法名+描述符）
     */
    private boolean isNoiseMethod(String fullMethod) {
        // 解析方法名和描述符
        // 格式：com.example.Foo.bar(ILjava/lang/String;)V
        int parenIdx = fullMethod.indexOf('(');
        if (parenIdx < 0) return false;

        String beforeParen = fullMethod.substring(0, parenIdx);
        int lastDot = beforeParen.lastIndexOf('.');
        if (lastDot < 0) return false;

        String methodName = beforeParen.substring(lastDot + 1);
        String descriptor = fullMethod.substring(parenIdx);

        // 构造方法（<init>、<clinit>）
        if ("<init>".equals(methodName) || "<clinit>".equals(methodName)) {
            return true;
        }

        // Object 继承方法
        if ("toString".equals(methodName) || "equals".equals(methodName)
                || "hashCode".equals(methodName) || "getClass".equals(methodName)
                || "clone".equals(methodName) || "finalize".equals(methodName)) {
            return true;
        }

        // getter：getXxx() / isXxx()，无参数，返回非 void
        if (descriptor.startsWith("()") && !descriptor.endsWith(")V")) {
            if (methodName.startsWith("get") && methodName.length() > 3
                    && Character.isUpperCase(methodName.charAt(3))) {
                return true;
            }
            if (methodName.startsWith("is") && methodName.length() > 2
                    && Character.isUpperCase(methodName.charAt(2))) {
                return true;
            }
        }

        // setter：setXxx(...)，返回 void，单参数
        if (descriptor.endsWith(")V")) {
            if (methodName.startsWith("set") && methodName.length() > 3
                    && Character.isUpperCase(methodName.charAt(3))) {
                // 简单判断：参数列表非空（至少一个参数）
                String params = descriptor.substring(1, descriptor.length() - 2);
                if (!params.isEmpty()) {
                    return true;
                }
            }
        }

        // 排除一些常见的 Spring/MyBatis 基础方法（可选，防止业务方法被误杀）
        // 注意：这里只排除明确无业务价值的方法
        return false;
    }

    /**
     * 判断方法是否在业务包下
     *
     * @param fullMethod 完整方法标识
     * @param businessPackages 业务包前缀列表
     */
    private boolean isInBusinessPackages(String fullMethod, List<String> businessPackages) {
        if (businessPackages == null || businessPackages.isEmpty()) {
            return true;
        }
        for (String prefix : businessPackages) {
            if (fullMethod.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 解析业务包列表
     * 优先级：用户显式指定 > 自适应识别
     *
     * @param version 版本号（用于自适应识别）
     * @param packagePrefix 用户显式指定的包前缀（逗号分隔）
     */
    private List<String> resolveBusinessPackages(String version, String packagePrefix) {
        // 1. 用户显式指定
        if (packagePrefix != null && !packagePrefix.trim().isEmpty()) {
            return Arrays.stream(packagePrefix.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .collect(Collectors.toList());
        }

        // 2. 自适应识别：从同版本 method_info 统计 top N 包前缀
        if (version == null || version.isEmpty()) {
            // 没有版本信息，无法自适应，返回空列表表示不过滤
            return Collections.emptyList();
        }

        LambdaQueryWrapper<MethodInfo> wrapper = new LambdaQueryWrapper<>();
        wrapper.select(MethodInfo::getFullClassName)
               .eq(MethodInfo::getVersion, version);
        List<MethodInfo> methods = methodInfoMapper.selectList(wrapper);

        if (methods.isEmpty()) {
            return Collections.emptyList();
        }

        // 提取每个方法的包前缀（前 3 段，如 com.example.jaranalyzer）
        // 并统计出现次数，取 top 5
        Map<String, Long> packageCounts = methods.stream()
                .map(MethodInfo::getFullClassName)
                .filter(Objects::nonNull)
                .map(this::extractPackagePrefix)
                .filter(Objects::nonNull)
                .collect(Collectors.groupingBy(p -> p, Collectors.counting()));

        return packageCounts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(5)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
    }

    /**
     * 从完整类名提取包前缀（前 3 段）
     * 例如：com.example.jaranalyzer.controller.Foo → com.example.jaranalyzer
     *      com.example.Foo → com.example
     *      Foo → "" （无包名，返回 null）
     */
    private String extractPackagePrefix(String fullClassName) {
        if (fullClassName == null || fullClassName.isEmpty()) {
            return null;
        }
        String[] parts = fullClassName.split("\\.");
        if (parts.length < 2) {
            return null;
        }
        int n = Math.min(parts.length - 1, 3); // 最多取前 3 段，最少要剩 1 段作为类名
        // 但如果类名前就是包名，n 应该 = parts.length - 1（类名占 1 段）
        // 取 min(3, parts.length - 1)
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) {
            if (i > 0) sb.append('.');
            sb.append(parts[i]);
        }
        return sb.toString();
    }

    /** 注解解析结果 */
    private static class AnnotationInfo {
        String httpMethod;
        String path;
    }

    /**
     * 从完整限定方法标识符中提取简短可读标签
     * com.example.service.UserService.getUser(java.lang.Long) -> UserService.getUser(Long)
     */
    private String extractSimpleLabel(String fullMethod) {
        if (fullMethod == null || fullMethod.isEmpty()) {
            return "";
        }

        String params = "";
        String methodPart = fullMethod;
        int parenIdx = fullMethod.indexOf('(');
        if (parenIdx >= 0) {
            int closeParenIdx = fullMethod.lastIndexOf(')');
            if (closeParenIdx > parenIdx) {
                params = shortenParamTypes(fullMethod.substring(parenIdx + 1, closeParenIdx));
            }
            methodPart = fullMethod.substring(0, parenIdx);
        }

        int lastDot = methodPart.lastIndexOf('.');
        if (lastDot > 0) {
            int secondLastDot = methodPart.lastIndexOf('.', lastDot - 1);
            if (secondLastDot > 0) {
                methodPart = methodPart.substring(secondLastDot + 1);
            } else {
                methodPart = methodPart.substring(lastDot + 1);
            }
        }

        if (params.isEmpty()) {
            return methodPart + "()";
        }
        return methodPart + "(" + params + ")";
    }

    private String shortenParamTypes(String paramStr) {
        if (paramStr == null || paramStr.trim().isEmpty()) {
            return "";
        }
        String[] types = paramStr.split(",");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < types.length; i++) {
            if (i > 0) {
                sb.append(",");
            }
            String type = types[i].trim();
            int lastDot = type.lastIndexOf('.');
            if (lastDot > 0) {
                type = type.substring(lastDot + 1);
            }
            sb.append(type);
        }
        return sb.toString();
    }
}
