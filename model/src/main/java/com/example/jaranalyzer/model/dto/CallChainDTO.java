package com.example.jaranalyzer.model.dto;

import lombok.Data;
import java.util.List;

/**
 * 调用链路DTO
 */
@Data
public class CallChainDTO {
    private String rootMethod;
    private List<CallNode> nodes;
    private List<CallEdge> edges;
    
    @Data
    public static class CallNode {
        private String id;
        private String methodName;
        private String className;
        private int level;
        private String type;
    }
    
    @Data
    public static class CallEdge {
        private String source;
        private String target;
        private String label;
    }
}
