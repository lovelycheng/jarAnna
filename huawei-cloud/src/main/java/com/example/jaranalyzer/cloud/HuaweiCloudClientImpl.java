package com.example.jaranalyzer.cloud;

import com.example.jaranalyzer.model.dto.CommitInfo;
import com.example.jaranalyzer.model.dto.FileDiff;
import com.huaweicloud.sdk.core.auth.BasicCredentials;
import com.huaweicloud.sdk.core.auth.ICredential;
import com.huaweicloud.sdk.core.exception.ConnectionException;
import com.huaweicloud.sdk.core.exception.RequestTimeoutException;
import com.huaweicloud.sdk.core.exception.ServiceResponseException;

import com.huaweicloud.sdk.codeartsrepo.v4.region.CodeArtsRepoRegion;
import com.huaweicloud.sdk.codeartsrepo.v4.*;
import com.huaweicloud.sdk.codeartsrepo.v4.model.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;


import javax.annotation.PostConstruct;
import java.io.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 华为云代码仓库客户端实现
 * 使用华为云SDK实现从华为云DevCloud平台下载代码仓库的功能
 *
 * 主要功能：
 * 1. 初始化华为云SDK客户端
 * 2. 获取仓库信息（SSH地址等）
 * 3. 使用Git克隆代码仓库到本地
 * 4. 查询分支最近 N 次 commit 及文件 diff（用于影响分析）
 */
@Service
@Slf4j
public class HuaweiCloudClientImpl implements HuaweiCloudClient {

    @Value("${huawei.cloud.secretAccessKey}")
    private String secretKey;

    @Value("${huawei.cloud.accessKeyId}")
    private String accessKey;

    private CodeArtsRepoClient client;

    /**
     * 初始化华为云SDK客户端
     * 在Spring容器创建Bean后自动调用
     * 配置AK/SK凭证和区域信息
     */
    @PostConstruct
    public void init() {
        log.info("Initializing Huawei Cloud client...");
        ICredential auth = new BasicCredentials()
                .withAk(accessKey)
                .withSk(secretKey);

        client = CodeArtsRepoClient.newBuilder()
                .withCredential(auth)
                .withRegion(CodeArtsRepoRegion.valueOf("cn-east-3"))
                .build();
        log.info("Huawei Cloud client initialized.");
    }


    /**
     * 下载代码仓库到本地
     * 流程：
     * 1. 调用华为云API获取仓库信息（SSH地址）
     * 2. 使用Git工具克隆仓库到本地目录
     *
     * @param repositoryId 仓库ID
     * @param branch 分支名称
     * @param targetDirectory 目标目录
     * @return 下载后的仓库根目录文件对象
     */
    @Override
    public File downloadCodeRepository(String repositoryId, String branch, File targetDirectory) throws Exception {
        ShowRepositoryResponse response = getRepositoryInfo(Integer.valueOf(repositoryId));
        if (response == null) {
            return null;
        }

        String uri = response.getSshUrlToRepo();

        return GitUtil.initAndClone(uri, targetDirectory.getAbsolutePath(), branch);
    }

