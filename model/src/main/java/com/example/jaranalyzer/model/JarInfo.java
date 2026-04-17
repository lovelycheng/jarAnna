package com.example.jaranalyzer.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@TableName("jar_info")
@Data
public class JarInfo {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("jar_id")
    private String jarId;

    @TableField("jar_name")
    private String jarName;
    
    @TableField("jar_path")
    private String jarPath;
    
    @TableField("version")
    private String version;
    
    @TableField("create_time")
    private LocalDateTime createTime;
    
    @TableField("analyze_time")
    private LocalDateTime analyzeTime;
    
    @TableField("source_repo")
    private String sourceRepo;
    
    @TableField("source_branch")
    private String sourceBranch;
    
    @TableField("source_commit_id")
    private String sourceCommitId;

    public JarInfo() {
    }

}
