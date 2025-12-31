package com.example.jaranalyzer.model;

import javax.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "jar_info")
public class JarInfo {
    @Id
    @Column(name = "jar_id")
    private String jarId;
    @Column(name = "jar_name")
    private String jarName;
    
    @Column(name = "jar_path")
    private String jarPath;
    
    @Column(name = "version")
    private String version;
    
    @Column(name = "create_time")
    private LocalDateTime createTime;
    
    @Column(name = "analyze_time")
    private LocalDateTime analyzeTime;
    
    @Column(name = "source_repo")
    private String sourceRepo;
    
    @Column(name = "source_branch")
    private String sourceBranch;
    
    @Column(name = "source_commit_id")
    private String sourceCommitId;

    public JarInfo() {
    }

    public JarInfo(String jarId, String jarName, String jarPath, String version, LocalDateTime createTime, LocalDateTime analyzeTime) {
        this.jarId = jarId;
        this.jarName = jarName;
        this.jarPath = jarPath;
        this.version = version;
        this.createTime = createTime;
        this.analyzeTime = analyzeTime;
    }

    public String getJarId() {
        return jarId;
    }

    public void setJarId(String jarId) {
        this.jarId = jarId;
    }

    public String getJarName() {
        return jarName;
    }

    public void setJarName(String jarName) {
        this.jarName = jarName;
    }

    public String getJarPath() {
        return jarPath;
    }

    public void setJarPath(String jarPath) {
        this.jarPath = jarPath;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public LocalDateTime getAnalyzeTime() {
        return analyzeTime;
    }

    public void setAnalyzeTime(LocalDateTime analyzeTime) {
        this.analyzeTime = analyzeTime;
    }

    public String getSourceRepo() {
        return sourceRepo;
    }

    public void setSourceRepo(String sourceRepo) {
        this.sourceRepo = sourceRepo;
    }

    public String getSourceBranch() {
        return sourceBranch;
    }

    public void setSourceBranch(String sourceBranch) {
        this.sourceBranch = sourceBranch;
    }

    public String getSourceCommitId() {
        return sourceCommitId;
    }

    public void setSourceCommitId(String sourceCommitId) {
        this.sourceCommitId = sourceCommitId;
    }
}
