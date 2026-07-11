package com.example.jaranalyzer.model.dto;

import lombok.Data;

/**
 * 文件 diff 信息
 * 来自华为云 ShowCommitDiffMetadata API 的 DiffDto
 */
@Data
public class FileDiff {
    /** 旧文件路径（重命名前） */
    private String oldPath;

    /** 新文件路径（重命名后） */
    private String newPath;

    /** unified diff 文本 */
    private String diff;

    /** 是否新增文件 */
    private boolean newFile;

    /** 是否删除文件 */
    private boolean deletedFile;

    /** 是否重命名文件 */
    private boolean renamedFile;

    /** 新增行数 */
    private int addedLines;

    /** 删除行数 */
    private int removedLines;
}
