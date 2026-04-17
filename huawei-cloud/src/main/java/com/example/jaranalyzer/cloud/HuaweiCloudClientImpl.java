package com.example.jaranalyzer.cloud;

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

/**
 * 华为云代码仓库客户端实现
 * 使用华为云SDK实现从华为云DevCloud平台下载代码仓库的功能
 * 
 * 主要功能：
 * 1. 初始化华为云SDK客户端
 * 2. 获取仓库信息（SSH地址等）
 * 3. 使用Git克隆代码仓库到本地
 */
@Service
@Slf4j
public class HuaweiCloudClientImpl implements HuaweiCloudClient {

    @Value("${huawei.cloud.secretAccessKey}")
    private String secretKey;

    @Value("${huawei.cloud.accessKeyId}")
    private String accessKey;

    private  CodeArtsRepoClient client;

    /**
     * 初始化华为云SDK客户端
     * 在Spring容器创建Bean后自动调用
     * 配置AK/SK凭证和区域信息
     */
    @PostConstruct
    public void init(){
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
        // 这里应该调用华为云DevCloud的API来下载代码仓
        // 由于没有实际的华为云SDK，这里返回空列表
        ShowRepositoryResponse response = getRepositoryInfo(Integer.valueOf(repositoryId));
        if (response == null) {
            return null;
        }

        String uri = response.getSshUrlToRepo();

        return GitUtil.initAndClone(uri, targetDirectory.getAbsolutePath(), branch);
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