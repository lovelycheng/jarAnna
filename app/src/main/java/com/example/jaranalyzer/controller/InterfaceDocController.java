package com.example.jaranalyzer.controller;

import com.example.jaranalyzer.database.mapper.MethodInfoMapper;
import com.example.jaranalyzer.database.mapper.MethodCallMapper;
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
        
        LambdaQueryWrapper<MethodInfo> wrapper = new LambdaQueryWrapper<>();
        
        if (version != null && !version.isEmpty()) {
            wrapper.eq(MethodInfo::getVersion, version);
        }
        
        wrapper.and(w -> w
            .like(MethodInfo::getFullClassName, "controller")
            .or()
            .like(MethodInfo::getFullClassName, "api")
            .or()
            .like(MethodInfo::getFullClassName, "facade")
            .or()
            .like(MethodInfo::getFullClassName, "resource")
            .or()
            .like(MethodInfo::getFullClassName, "endpoint")
        );
        
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.and(w -> w
                .like(MethodInfo::getMethodName, keyword)
                .or()
                .like(MethodInfo::getFullClassName, keyword)
            );
        }
        
        wrapper.eq(MethodInfo::getAccessModifier, "public")
               .eq(MethodInfo::getIsStatic, false)
               .orderByDesc(MethodInfo::getVersion);
        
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
        
        String fullMethodName = className + "." + methodName;
        
        CallChainDTO callChain = buildCallChain(fullMethodName, version);
        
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
    private CallChainDTO buildCallChain(String fullMethodName, String version) {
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
        queue.offer(fullMethodName);
        
        int level = 0;
        int maxDepth = 5;
        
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
                    
                    if (!visited.contains(calleeMethod)) {
                        visited.add(calleeMethod);
                        
                        CallChainDTO.CallNode node = new CallChainDTO.CallNode();
                        node.setId(calleeMethod);
                        node.setMethodName(calleeMethod);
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
}
