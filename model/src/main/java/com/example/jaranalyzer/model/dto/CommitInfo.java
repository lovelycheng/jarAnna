package com.example.jaranalyzer.model.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Commit 信息（含文件 diff 和解析出的变更方法）
 *
 * 用于"基于 git 提交记录的影响分析"：
 * 1. 从华为云 API 获取 commit 元信息 + 文件 diff
 * 2. 从 diff 解析出变更的方法（类名.方法名）
 * 3. 综合快照对比结果，验证变更方法的真实性，并提供 commit 上下文（作者、message、时间）
 */
@Data
public class CommitInfo {

    /** commit 完整 id */
    private String commitId;

    /** commit 短 id */
    private String shortId;

    /** commit 标题（message 第一行） */
    private String title;

    /** commit 完整 message */
    private String message;

    /** 作者名称 */
    private String author;

    /** 作者邮箱 */
    private String authorEmail;

    /** 提交时间（ISO 8601 格式字符串） */
    private String committedDate;

    /** parent commit ids（如果 size > 1 则是 merge commit） */
    private List<String> parentIds = new ArrayList<>();

    /** 文件 diff 列表 */
    private List<FileDiff> diffs = new ArrayList<>();

    /**
     * 从 diff 解析出的变更方法集合
     * 格式：类名.方法名（不含参数，用于和快照对比结果匹配）
     */
    private Set<String> changedMethods = new HashSet<>();

    /**
     * 判断是否是 merge commit
     * merge commit 有多个 parent
     */
    public boolean isMergeCommit() {
        return parentIds != null && parentIds.size() > 1;
    }
}
