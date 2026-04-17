package com.example.jaranalyzer.database;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.jaranalyzer.database.mapper.*;
import com.example.jaranalyzer.model.ClassInfo;
import com.example.jaranalyzer.model.JarInfo;
import com.example.jaranalyzer.model.MethodCall;
import com.example.jaranalyzer.model.MethodInfo;
import com.example.jaranalyzer.utils.CommonUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 数据存储服务层
 * 负责将解析后的类信息、方法信息、方法调用关系保存到数据库
 * 使用MyBatis-Plus进行数据库操作，支持批量插入提高性能
 * 
 * 核心功能：
 * 1. 保存JAR包信息
 * 2. 保存类信息，并维护类名到ID的映射
 * 3. 保存方法信息，并维护方法名到ID的映射
 * 4. 保存方法调用关系，通过映射关联caller和callee
 */
@Service
public class DataStorageService {

    private final JarInfoMapper jarInfoMapper;
    private final ClassInfoMapper classInfoMapper;
    private final MethodInfoMapper methodInfoMapper;
    private final MethodCallMapper methodCallMapper;
    
    private final Map<String, String> classIdMap;
    private final Map<String, String> methodIdMap;

    @Autowired
    public DataStorageService(JarInfoMapper jarInfoMapper, 
                             ClassInfoMapper classInfoMapper, 
                             MethodInfoMapper methodInfoMapper, 
                             MethodCallMapper methodCallMapper) {
        this.jarInfoMapper = jarInfoMapper;
        this.classInfoMapper = classInfoMapper;
        this.methodInfoMapper = methodInfoMapper;
        this.methodCallMapper = methodCallMapper;
        this.classIdMap = new HashMap<>();
        this.methodIdMap = new HashMap<>();
    }

    /**
     * 保存JAR包信息
     * @param jarInfo JAR包信息对象
     */
    @Transactional
    public void storeJarInfo(JarInfo jarInfo) {
        jarInfoMapper.insert(jarInfo);
    }

    /**
     * 保存单个类信息
     * @param classInfo 类信息对象
     */
    public void storeClassInfo(ClassInfo classInfo) {
        if (classInfo.getClassId() == null || classInfo.getClassId().isEmpty()) {
            classInfo.setClassId(CommonUtils.generateUUID());
        }
        classIdMap.put(classInfo.getFullClassName(), classInfo.getClassId());
        classInfoMapper.insert(classInfo);
    }

    /**
     * 批量保存类信息
     * 在批量插入前，会为每个类生成UUID作为唯一标识，并维护类名到ID的映射关系
     * @param classInfos 类信息列表
     */
    @Transactional
    public void storeClassInfos(List<ClassInfo> classInfos) {
        for (ClassInfo classInfo : classInfos) {
            if (classInfo.getClassId() == null || classInfo.getClassId().isEmpty()) {
                classInfo.setClassId(CommonUtils.generateUUID());
            }
            classIdMap.put(classInfo.getFullClassName(), classInfo.getClassId());
        }
        saveBatch(classInfoMapper, classInfos);
    }

    /**
     * 批量保存方法信息
     * 为每个方法生成UUID，并维护方法全名到ID的映射，用于后续方法调用关系关联
     * @param methodInfos 方法信息列表
     */
    @Transactional
    public void storeMethodInfos(List<MethodInfo> methodInfos) {
        for (MethodInfo methodInfo : methodInfos) {
            if (methodInfo.getMethodId() == null || methodInfo.getMethodId().isEmpty()) {
                methodInfo.setMethodId(CommonUtils.generateUUID());
            }
            String fullMethodName = methodInfo.getFullClassName() + "." + methodInfo.getMethodName() + methodInfo.getSignature();
            methodIdMap.put(fullMethodName, methodInfo.getMethodId());
        }
        saveBatch(methodInfoMapper, methodInfos);
    }

    /**
     * 批量保存方法调用关系
     * 通过methodIdMap将方法调用关系中的caller和callee与实际的方法ID关联起来
     * @param methodCalls 方法调用关系列表
     */
    @Transactional
    public void storeMethodCalls(List<MethodCall> methodCalls) {
        for (MethodCall methodCall : methodCalls) {
            if (methodCall.getCallId() == null || methodCall.getCallId().isEmpty()) {
                methodCall.setCallId(CommonUtils.generateUUID());
            }
            
            if (methodCall.getCallerMethodId() == null || methodCall.getCallerMethodId().isEmpty()) {
                String callerMethodId = methodIdMap.get(methodCall.getCallerFullMethod());
                methodCall.setCallerMethodId(callerMethodId);
            }
            
            if (methodCall.getCalleeMethodId() == null || methodCall.getCalleeMethodId().isEmpty()) {
                String calleeMethodId = methodIdMap.get(methodCall.getCalleeFullMethod());
                methodCall.setCalleeMethodId(calleeMethodId);
            }
        }
        saveBatch(methodCallMapper, methodCalls);
    }

    /**
     * 批量插入数据
     * 将数据按指定大小分批插入，避免单次插入数据量过大导致内存溢出或数据库性能问题
     * @param mapper MyBatis-Plus的Mapper
     * @param list 要插入的数据列表
     */
    private <T> void saveBatch(BaseBatchOperationMapper<T> mapper, List<T> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        int batchSize = 1000;
        for (List<T> ts : CollUtil.split(list, batchSize)) {
            mapper.insertBatchSomeColumn(ts);
        }
    }

}
