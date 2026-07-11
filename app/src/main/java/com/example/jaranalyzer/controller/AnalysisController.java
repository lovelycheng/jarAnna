package com.example.jaranalyzer.controller;

import com.example.jaranalyzer.core.CoreService;
import com.example.jaranalyzer.model.dto.HttpInterfaceImpactDTO;
import com.example.jaranalyzer.model.dto.ImpactAnalysisDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * 代码分析控制器
 * 提供REST API接口用于代码仓库的分支差异分析和HTTP接口影响分析
 * 整个分析流程：接收请求 -> 下载代码 -> 打包 -> 解析JAR -> 保存数据 -> 分析差异
 */
@RestController
@RequestMapping("/api/analysis")
public class AnalysisController {

    private final CoreService coreService;

    @Autowired
    public AnalysisController(CoreService coreService) {
        this.coreService = coreService;
    }

    /**
     * POST接口：分析两个分支之间的代码差异
     * 该接口会先重新下载并分析两个分支的代码，然后进行差异对比
     * 
     * @param repositoryId 代码仓库ID，用于从华为云获取代码
     * @param sourceBranch 源分支（基准分支），作为对比的基准
     * @param targetBranch 目标分支（变更分支），与源分支进行对比
     * @return 包含新增、删除、变更方法以及受影响接口的详细分析结果
     */
    @PostMapping("/branch-diff")
    public ResponseEntity<ImpactAnalysisDTO> analyzeBranchDiff(
            @RequestParam String repositoryId,
            @RequestParam String sourceBranch,
            @RequestParam String targetBranch) throws Exception {

        coreService.analyzeCodeRepository(repositoryId, sourceBranch, "BOOT-INF/classes/com/smart", "com.smart.cnec.vehicle");
        coreService.analyzeCodeRepository(repositoryId, targetBranch, "BOOT-INF/classes/com/smart", "com.smart.cnec.vehicle");

        ImpactAnalysisDTO result = coreService.analyzeBranchDiff(repositoryId, sourceBranch, targetBranch);
        return ResponseEntity.ok(result);
    }

    /**
     * GET接口：查询已存在的分支差异分析结果
     * 该接口仅查询数据库中已有的分析结果，不会重新分析代码
     * 适用于已经通过POST接口完成分析，需要重复查看结果的场景
     * 
     * @param repositoryId 代码仓库ID
     * @param sourceBranch 源分支
     * @param targetBranch 目标分支
     * @return 已有的影响分析结果
     */
    @GetMapping("/branch-diff")
    public ResponseEntity<ImpactAnalysisDTO> analyzeBranchDiffGet(
            @RequestParam String repositoryId,
            @RequestParam String sourceBranch,
            @RequestParam String targetBranch) {
        
        ImpactAnalysisDTO result = coreService.analyzeBranchDiff(repositoryId, sourceBranch, targetBranch);
        return ResponseEntity.ok(result);
    }

    /**
     * POST接口：分析两个分支之间代码变更对HTTP接口的影响
     * 该接口会追踪从变更方法到HTTP接口的完整调用链
     * 
     * @param repositoryId 代码仓库ID
     * @param sourceBranch 源分支（基准分支）
     * @param targetBranch 目标分支（变更分支）
     * @return 包含受影响HTTP接口及其完整调用链的分析结果
     */
    @PostMapping("/http-interface-impact")
    public ResponseEntity<HttpInterfaceImpactDTO> analyzeHttpInterfaceImpact(
            @RequestParam String repositoryId,
            @RequestParam String sourceBranch,
            @RequestParam String targetBranch) throws Exception {

        coreService.analyzeCodeRepository(repositoryId, sourceBranch, "BOOT-INF/classes/com/smart", "com.smart.cnec.vehicle");
        coreService.analyzeCodeRepository(repositoryId, targetBranch, "BOOT-INF/classes/com/smart", "com.smart.cnec.vehicle");

        HttpInterfaceImpactDTO result = coreService.analyzeHttpInterfaceImpact(repositoryId, sourceBranch, targetBranch);
        return ResponseEntity.ok(result);
    }

    /**
     * GET接口：查询已存在的HTTP接口影响分析结果
     * 该接口仅查询数据库中已有的分析结果，不会重新分析代码
     * 适用于已经通过POST接口完成分析，需要重复查看结果的场景
     * @param repositoryId 代码仓库ID
     * @param sourceBranch 源分支
     * @param targetBranch 目标分支
     * @return 已有的HTTP接口影响分析结果
     */
    @GetMapping("/http-interface-impact")
    public ResponseEntity<HttpInterfaceImpactDTO> analyzeHttpInterfaceImpactGet(
            @RequestParam String repositoryId,
            @RequestParam String sourceBranch,
            @RequestParam String targetBranch) {

        HttpInterfaceImpactDTO result = coreService.analyzeHttpInterfaceImpact(repositoryId, sourceBranch, targetBranch);
        return ResponseEntity.ok(result);
    }

    /**
     * GET 接口：综合影响分析（快照对比 + merge commit 日志）
     *
     * 工作方式：
     * 1. 迭代开始时已创建 release JAR 的调用链快照（sourceVersion）
     * 2. 迭代结束时已创建 release JAR 的调用链快照（targetVersion）
     * 3. 本接口对比两个快照，找出三类变更：新增/删除/方法体变更
     * 4. 结合 release 分支最近 N 次 commit 的提交日志（来自华为云 API）
     * 5. 生成受影响的 HTTP/MQ 接口信息 + commit 上下文
     *
     * 前置条件：sourceVersion 和 targetVersion 对应的 JAR 已通过 analyzeCodeRepository 接口分析过
     *
     * @param repositoryId 代码仓库 ID
     * @param sourceVersion 基准版本号（迭代开始快照）
     * @param targetVersion 目标版本号（迭代结束快照）
     * @param branch release 分支名（用于查 commit）
     * @param commitLimit 最近 N 次 commit（1-100，默认 20，0 表示不查 commit）
     * @return 综合影响分析结果
     */
    @GetMapping("/impact")
    public ResponseEntity<ImpactAnalysisDTO> analyzeImpact(
            @RequestParam String repositoryId,
            @RequestParam String sourceVersion,
            @RequestParam String targetVersion,
            @RequestParam String branch,
            @RequestParam(defaultValue = "20") int commitLimit) {

        ImpactAnalysisDTO result = coreService.analyzeImpact(
                repositoryId, sourceVersion, targetVersion, branch, commitLimit);
        return ResponseEntity.ok(result);
    }

}