    /**
     * 获取仓库分支最近 N 次 commit（含文件 diff）
     * 流程：
     * 1. 调用 ListCommits API 获取 commit 列表（按时间降序）
     * 2. 对每个 commit，调用 ShowCommitDiffMetadata API 获取文件 diff
     * 3. 转换为 CommitInfo DTO 返回
     *
     * 注意：changedMethods 字段不在此方法填充，由调用方（GitDiffService）解析 diff 后填充
     *
     * @param repositoryId 仓库 ID
     * @param branch 分支名
     * @param limit 最多返回多少条 commit（1-100）
     * @param since 起始时间（可选，ISO 8601）
     * @param until 结束时间（可选，ISO 8601）
     */
    @Override
    public List<CommitInfo> listCommitsWithDiff(String repositoryId, String branch,
                                                 int limit, String since, String until) throws Exception {
        if (limit <= 0 || limit > 100) {
            limit = Math.max(1, Math.min(limit, 100));
        }

        // 1. 查询 commit 列表
        ListCommitsRequest listReq = new ListCommitsRequest()
                .withRepositoryId(Integer.valueOf(repositoryId))
                .withRefName(branch)
                .withLimit(limit)
                .withOffset(0)
                .withOrderByDate(true);  // 按时间降序

        if (since != null && !since.isEmpty()) {
            listReq.withSince(since);
        }
        if (until != null && !until.isEmpty()) {
            listReq.withUntil(until);
        }

        ListCommitsResponse listResp;
        try {
            listResp = client.listCommits(listReq);
        } catch (ConnectionException | RequestTimeoutException | ServiceResponseException e) {
            log.error("查询 commit 列表失败: repoId={}, branch={}, err={}",
                    repositoryId, branch, e.getMessage());
            throw new RuntimeException("查询 commit 列表失败: " + e.getMessage(), e);
        }

        if (listResp == null || listResp.getCommits() == null || listResp.getCommits().isEmpty()) {
            log.warn("未查询到 commit: repoId={}, branch={}", repositoryId, branch);
            return Collections.emptyList();
        }

        List<CommitDto> commitDtos = listResp.getCommits();
        log.info("查询到 {} 条 commit: repoId={}, branch={}", commitDtos.size(), repositoryId, branch);

        // 2. 对每个 commit 查询文件 diff
        List<CommitInfo> result = new ArrayList<>(commitDtos.size());
        for (CommitDto dto : commitDtos) {
            CommitInfo info = convertToCommitInfo(dto);

            try {
                List<FileDiff> fileDiffs = fetchCommitDiff(repositoryId, dto.getId());
                info.setDiffs(fileDiffs);
            } catch (Exception e) {
                // 单个 commit diff 查询失败不影响整体，记录 warning 继续
                log.warn("查询 commit diff 失败: commitId={}, err={}", dto.getId(), e.getMessage());
                info.setDiffs(Collections.emptyList());
            }

            result.add(info);
        }

        return result;
    }

    /**
     * 查询单个 commit 的文件 diff
     */
    private List<FileDiff> fetchCommitDiff(String repositoryId, String commitId) {
        ShowCommitDiffMetadataRequest req = new ShowCommitDiffMetadataRequest()
                .withRepositoryId(Integer.valueOf(repositoryId))
                .withSha(commitId);

        ShowCommitDiffMetadataResponse resp;
        try {
            resp = client.showCommitDiffMetadata(req);
        } catch (ConnectionException | RequestTimeoutException | ServiceResponseException e) {
            throw new RuntimeException("查询 commit diff 失败: " + e.getMessage(), e);
        }

        if (resp == null || resp.getDiffs() == null) {
            return Collections.emptyList();
        }

        List<FileDiff> result = new ArrayList<>(resp.getDiffs().size());
        for (DiffDto diffDto : resp.getDiffs()) {
            FileDiff fd = new FileDiff();
            fd.setOldPath(diffDto.getOldPath());
            fd.setNewPath(diffDto.getNewPath());
            fd.setDiff(diffDto.getDiff());
            fd.setNewFile(Boolean.TRUE.equals(diffDto.getNewFile()));
            fd.setDeletedFile(Boolean.TRUE.equals(diffDto.getDeletedFile()));
            fd.setRenamedFile(Boolean.TRUE.equals(diffDto.getRenamedFile()));
            fd.setAddedLines(diffDto.getAddedLines() != null ? diffDto.getAddedLines() : 0);
            fd.setRemovedLines(diffDto.getRemovedLines() != null ? diffDto.getRemovedLines() : 0);
            result.add(fd);
        }
        return result;
    }

    /**
     * CommitDto → CommitInfo 转换
     */
    private CommitInfo convertToCommitInfo(CommitDto dto) {
        CommitInfo info = new CommitInfo();
        info.setCommitId(dto.getId());
        info.setShortId(dto.getShortId());
        info.setTitle(dto.getTitle());
        info.setMessage(dto.getMessage());
        info.setAuthor(dto.getAuthorName());
        info.setAuthorEmail(dto.getAuthorEmail());
        info.setCommittedDate(dto.getCommittedDate());
        if (dto.getParentIds() != null) {
            info.setParentIds(new ArrayList<>(dto.getParentIds()));
        }
        return info;
    }


    private ShowRepositoryResponse getRepositoryInfo(Integer repositoryId) {

        ShowRepositoryRequest request = new ShowRepositoryRequest();
        request.withRepositoryId(repositoryId);
        try {
            return client.showRepository(request);
        } catch (ConnectionException e) {
            e.printStackTrace();
        } catch (RequestTimeoutException e) {
            e.printStackTrace();
        } catch (ServiceResponseException e) {
            e.printStackTrace();
            System.out.println(e.getHttpStatusCode());
            System.out.println(e.getRequestId());
            System.out.println(e.getErrorCode());
            System.out.println(e.getErrorMsg());
        }
        return null;
    }


}