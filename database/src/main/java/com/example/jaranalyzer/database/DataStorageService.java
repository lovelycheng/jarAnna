package com.example.jaranalyzer.database;

import com.example.jaranalyzer.model.ClassInfo;
import com.example.jaranalyzer.model.JarInfo;
import com.example.jaranalyzer.model.MethodCall;
import com.example.jaranalyzer.model.MethodInfo;
import com.example.jaranalyzer.database.repository.ClassInfoRepository;
import com.example.jaranalyzer.database.repository.JarInfoRepository;
import com.example.jaranalyzer.database.repository.MethodCallRepository;
import com.example.jaranalyzer.database.repository.MethodInfoRepository;
import com.example.jaranalyzer.utils.CommonUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class DataStorageService {

    @Autowired
    private final JarInfoRepository jarInfoRepository;
    
    @Autowired
    private final ClassInfoRepository classInfoRepository;
    
    @Autowired
    private final MethodInfoRepository methodInfoRepository;
    
    @Autowired
    private final MethodCallRepository methodCallRepository;
    
    private final Map<String, String> classIdMap; // 用于缓存类ID（完整类名 -> 类ID）
    private final Map<String, String> methodIdMap; // 用于缓存方法ID（完整方法签名 -> 方法ID）

    @Autowired
    public DataStorageService(JarInfoRepository jarInfoRepository, 
                             ClassInfoRepository classInfoRepository, 
                             MethodInfoRepository methodInfoRepository, 
                             MethodCallRepository methodCallRepository) {
        this.jarInfoRepository = jarInfoRepository;
        this.classInfoRepository = classInfoRepository;
        this.methodInfoRepository = methodInfoRepository;
        this.methodCallRepository = methodCallRepository;
        this.classIdMap = new HashMap<>();
        this.methodIdMap = new HashMap<>();
    }

    /**
     * 存储jar包信息
     * @param jarInfo jar包信息
     */
    public void storeJarInfo(JarInfo jarInfo) {
        jarInfoRepository.save(jarInfo);
    }

    /**
     * 存储类信息
     * @param classInfo 类信息
     */
    public void storeClassInfo(ClassInfo classInfo) {
        // 为classInfo生成唯一ID（如果没有的话）
        if (classInfo.getClassId() == null || classInfo.getClassId().isEmpty()) {
            classInfo.setClassId(CommonUtils.generateUUID());
        }
        
        // 缓存类ID
        classIdMap.put(classInfo.getFullClassName(), classInfo.getClassId());
        
        classInfoRepository.save(classInfo);
    }

    /**
     * 批量存储方法信息
     * @param methodInfos 方法信息列表
     */
    public void storeMethodInfos(List<MethodInfo> methodInfos) {
        methodInfoRepository.saveAll(methodInfos);
    }

    /**
     * 批量存储方法调用关系
     * @param methodCalls 方法调用关系列表
     */
    public void storeMethodCalls(List<MethodCall> methodCalls) {
        // 先为所有方法调用生成ID并填充方法ID
        for (MethodCall methodCall : methodCalls) {
            if (methodCall.getCallId() == null || methodCall.getCallId().isEmpty()) {
                methodCall.setCallId(CommonUtils.generateUUID());
            }
            
            // 尝试从缓存中获取方法ID
            if (methodCall.getCallerMethodId() == null || methodCall.getCallerMethodId().isEmpty()) {
                String callerMethodId = methodIdMap.get(methodCall.getCallerFullMethod());
                methodCall.setCallerMethodId(callerMethodId);
            }
            
            if (methodCall.getCalleeMethodId() == null || methodCall.getCalleeMethodId().isEmpty()) {
                String calleeMethodId = methodIdMap.get(methodCall.getCalleeFullMethod());
                methodCall.setCalleeMethodId(calleeMethodId);
            }
        }
        
        // 使用批量保存提高性能
        methodCallRepository.saveAll(methodCalls);
    }

}