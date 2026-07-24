package com.example.jaranalyzer.model.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 影响分析结果 DTO
 *
 * 数据来源：
 * 1. 快照对比（method_body_hash）：精确的方法级差异
 *    - addedMethods：新增方法
 *    - removedMethods：删除方法
 *    - bodyChangedMethods：方法体变更（签名相同但实现改了）
 * 2. merge commit 日志（华为云 API）：变更上下文
 *    - commit 作者、时间、message
 *    - 每个 commit 关联的变更方法（辅助验证）
 */
@Data
public class ImpactAnalysisDTO {

    private String analysisId;
    private String sourceBranch;
    private String targetBranch;
    private String repositoryId;

    /** 基准版本号（迭代开始快照） */
    private String sourceVersion;

    /** 目标版本号（迭代结束快照） */
    private String targetVersion;

    private List<ChangedMethodImpact> changedMethods = new ArrayList<>();
    private List<String> affectedInterfaces = new ArrayList<>();

    /** merge commit 上下文（来自华为云 API） */
    private List<CommitContext> commits = new ArrayList<>();

    private int totalChangedMethods;
    private int totalAffectedMethods;
    private int totalAffectedInterfaces;

    /** 新增方法数 */
    private int totalAddedMethods;

    /** 删除方法数 */
    private int totalRemovedMethods;

    /** 方法体变更数 */
    private int totalBodyChangedMethods;

    @Data
    public static class ChangedMethodImpact {
        private String methodName;
        private String className;
        private String fullMethodName;

        /** 变更类型：added / removed / body_changed */
        private String changeType;

        private List<AffectedMethod> affectedMethods = new ArrayList<>();
        private List<AffectedInterface> affectedInterfaces = new ArrayList<>();

        /**
         * 关联的 commit 列表（如果该变更方法能匹配到某个 commit 的 changedMethods）
         * 用于在报告里展示"这个方法是谁在哪个 commit 里改的"
         */
        private List<String> relatedCommitIds = new ArrayList<>();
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

        /** 风险级别：critical / high / medium / low，按 BFS hop 深度映射 */
        private String riskLevel;

        /** 是否跨包：变更方法所在包与入口方法所在包不同时为 true */
        private boolean crossPackage;
    }

    /**
     * Commit 上下文信息
     * 来自华为云 ListCommits + ShowCommitDiffMetadata API
     */
    @Data
    public static class CommitContext {
        private String commitId;
        private String shortId;
        private String title;
        private String message;
        private String author;
        private String authorEmail;
        private String committedDate;

        /** 是否是 merge commit（有多个 parent） */
        private boolean mergeCommit;

        /** 该 commit 变更的文件数 */
        private int changedFileCount;

        /** 该 commit 变更的方法集合（类名.方法名，从 diff 解析） */
        private List<String> changedMethods = new ArrayList<>();
    }

}
