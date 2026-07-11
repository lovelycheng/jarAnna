package com.example.jaranalyzer.cloud;

import com.example.jaranalyzer.model.dto.CommitInfo;

import java.io.File;
import java.util.List;

/**
 * 华为云代码仓库客户端接口
 * 定义从华为云下载代码仓库的抽象方法
 * 具体实现由HuaweiCloudClientImpl提供
 */
public interface HuaweiCloudClient {

    /**
     * 下载代码仓
     * 根据仓库ID和分支名称，从华为云平台下载完整的代码仓库到本地
     * @param repositoryId 代码仓ID，用于在华为云平台定位具体的仓库
     * @param branch 分支名称，指定要下载哪个分支的代码
     * @param targetDirectory 下载目标目录，本地临时存储位置
     * @return 下载成功的文件对象
     * @throws Exception 下载过程中可能发生的异常
     */
    File downloadCodeRepository(String repositoryId, String branch, File targetDirectory) throws Exception;

    /**
     * 获取仓库分支最近 N 次 commit（含文件 diff）
     * 用于"基于 git 提交记录的影响分析"：
     * 1. 调用 ListCommits API 获取 commit 列表
     * 2. 对每个 commit，调用 ShowCommitDiffMetadata API 获取文件 diff
     *
     * @param repositoryId 代码仓 ID
     * @param branch 分支名（ref_name）
     * @param limit 最多返回多少条 commit（华为云 API 限制 1-100）
     * @param since 起始时间（可选，ISO 8601 格式，如 2026-01-01T00:00:00Z）
     * @param until 结束时间（可选）
     * @return commit 列表（含 diff 信息，但 changedMethods 字段未填充，由调用方解析）
     * @throws Exception API 调用异常
     */
    List<CommitInfo> listCommitsWithDiff(String repositoryId, String branch,
                                          int limit, String since, String until) throws Exception;

}

