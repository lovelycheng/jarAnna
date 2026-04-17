package com.example.jaranalyzer.cloud;

import java.io.File;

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

}

