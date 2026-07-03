package com.example.jaranalyzer.controller;

import cn.hutool.core.collection.CollUtil;
import com.example.jaranalyzer.database.mapper.ClassInfoMapper;
import com.example.jaranalyzer.database.mapper.MethodInfoMapper;
import com.example.jaranalyzer.database.mapper.MethodCallMapper;
import com.example.jaranalyzer.model.ClassInfo;
import com.example.jaranalyzer.model.MethodInfo;
import com.example.jaranalyzer.model.MethodCall;
import com.example.jaranalyzer.model.dto.ApiResponse;
import com.example.jaranalyzer.model.dto.HttpInterfaceDTO;
import com.example.jaranalyzer.model.dto.CallChainDTO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

/**
 * HTTP接口文档控制器
 * 提供HTTP接口列表查询、详情查看、调用链路展示等功能
 */
@RestController
@RequestMapping("/api/interfaces")
@CrossOrigin(origins = "*")
public class InterfaceDocController {

    @Autowired
    private MethodInfoMapper methodInfoMapper;

    @Autowired
    private ClassInfoMapper classInfoMapper;
    
    @Autowired
    private MethodCallMapper methodCallMapper;

    /**
     * 获取所有HTTP接口列表
     * 
     * @param version 版本号（可选）
     * @param keyword 搜索关键词（可选）
     * @return HTTP接口列表
     */
    @GetMapping
    public ApiResponse<List<HttpInterfaceDTO>> getInterfaces(
            @RequestParam(required = false) String version,
            @RequestParam(required = false) String keyword) {

        LambdaQueryWrapper<ClassInfo> classInfoLambdaQueryWrapper = new LambdaQueryWrapper<>();
        classInfoLambdaQueryWrapper.and(w ->
                w.likeLeft(ClassInfo::getClassName,"Controller").or()
                .likeLeft(ClassInfo::getClassName,"Api").or()
                .likeLeft(ClassInfo::getClassName,"Facade")
        );
        if (version != null && !version.isEmpty()) {
            classInfoLambdaQueryWrapper.eq(ClassInfo::getVersion, version);
        }
        List<ClassInfo> classes = classInfoMapper.selectList(classInfoLambdaQueryWrapper);

        if(CollUtil.isNotEmpty(classes)){
            LambdaQueryWrapper<MethodInfo> wrapper = new LambdaQueryWrapper<>();
            List<String> classNames = classes.stream().map(ClassInfo::getFullClassName).collect(Collectors.toList());
            wrapper.eq(MethodInfo::getAccessModifier, "public").in(MethodInfo::getFullClassName,classNames)
                    .eq(MethodInfo::getIsStatic, false)
                    .orderByDesc(MethodInfo::getVersion);

            List<MethodInfo> methods = methodInfoMapper.selectList(wrapper);
            List<HttpInterfaceDTO> interfaces = methods.stream()
                    .map(this::convertToDTO)
                    .collect(Collectors.toList());

            return ApiResponse.success(interfaces);
        }
        
        return ApiResponse.success(new ArrayList<>());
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
        
        MethodInfo method = methodInfoMapper.selectOne(wrapper);
        
        if (method == null) {
            return ApiResponse.error("接口不存在");
        }
        
        return ApiResponse.success(convertToDTO(method));
    }

    /**
     * 获取接口的调用链路
     * 
     * @param className 类名
     * @param methodName 方法名
     * @param version 版本号
     * @return 调用链路数据
     */
    @GetMapping("/{className}/{methodName}/call-chain")
    public ApiResponse<CallChainDTO> getCallChain(
            @PathVariable String className,
            @PathVariable String methodName,
            @RequestParam(required = false) String version) {
        
        // 先查询完整的方法签名
        LambdaQueryWrapper<MethodInfo> methodWrapper = new LambdaQueryWrapper<>();
        methodWrapper.eq(MethodInfo::getFullClassName, className)
                    .eq(MethodInfo::getMethodName, methodName);
        
        if (version != null && !version.isEmpty()) {
            methodWrapper.eq(MethodInfo::getVersion, version);
        }
        
        MethodInfo method = methodInfoMapper.selectOne(methodWrapper);
        
        if (method == null) {
            return ApiResponse.error("方法不存在");
        }
        
        String fullMethodId = method.getFullClassName()+"#"+method.getMethodName();
        
        CallChainDTO callChain = buildCallChain(fullMethodId, version, method.getMethodId());
        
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

    /**
     * 转换MethodInfo为HttpInterfaceDTO
     */
    private HttpInterfaceDTO convertToDTO(MethodInfo method) {
        HttpInterfaceDTO dto = new HttpInterfaceDTO();
        dto.setId(String.valueOf(method.getId().toString()));
        dto.setClassName(method.getFullClassName());
        dto.setMethodName(method.getMethodName());
        dto.setSignature(method.getSignature());
        dto.setReturnType(method.getReturnType());
        dto.setAccessModifier(method.getAccessModifier());
        dto.setVersion(method.getVersion());
        dto.setHttpMethod(inferHttpMethod(method.getMethodName()));
        dto.setDescription(generateDescription(method));
        dto.setParameters(parseParameters(method.getSignature()));
        return dto;
    }

    /**
     * 推断HTTP方法类型
     */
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

    /**
     * 生成接口描述
     */
    private String generateDescription(MethodInfo method) {
        StringBuilder desc = new StringBuilder();
        desc.append(method.getAccessModifier()).append(" ");
        
        if (method.getIsStatic()) {
            desc.append("static ");
        }
        
        desc.append(method.getReturnType()).append(" ");
        desc.append(method.getMethodName());
        desc.append(method.getSignature());
        
        return desc.toString();
    }

    /**
     * 解析参数列表
     */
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
     * 使用BFS算法遍历方法调用关系，构建完整的调用链路图
     */
    private CallChainDTO buildCallChain(String fullMethodName, String version,String methodId) {
        CallChainDTO dto = new CallChainDTO();
        dto.setRootMethod(fullMethodName);
        dto.setNodes(new ArrayList<>());
        dto.setEdges(new ArrayList<>());
        
        CallChainDTO.CallNode rootNode = new CallChainDTO.CallNode();
        rootNode.setId(fullMethodName);
        rootNode.setMethodName(fullMethodName);
        rootNode.setLevel(0);
        rootNode.setType("entry");
        dto.getNodes().add(rootNode);
        
        Set<String> visited = new HashSet<>();
        visited.add(fullMethodName);
        
        Queue<String> queue = new LinkedList<>();
        queue.offer(methodId);
        
        int level = 0;
        int maxDepth = 5;
        
        while (!queue.isEmpty() && level < maxDepth) {
            int size = queue.size();
            level++;
            
            for (int i = 0; i < size; i++) {
                String currentMethod = queue.poll();
                
                LambdaQueryWrapper<MethodCall> wrapper = new LambdaQueryWrapper<>();
                wrapper.eq(MethodCall::getCallerMethodId, currentMethod);
                
                if (version != null && !version.isEmpty()) {
                    wrapper.eq(MethodCall::getVersion, version);
                }
                wrapper.eq(MethodCall::getCallType,"INTERFACE");
                
                List<MethodCall> calls = methodCallMapper.selectList(wrapper);
                
                for (MethodCall call : calls) {
                    String calleeMethod = call.getCalleeMethodId();
                    String calleeMethodName = call.getCalleeFullMethod();
                    
                    if (!visited.contains(calleeMethod)) {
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
