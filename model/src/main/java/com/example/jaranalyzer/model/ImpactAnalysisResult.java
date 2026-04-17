package com.example.jaranalyzer.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@TableName("impact_analysis_result")
@Data
public class ImpactAnalysisResult {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("analysis_id")
    private String analysisId;

    @TableField("source_branch")
    private String sourceBranch;

    @TableField("target_branch")
    private String targetBranch;

    @TableField("repository_id")
    private String repositoryId;

    @TableField("changed_method")
    private String changedMethod;

    @TableField("affected_method")
    private String affectedMethod;

    @TableField("affected_interface")
    private String affectedInterface;

    @TableField("call_chain")
    private String callChain;

    @TableField("impact_level")
    private Integer impactLevel;

    @TableField("analysis_time")
    private LocalDateTime analysisTime;

    public ImpactAnalysisResult() {
    }

}
