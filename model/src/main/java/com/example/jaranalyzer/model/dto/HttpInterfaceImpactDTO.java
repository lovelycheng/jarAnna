package com.example.jaranalyzer.model.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class HttpInterfaceImpactDTO {

    private String analysisId;
    private String sourceBranch;
    private String targetBranch;
    private String repositoryId;
    private List<HttpInterfaceChange> affectedHttpInterfaces = new ArrayList<>();
    private int totalAffectedHttpInterfaces;

    @Data
    public static class HttpInterfaceChange {
        private String className;
        private String methodName;
        private String fullMethodName;
        private String httpMethod;
        private String path;
        private List<String> changedMethods = new ArrayList<>();
        private List<CallChainNode> callChain = new ArrayList<>();
    }

    @Data
    public static class CallChainNode {
        private String className;
        private String methodName;
        private String fullMethodName;
        private int depth;
    }

}
