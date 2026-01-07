package com.example.jaranalyzer.model;

import lombok.Data;

import javax.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "jar_info")
@Data
public class JarInfo {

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
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE)
    private Long id;

    public JarInfo() {
    }


}
