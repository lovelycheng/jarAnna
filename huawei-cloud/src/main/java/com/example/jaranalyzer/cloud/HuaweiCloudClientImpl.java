package com.example.jaranalyzer.cloud;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.ZipUtil;
import com.example.jaranalyzer.utils.CommonUtils;
import com.huaweicloud.sdk.codeartsrepo.v4.model.DownloadArchiveRequest;
import com.huaweicloud.sdk.codeartsrepo.v4.model.DownloadArchiveResponse;
import com.huaweicloud.sdk.core.auth.BasicCredentials;
import com.huaweicloud.sdk.core.auth.ICredential;
import com.huaweicloud.sdk.core.exception.ConnectionException;
import com.huaweicloud.sdk.core.exception.RequestTimeoutException;
import com.huaweicloud.sdk.core.exception.ServiceResponseException;

import com.huaweicloud.sdk.core.auth.ICredential;
import com.huaweicloud.sdk.core.auth.BasicCredentials;
import com.huaweicloud.sdk.core.exception.ConnectionException;
import com.huaweicloud.sdk.core.exception.RequestTimeoutException;
import com.huaweicloud.sdk.core.exception.ServiceResponseException;
import com.huaweicloud.sdk.codeartsrepo.v4.region.CodeArtsRepoRegion;
import com.huaweicloud.sdk.codeartsrepo.v4.*;
import com.huaweicloud.sdk.codeartsrepo.v4.model.*;
import lombok.Value;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.archivers.ArchiveEntry;
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream;
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream;
import org.springframework.stereotype.Service;


import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
public class HuaweiCloudClientImpl implements HuaweiCloudClient {

    private String accessKey;
    private String secretKey;
    private String region = "cn-east-3";


    @Override
    public void init(String accessKey, String secretKey, String region) {
        this.accessKey = accessKey;
        this.secretKey = secretKey;
        this.region = region;
    }

    @Override
    public List<CodeRepository> getCodeRepositories(String projectId) {
        // 这里应该调用华为云DevCloud的API来获取代码仓列表
        // 由于没有实际的华为云SDK，这里返回空列表
        return new ArrayList<>();
    }

    @Override
    public File downloadCodeRepository(String repositoryId, String branch, File targetDirectory) throws Exception {
        // 这里应该调用华为云DevCloud的API来下载代码仓
        // 由于没有实际的华为云SDK，这里返回空列表
        ShowRepositoryResponse response = getRepositoryInfo(Integer.valueOf(repositoryId));
        if (response == null) {
            return null;
        }

        String uri = response.getSshUrlToRepo();

        return GitUtil.initAndClone(uri, targetDirectory.getAbsolutePath(), branch);
    }

