package com.example.jaranalyzer.model.dto;

import lombok.Data;
import java.util.List;

/**
 * HTTP接口信息DTO
 */
@Data
public class HttpInterfaceDTO {
    private String id;
    private String className;
    private String methodName;
    private String signature;
    private String returnType;
    private String accessModifier;
    private String version;
    private String httpMethod;
    private String description;
    private List<String> parameters;
}
