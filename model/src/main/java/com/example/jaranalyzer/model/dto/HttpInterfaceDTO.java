package com.example.jaranalyzer.model.dto;

import lombok.Data;
import java.util.List;

/**
 * HTTP/MQ 接口信息DTO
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
    /** 入口类型：http_entry / mq_entry */
    private String entryType;
    /** 接口路径（HTTP）或队列名（MQ） */
    private String path;
}
