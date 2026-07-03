package com.example.jaranalyzer.model.enums;

/**
 * 服务类型枚举
 * 用于标识类的服务类型，基于注解识别
 */
public enum ServiceType {
    
    CONTROLLER("CONTROLLER", "Spring MVC Controller", 
        new String[]{"org.springframework.web.bind.annotation.RestController", 
                    "org.springframework.stereotype.Controller"}),
    
    FACADE("FACADE", "Service Facade", 
        new String[]{"org.springframework.stereotype.Service",
                    "com.alibaba.dubbo.config.annotation.Service",
                    "org.apache.dubbo.config.annotation.DubboService",
                    "org.apache.dubbo.config.annotation.Service"}),
    
    REPOSITORY("REPOSITORY", "Data Repository", 
        new String[]{"org.springframework.stereotype.Repository"}),
    
    COMPONENT("COMPONENT", "Spring Component", 
        new String[]{"org.springframework.stereotype.Component"}),
    
    API("API", "API Interface", 
        new String[]{"io.swagger.annotations.Api"}),
    
    OTHER("OTHER", "Other Service", new String[]{}),
    
    UNKNOWN("UNKNOWN", "Unknown Type", new String[]{});
    
    private final String code;
    private final String description;
    private final String[] annotationPatterns;
    
    ServiceType(String code, String description, String[] annotationPatterns) {
        this.code = code;
        this.description = description;
        this.annotationPatterns = annotationPatterns;
    }
    
    public String getCode() {
        return code;
    }
    
    public String getDescription() {
        return description;
    }
    
    public String[] getAnnotationPatterns() {
        return annotationPatterns;
    }
    
    /**
     * 根据注解列表判断服务类型
     * @param annotations 类上的注解列表
     * @return 服务类型
     */
    public static ServiceType fromAnnotations(java.util.List<String> annotations) {
        if (annotations == null || annotations.isEmpty()) {
            return UNKNOWN;
        }
        
        for (ServiceType type : values()) {
            if (type == UNKNOWN || type == OTHER) {
                continue;
            }
            
            for (String pattern : type.getAnnotationPatterns()) {
                if (annotations.contains(pattern)) {
                    return type;
                }
            }
        }
        
        return OTHER;
    }
}
