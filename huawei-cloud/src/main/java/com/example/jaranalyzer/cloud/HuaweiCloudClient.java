package com.example.jaranalyzer.cloud;

import java.io.File;
import java.util.List;

public interface HuaweiCloudClient {
    
    /**
     * 初始化客户端
     * @param accessKey 华为云访问密钥
     * @param secretKey 华为云秘密密钥
     * @param region 区域
     */
    void init(String accessKey, String secretKey, String region);

    /**
     * 获取代码仓列表
     * @param projectId 项目ID
     * @return 代码仓列表
     */
    List<CodeRepository> getCodeRepositories(String projectId);

    /**
     * 下载代码仓
     * @param repositoryId 代码仓ID
     * @param branch 分支
     * @param targetDirectory 下载目标目录
     * @return 下载成功的文件名
     */
    File downloadCodeRepository(String repositoryId, String branch, File targetDirectory) throws Exception;

    /**
     * 克隆代码仓（使用Git）
     * @param repositoryUrl 代码仓URL
     * @param branch 分支
     * @param targetDirectory 克隆目标目录
     * @return 克隆是否成功
     */
    boolean cloneCodeRepository(String repositoryUrl, String branch, File targetDirectory);

    /**
     * 获取代码仓的提交历史
     * @param repositoryId 代码仓ID
     * @param branch 分支
     * @param limit 限制数量
     * @return 提交历史列表
     */
    List<CommitHistory> getCommitHistory(String repositoryId, String branch, int limit);
}

class CodeRepository {
    private String id;
    private String name;
    private String url;
    private String description;
    private String projectId;
    private String createTime;
    private String lastUpdateTime;

    // Getters and setters
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getProjectId() {
        return projectId;
    }

    public void setProjectId(String projectId) {
        this.projectId = projectId;
    }

    public String getCreateTime() {
        return createTime;
    }

    public void setCreateTime(String createTime) {
        this.createTime = createTime;
    }

    public String getLastUpdateTime() {
        return lastUpdateTime;
    }

    public void setLastUpdateTime(String lastUpdateTime) {
        this.lastUpdateTime = lastUpdateTime;
    }
}

class CommitHistory {
    private String commitId;
    private String author;
    private String email;
    private String message;
    private String commitTime;
    private String branch;

    // Getters and setters
    public String getCommitId() {
        return commitId;
    }

    public void setCommitId(String commitId) {
        this.commitId = commitId;
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getCommitTime() {
        return commitTime;
    }

    public void setCommitTime(String commitTime) {
        this.commitTime = commitTime;
    }

    public String getBranch() {
        return branch;
    }

    public void setBranch(String branch) {
        this.branch = branch;
    }
}