package com.example.jaranalyzer.model.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class ImpactAnalysisDTO {

    private String analysisId;
    private String sourceBranch;
    private String targetBranch;
    private String repositoryId;
    private List<ChangedMethodImpact> changedMethods = new ArrayList<>();
    private List<String> affectedInterfaces = new ArrayList<>();
    private int totalChangedMethods;
    private int totalAffectedMethods;
    private int totalAffectedInterfaces;

    @Data
    public static class ChangedMethodImpact {
        private String methodName;
        private String className;
        private String fullMethodName;
        private List<AffectedMethod> affectedMethods = new ArrayList<>();
        private List<AffectedInterface> affectedInterfaces = new ArrayList<>();
    }

    @Data
    public static class AffectedMethod {
        private String methodName;
        private String className;
        private String fullMethodName;
        private int callDepth;
        private String callChain;
    }

    @Data
    public static class AffectedInterface {
        private String interfaceName;
        private String className;
        private String fullMethodName;
        private String httpMethod;
        private String path;
        private int callDepth;
        private String callChain;
    }

}