    //{
    // "id": 7328337,
    // "description": "整车管理后台",
    // "name": "vehicle-admin-site",
    // "name_with_namespace": "e-Commence_ntt_kkgao00001 / vehicle-admin-site",
    // "path": "vehicle-admin-site",
    // "path_with_namespace": "e-Commence_ntt_kkgao00001/vehicle-admin-site",
    // "created_at": "2022-02-08T17:25:24.000+08:00",
    // "updated_at": "2022-10-18T17:19:59.000+08:00",
    // "archived": false,
    // "ssh_url_to_repo": "git@codehub.devcloud.cn-east-3.huaweicloud.com:e-Commence_ntt_kkgao00001/vehicle-admin-site.git",
    // "http_url_to_repo": "https://codehub.devcloud.cn-east-3.huaweicloud.com/e-Commence_ntt_kkgao00001/vehicle-admin-site.git",
    // "project_id": "6f744097761e49dfb2ef709cb2482d92",
    // "project_name": "eCommerce",
    // "develop_mode": "normal",
    // "moderation_result": true,
    // "default_branch": "release",
    // "license_url": null,
    // "license": null,
    // "star_count": 1,
    // "forks_count": 0,
    // "open_merge_requests_count": 0,
    // "last_activity_at": "2026-01-06T13:57:26.000+08:00",
    // "namespace": {
    //  "id": 7149449,
    //  "name": "e-Commence_ntt_kkgao00001",
    //  "path": "e-Commence_ntt_kkgao00001",
    //  "develop_mode": "normal",
    //  "kind": "group",
    //  "full_path": "e-Commence_ntt_kkgao00001",
    //  "full_name": null,
    //  "parent_id": null,
    //  "visibility_level": 20,
    //  "enable_file_control": null,
    //  "owner_id": null
    // },
    // "empty_repo": false,
    // "starred": false,
    // "visibility": "private",
    // "security_tag_code": null,
    // "security": "internal",
    // "owner": null,
    // "creator": {
    //  "id": 7105071,
    //  "name": "sdwy_yangzheng",
    //  "username": "783d2c6b0e5841978ec62c0dea174957",
    //  "state": "active",
    //  "service_license_status": null,
    //  "name_cn": "sdwy_yangzheng",
    //  "nick_name": "杨征",
    //  "tenant_name": "hw36181271",
    //  "error_message": null
    // },
    // "creator_id": 7105071,
    // "forked_from_repository": null,
    // "main_repository_language": [
    //  "Java",
    //  "#b07219"
    // ],
    // "statistics": null,
    // "branch_count": 308,
    // "tag_count": 71,
    // "member_count": 50,
    // "label_count": 0,
    // "import_status": "none",
    // "import_url": null,
    // "import_error": null,
    // "repo_type": "normal",
    // "only_allow_merge_if_pipeline_succeeds": false,
    // "only_allow_merge_if_all_discussions_are_resolved": true,
    // "printing_merge_request_link_enabled": true,
    // "merge_method": "merge",
    // "fork_network_repositories": [],
    // "permissions": {
    //  "project_access": {
    //   "access_level": 40,
    //   "notification_level": 3
    //  },
    //  "group_access": {
    //   "access_level": 50,
    //   "notification_level": 3
    //  }
    // },
    // "repository_type": null,
    // "uuid": "81d1386677e5492392a5cea6685cb011",
    // "ancestor_ids": [],
    // "ancestor_names": []
    //}
    private ShowRepositoryResponse getRepositoryInfo(Integer repositoryId) {
        ICredential auth = new BasicCredentials()
                .withAk(accessKey)
                .withSk(secretKey);

        CodeArtsRepoClient client = CodeArtsRepoClient.newBuilder()
                .withCredential(auth)
                .withRegion(CodeArtsRepoRegion.valueOf("cn-east-3"))
                .build();
        ShowRepositoryRequest request = new ShowRepositoryRequest();
        request.withRepositoryId(repositoryId);
        try {
            ShowRepositoryResponse response = client.showRepository(request);
            return response;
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


    @Override
    public boolean cloneCodeRepository(String repositoryUrl, String branch, File targetDirectory) {
        try {
            // 确保目标目录存在
            if (!targetDirectory.exists()) {
                CommonUtils.createDirectory(targetDirectory.getAbsolutePath());
            }

            // 构建Git克隆命令
            StringBuilder gitCommand = new StringBuilder("git clone");
            if (branch != null && !branch.isEmpty()) {
                gitCommand.append(" -b ").append(branch);
            }
            gitCommand.append(" ").append(repositoryUrl).append(" .");

            // 执行Git克隆命令
            Process process = CommonUtils.executeCommand(gitCommand.toString(), targetDirectory);
            int exitCode = process.waitFor();

            return exitCode == 0;
        } catch (IOException | InterruptedException e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public List<CommitHistory> getCommitHistory(String repositoryId, String branch, int limit) {
        // 这里应该调用华为云DevCloud的API来获取提交历史
        // 由于没有实际的华为云SDK，这里返回空列表
        return new ArrayList<>();
    }


    void testDeCompressTarGzip(File file, File targetDir) throws IOException {
        //解压文件
        Path source = file.toPath();
        //解压到哪
        Path target = targetDir.toPath();

        if (Files.notExists(source)) {
            throw new IOException("您要解压的文件不存在");
        }

        //InputStream输入流，以下四个流将tar.gz读取到内存并操作
        //BufferedInputStream缓冲输入流
        //GzipCompressorInputStream解压输入流
        //TarArchiveInputStream解tar包输入流
        try (InputStream fi = Files.newInputStream(source);
             BufferedInputStream bi = new BufferedInputStream(fi);
             GzipCompressorInputStream gzi = new GzipCompressorInputStream(bi);
             TarArchiveInputStream ti = new TarArchiveInputStream(gzi)) {

            ArchiveEntry entry;
            while ((entry = ti.getNextEntry()) != null) {

                //获取解压文件目录，并判断文件是否损坏
                Path newPath = zipSlipProtect(entry, target);

                if (entry.isDirectory()) {
                    //创建解压文件目录
                    Files.createDirectories(newPath);
                } else {
                    //再次校验解压文件目录是否存在
                    Path parent = newPath.getParent();
                    if (parent != null) {
                        if (Files.notExists(parent)) {
                            Files.createDirectories(parent);
                        }
                    }
                    // 将解压文件输入到TarArchiveInputStream，输出到磁盘newPath目录
                    Files.copy(ti, newPath, StandardCopyOption.REPLACE_EXISTING);

                }
            }
        }

    }

    //判断压缩文件是否被损坏，并返回该文件的解压目录
    private Path zipSlipProtect(ArchiveEntry entry, Path targetDir)
            throws IOException {

        Path targetDirResolved = targetDir.resolve(entry.getName());
        Path normalizePath = targetDirResolved.normalize();

        if (!normalizePath.startsWith(targetDir)) {
            throw new IOException("压缩文件已被损坏: " + entry.getName());
        }

        return normalizePath;
    }

}