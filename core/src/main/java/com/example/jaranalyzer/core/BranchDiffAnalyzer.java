package com.example.jaranalyzer.core;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.jaranalyzer.cloud.HuaweiCloudClient;
import com.example.jaranalyzer.database.mapper.ImpactAnalysisResultMapper;
import com.example.jaranalyzer.database.mapper.JarInfoMapper;
import com.example.jaranalyzer.database.mapper.MethodCallMapper;
import com.example.jaranalyzer.database.mapper.MethodInfoMapper;
import com.example.jaranalyzer.model.*;
import com.example.jaranalyzer.model.dto.CommitInfo;
import com.example.jaranalyzer.model.dto.HttpInterfaceImpactDTO;
import com.example.jaranalyzer.model.dto.ImpactAnalysisDTO;
import com.example.jaranalyzer.utils.CommonUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 分支差异分析器
 * 核心功能：
 * 1. 对比两个版本的调用链快照，找出新增、删除、方法体变更的方法
 * 2. 追踪变更方法的影响范围，找出受影响的 HTTP/MQ 接口
 * 3. 构建完整的调用链，从变更方法追溯到入口方法
 *
 * 变更检测方式：
 * - 新增方法：版本 B 有，版本 A 没有
 * - 删除方法：版本 A 有，版本 B 没有
 * - 方法体变更：两个版本都有相同签名，但 method_body_hash 不同（签名没变但实现改了）
 *
 * 入口识别方式：
 * - 查 method_info.entry_type = 'http_entry' 或 'mq_entry'
 * - 不再使用类名关键词判断
 *
 * 使用MyBatis-Plus的LambdaQueryWrapper进行数据库查询
 */
@Service
@Slf4j
public class BranchDiffAnalyzer {

    private final JarInfoMapper jarInfoMapper;
    private final MethodInfoMapper methodInfoMapper;
    private final MethodCallMapper methodCallMapper;
    private final ImpactAnalysisResultMapper impactAnalysisResultMapper;
    private final GitDiffService gitDiffService;
    private final HuaweiCloudClient huaweiCloudClient;

    @Autowired
    public BranchDiffAnalyzer(JarInfoMapper jarInfoMapper,
                              MethodInfoMapper methodInfoMapper,
                              MethodCallMapper methodCallMapper,
                              ImpactAnalysisResultMapper impactAnalysisResultMapper,
                              GitDiffService gitDiffService,
                              HuaweiCloudClient huaweiCloudClient) {
        this.jarInfoMapper = jarInfoMapper;
        this.methodInfoMapper = methodInfoMapper;
        this.methodCallMapper = methodCallMapper;
        this.impactAnalysisResultMapper = impactAnalysisResultMapper;
        this.gitDiffService = gitDiffService;
        this.huaweiCloudClient = huaweiCloudClient;
    }

    /**
     * 方法差异结果
     * 包含三类变更：新增、删除、方法体变更
     */
    private static class MethodDiff {
        final Set<String> addedMethods = new HashSet<>();
        final Set<String> removedMethods = new HashSet<>();
        final Set<String> bodyChangedMethods = new HashSet<>();

        Set<String> allChanged() {
            Set<String> all = new HashSet<>();
            all.addAll(addedMethods);
            all.addAll(removedMethods);
            all.addAll(bodyChangedMethods);
            return all;
        }
    }

    /**
     * 分析两个分支之间的代码差异
     *
     * 流程：
     * 1. 根据分支和仓库ID获取对应的版本号
     * 2. 获取两个版本的所有方法（含 method_body_hash）
     * 3. 计算三类变更：新增、删除、方法体变更
     * 4. 追踪每个变更方法影响的接口
     * 5. 保存分析结果到数据库
     *
     * @param repositoryId 代码仓库ID
     * @param sourceBranch 源分支（基准分支）
     * @param targetBranch 目标分支（变更分支）
     * @return 包含变更方法和受影响接口的完整分析结果
     */
    public ImpactAnalysisDTO analyzeBranchDiff(String repositoryId, String sourceBranch, String targetBranch) {
        String analysisId = CommonUtils.generateUUID();

        ImpactAnalysisDTO result = new ImpactAnalysisDTO();
        result.setAnalysisId(analysisId);
        result.setSourceBranch(sourceBranch);
        result.setTargetBranch(targetBranch);
        result.setRepositoryId(repositoryId);

        String sourceVersion = getVersion(repositoryId, sourceBranch);
        String targetVersion = getVersion(repositoryId, targetBranch);

        if (sourceVersion == null || targetVersion == null) {
            log.warn("无法找到分支对应的版本信息: sourceBranch={}, targetBranch={}", sourceBranch, targetBranch);
            return result;
        }

        MethodDiff diff = computeMethodDiff(sourceVersion, targetVersion);
        Set<String> changedMethods = diff.allChanged();

        log.info("分支差异分析: 新增={}, 删除={}, 方法体变更={}, 总变更={}",
                diff.addedMethods.size(), diff.removedMethods.size(),
                diff.bodyChangedMethods.size(), changedMethods.size());

        Map<String, Map<String, Integer>> affectedInterfaces = new HashMap<>();
        Set<String> allAffectedInterfaces = new HashSet<>();

        for (String changedMethod : changedMethods) {
            Map<String, Integer> interfaces = traceToHttpInterfaces(changedMethod, targetVersion);
            affectedInterfaces.put(changedMethod, interfaces);
            allAffectedInterfaces.addAll(interfaces.keySet());
        }

        buildResult(result, changedMethods, affectedInterfaces, allAffectedInterfaces, sourceVersion, targetVersion);

        saveAnalysisResults(analysisId, repositoryId, sourceBranch, targetBranch, changedMethods, affectedInterfaces);

        return result;
    }

    /**
     * 分析HTTP接口影响
     * 与analyzeBranchDiff不同，这个方法会追踪完整的调用链
     *
     * @param repositoryId 代码仓库ID
     * @param sourceBranch 源分支
     * @param targetBranch 目标分支
     * @return 包含受影响HTTP接口及其完整调用链的分析结果
     */
    public HttpInterfaceImpactDTO analyzeHttpInterfaceImpact(String repositoryId, String sourceBranch, String targetBranch) {
        String analysisId = CommonUtils.generateUUID();

        HttpInterfaceImpactDTO result = new HttpInterfaceImpactDTO();
        result.setAnalysisId(analysisId);
        result.setSourceBranch(sourceBranch);
        result.setTargetBranch(targetBranch);
        result.setRepositoryId(repositoryId);

        String sourceVersion = getVersion(repositoryId, sourceBranch);
        String targetVersion = getVersion(repositoryId, targetBranch);

        if (sourceVersion == null || targetVersion == null) {
            log.warn("无法找到分支对应的版本信息: sourceBranch={}, targetBranch={}", sourceBranch, targetBranch);
            return result;
        }

        MethodDiff diff = computeMethodDiff(sourceVersion, targetVersion);
        Set<String> changedMethods = diff.allChanged();

        log.info("HTTP接口影响分析: 新增={}, 删除={}, 方法体变更={}, 总变更={}",
                diff.addedMethods.size(), diff.removedMethods.size(),
                diff.bodyChangedMethods.size(), changedMethods.size());

        Map<String, List<HttpInterfaceImpactDTO.CallChainNode>> interfaceCallChains = new HashMap<>();

        for (String changedMethod : changedMethods) {
            Map<String, List<HttpInterfaceImpactDTO.CallChainNode>> chains = traceToHttpInterfacesWithChain(changedMethod, targetVersion);
            for (Map.Entry<String, List<HttpInterfaceImpactDTO.CallChainNode>> entry : chains.entrySet()) {
                String httpInterface = entry.getKey();
                List<HttpInterfaceImpactDTO.CallChainNode> chain = entry.getValue();

                if (!interfaceCallChains.containsKey(httpInterface)) {
                    interfaceCallChains.put(httpInterface, chain);
                }
            }
        }

        buildHttpInterfaceResult(result, interfaceCallChains, changedMethods, targetVersion);

        return result;
    }

    /**
     * 计算两个版本的方法差异
     * 三类变更：
     * - addedMethods：版本 B 有，版本 A 没有
     * - removedMethods：版本 A 有，版本 B 没有
     * - bodyChangedMethods：两版本都有，但 method_body_hash 不同
     *
     * @param sourceVersion 基准版本（迭代开始）
     * @param targetVersion 目标版本（迭代结束）
     * @return MethodDiff 包含三类变更
     */
    private MethodDiff computeMethodDiff(String sourceVersion, String targetVersion) {
        Map<String, MethodInfo> sourceMap = getMethodsByVersionWithHash(sourceVersion);
        Map<String, MethodInfo> targetMap = getMethodsByVersionWithHash(targetVersion);

        MethodDiff diff = new MethodDiff();

        // 新增方法
        for (String key : targetMap.keySet()) {
            if (!sourceMap.containsKey(key)) {
                diff.addedMethods.add(key);
            }
        }

        // 删除方法
        for (String key : sourceMap.keySet()) {
            if (!targetMap.containsKey(key)) {
                diff.removedMethods.add(key);
            }
        }

        // 方法体变更：两版本都有，但 hash 不同
        for (String key : sourceMap.keySet()) {
            if (targetMap.containsKey(key)) {
                MethodInfo s = sourceMap.get(key);
                MethodInfo t = targetMap.get(key);
                String sHash = s.getMethodBodyHash();
                String tHash = t.getMethodBodyHash();

                // 一边有 hash 一边没有（如从抽象方法变成具体方法），也算变更
                if (sHash == null ? tHash != null : !sHash.equals(tHash)) {
                    diff.bodyChangedMethods.add(key);
                }
            }
        }

        return diff;
    }

    /**
     * 综合影响分析：快照对比 + merge commit 日志
     *
     * 工作方式：
     * 1. 迭代开始时创建快照（sourceVersion）
     * 2. 迭代结束时创建快照（targetVersion）
     * 3. 对比两个快照，找出三类变更：新增、删除、方法体变更
     * 4. 获取 release 分支最近 N 次 commit 的 diff（来自华为云 API）
     * 5. 从 commit diff 解析变更方法，作为辅助验证
     * 6. 综合生成影响分析报告：受影响的 HTTP/MQ 接口 + commit 上下文
     *
     * @param repositoryId 仓库 ID
     * @param sourceVersion 基准版本号（迭代开始快照）
     * @param targetVersion 目标版本号（迭代结束快照）
     * @param branch release 分支名（用于查 commit）
     * @param commitLimit 最近 N 次 commit（1-100）
     * @return 综合影响分析结果
     */
    public ImpactAnalysisDTO analyzeImpact(String repositoryId,
                                           String sourceVersion,
                                           String targetVersion,
                                           String branch,
                                           int commitLimit) {
        String analysisId = CommonUtils.generateUUID();

        ImpactAnalysisDTO result = new ImpactAnalysisDTO();
        result.setAnalysisId(analysisId);
        result.setRepositoryId(repositoryId);
        result.setSourceVersion(sourceVersion);
        result.setTargetVersion(targetVersion);
        result.setSourceBranch(branch);
        result.setTargetBranch(branch);

        // ============ 1. 快照对比 ============
        MethodDiff diff = computeMethodDiff(sourceVersion, targetVersion);
        Set<String> changedMethods = diff.allChanged();

        result.setTotalAddedMethods(diff.addedMethods.size());
        result.setTotalRemovedMethods(diff.removedMethods.size());
        result.setTotalBodyChangedMethods(diff.bodyChangedMethods.size());
        result.setTotalChangedMethods(changedMethods.size());

        log.info("综合影响分析 - 快照对比: 新增={}, 删除={}, 方法体变更={}, 总变更={}",
                diff.addedMethods.size(), diff.removedMethods.size(),
                diff.bodyChangedMethods.size(), changedMethods.size());

        // ============ 2. 追踪受影响的 HTTP/MQ 接口 ============
        Map<String, Map<String, Integer>> affectedInterfaces = new HashMap<>();
        Set<String> allAffectedInterfaces = new HashSet<>();

        for (String changedMethod : changedMethods) {
            Map<String, Integer> interfaces = traceToHttpInterfaces(changedMethod, targetVersion);
            affectedInterfaces.put(changedMethod, interfaces);
            allAffectedInterfaces.addAll(interfaces.keySet());
        }

        result.setTotalAffectedInterfaces(allAffectedInterfaces.size());

        // ============ 3. 获取最近 N 次 commit（华为云 API）============
        List<CommitInfo> commits = fetchCommitsFromCloud(repositoryId, branch, commitLimit);

        // 解析每个 commit 的 diff，提取变更方法
        for (CommitInfo commit : commits) {
            Set<String> commitChangedMethods = gitDiffService.extractChangedMethodsFromFileDiffs(commit.getDiffs());
            commit.setChangedMethods(commitChangedMethods);
        }

        // ============ 4. 组装结果 ============
        // 4.1 变更方法 + 关联 commit
        List<ImpactAnalysisDTO.ChangedMethodImpact> changedMethodImpacts = new ArrayList<>();
        for (String changedMethod : changedMethods) {
            ImpactAnalysisDTO.ChangedMethodImpact impact = new ImpactAnalysisDTO.ChangedMethodImpact();
            impact.setFullMethodName(changedMethod);

            String[] parts = parseFullMethodName(changedMethod);
            impact.setClassName(parts[0]);
            impact.setMethodName(parts[1]);

            // 设置变更类型
            if (diff.addedMethods.contains(changedMethod)) {
                impact.setChangeType("added");
            } else if (diff.removedMethods.contains(changedMethod)) {
                impact.setChangeType("removed");
            } else {
                impact.setChangeType("body_changed");
            }

            // 关联 commit：如果该变更方法的 类名.方法名 出现在某个 commit 的 changedMethods 里
            String methodKey = parts[0] + "." + parts[1];
            for (CommitInfo commit : commits) {
                if (commit.getChangedMethods().contains(methodKey)) {
                    impact.getRelatedCommitIds().add(commit.getShortId() != null
                            ? commit.getShortId() : commit.getCommitId());
                }
            }

            // 受影响接口
            Map<String, Integer> interfaces = affectedInterfaces.getOrDefault(changedMethod, Collections.emptyMap());
            for (Map.Entry<String, Integer> entry : interfaces.entrySet()) {
                String iface = entry.getKey();
                int hop = entry.getValue();
                ImpactAnalysisDTO.AffectedInterface affectedInterface = new ImpactAnalysisDTO.AffectedInterface();
                affectedInterface.setFullMethodName(iface);

                String[] ifaceParts = parseFullMethodName(iface);
                affectedInterface.setClassName(ifaceParts[0]);
                affectedInterface.setInterfaceName(ifaceParts[1]);
                affectedInterface.setHttpMethod(inferHttpMethod(iface, targetVersion));
                affectedInterface.setCallDepth(hop);
                affectedInterface.setRiskLevel(hopToRiskLevel(hop));
                affectedInterface.setCrossPackage(isCrossPackage(changedMethod, iface));

                impact.getAffectedInterfaces().add(affectedInterface);
            }

            changedMethodImpacts.add(impact);
        }
        result.setChangedMethods(changedMethodImpacts);
        result.setAffectedInterfaces(new ArrayList<>(allAffectedInterfaces));

        // 4.2 commit 上下文
        List<ImpactAnalysisDTO.CommitContext> commitContexts = commits.stream()
                .map(this::convertToCommitContext)
                .collect(Collectors.toList());
        result.setCommits(commitContexts);

        // ============ 5. 保存分析结果 ============
        saveAnalysisResults(analysisId, repositoryId, branch, branch, changedMethods, affectedInterfaces);

        log.info("综合影响分析完成: 变更方法={}, 受影响接口={}, commit 上下文={}",
                changedMethods.size(), allAffectedInterfaces.size(), commits.size());

        return result;
    }

    /**
     * 从华为云获取最近 N 次 commit（含 diff）
     * 如果华为云 API 不可用或失败，返回空列表，不影响快照对比结果
     */
    private List<CommitInfo> fetchCommitsFromCloud(String repositoryId, String branch, int commitLimit) {
        if (commitLimit <= 0) {
            return Collections.emptyList();
        }

        try {
            return huaweiCloudClient.listCommitsWithDiff(repositoryId, branch, commitLimit, null, null);
        } catch (Exception e) {
            log.warn("获取华为云 commit 失败，跳过 commit 上下文: repoId={}, branch={}, err={}",
                    repositoryId, branch, e.getMessage());
            return Collections.emptyList();
        }
    }

    /**
     * CommitInfo → CommitContext 转换
     */
    private ImpactAnalysisDTO.CommitContext convertToCommitContext(CommitInfo commit) {
        ImpactAnalysisDTO.CommitContext ctx = new ImpactAnalysisDTO.CommitContext();
        ctx.setCommitId(commit.getCommitId());
        ctx.setShortId(commit.getShortId());
        ctx.setTitle(commit.getTitle());
        ctx.setMessage(commit.getMessage());
        ctx.setAuthor(commit.getAuthor());
        ctx.setAuthorEmail(commit.getAuthorEmail());
        ctx.setCommittedDate(commit.getCommittedDate());
        ctx.setMergeCommit(commit.isMergeCommit());
        ctx.setChangedFileCount(commit.getDiffs() != null ? commit.getDiffs().size() : 0);
        ctx.setChangedMethods(new ArrayList<>(commit.getChangedMethods()));
        return ctx;
    }

    /**
     * 根据仓库ID和分支获取最新的版本号
     * 使用LambdaQueryWrapper进行条件查询，按分析时间降序取第一条
     */
    private String getVersion(String repositoryId, String branch) {
        LambdaQueryWrapper<JarInfo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(JarInfo::getSourceRepo, repositoryId)
               .eq(JarInfo::getSourceBranch, branch)
               .orderByDesc(JarInfo::getAnalyzeTime)
               .last("LIMIT 1");
        
        JarInfo jarInfo = jarInfoMapper.selectOne(wrapper);
        return jarInfo != null ? jarInfo.getVersion() : null;
    }

    /**
     * 获取指定版本的所有方法（含 method_body_hash）
     * key = 完整方法标识（类名.方法名+描述符），value = MethodInfo
     */
    private Map<String, MethodInfo> getMethodsByVersionWithHash(String version) {
        LambdaQueryWrapper<MethodInfo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MethodInfo::getVersion, version)
               .select(MethodInfo::getFullClassName, MethodInfo::getMethodName,
                       MethodInfo::getSignature, MethodInfo::getMethodBodyHash,
                       MethodInfo::getEntryType, MethodInfo::getAnnotations);

        List<MethodInfo> methods = methodInfoMapper.selectList(wrapper);
        return methods.stream()
                .collect(Collectors.toMap(
                        m -> m.getFullClassName() + "." + m.getMethodName() + m.getSignature(),
                        m -> m,
                        (a, b) -> a));
    }

    /**
     * 追踪方法到HTTP接口的调用路径（不包含完整调用链）
     * 使用BFS广度优先搜索，从变更方法开始向上遍历所有调用者
     * 直到找到HTTP接口方法（通常是Controller层的public非静态方法）
     *
     * BFS 同时沿两条边追踪：
     * 1. CALLS 边（谁调用了变更方法）—— 通过 findCallers
     * 2. INHERITS/IMPLEMENTS 边（谁重写了变更方法）—— 通过 findOverriders
     *
     * @return Map<入口方法全名, BFS hop 深度>，hop=0 表示变更方法本身就是入口
     */
    private Map<String, Integer> traceToHttpInterfaces(String changedMethod, String version) {
        Map<String, Integer> visited = new HashMap<>();
        Map<String, Integer> interfaces = new LinkedHashMap<>();
        Queue<String> queue = new LinkedList<>();

        queue.offer(changedMethod);
        visited.put(changedMethod, 0);

        // 变更方法自身就是 HTTP/MQ 入口时，直接作为 critical（hop=0）受影响接口
        // 例如新增了一个 Controller 方法，它本身就是入口
        if (isHttpInterfaceMethod(changedMethod, version)) {
            interfaces.put(changedMethod, 0);
        }

        while (!queue.isEmpty()) {
            String currentMethod = queue.poll();
            int currentHop = visited.get(currentMethod);

            // 1. 沿 CALLS 边向上找调用者
            List<String> callers = findCallers(currentMethod, version);
            for (String caller : callers) {
                if (visited.containsKey(caller)) {
                    continue;
                }
                visited.put(caller, currentHop + 1);

                if (isHttpInterfaceMethod(caller, version)) {
                    interfaces.put(caller, currentHop + 1);
                } else {
                    queue.offer(caller);
                }
            }

            // 2. 沿 INHERITS/IMPLEMENTS 边找重写方法（子类重写了父类方法）
            // 这样改父类方法时，能追踪到子类重写方法及其调用者
            List<String> overriders = findOverriders(currentMethod, version);
            for (String overrider : overriders) {
                if (visited.containsKey(overrider)) {
                    continue;
                }
                visited.put(overrider, currentHop + 1);

                if (isHttpInterfaceMethod(overrider, version)) {
                    interfaces.put(overrider, currentHop + 1);
                } else {
                    queue.offer(overrider);
                }
            }
        }

        return interfaces;
    }

    /**
     * 追踪方法到HTTP接口的完整调用链（包含每个节点的信息）
     * 与traceToHttpInterfaces不同，这个方法会记录完整的调用路径
     */
    private Map<String, List<HttpInterfaceImpactDTO.CallChainNode>> traceToHttpInterfacesWithChain(
            String changedMethod, String version) {
        
        Map<String, List<HttpInterfaceImpactDTO.CallChainNode>> result = new HashMap<>();
        Map<String, List<HttpInterfaceImpactDTO.CallChainNode>> visited = new HashMap<>();
        
        Queue<ChainNode> queue = new LinkedList<>();
        List<HttpInterfaceImpactDTO.CallChainNode> initialChain = new ArrayList<>();
        HttpInterfaceImpactDTO.CallChainNode startNode = createChainNode(changedMethod, 0);
        initialChain.add(startNode);
        queue.offer(new ChainNode(changedMethod, initialChain));
        visited.put(changedMethod, initialChain);

        while (!queue.isEmpty()) {
            ChainNode current = queue.poll();
            
            List<String> callers = findCallers(current.methodName, version);
            
            for (String caller : callers) {
                if (visited.containsKey(caller)) {
                    continue;
                }
                
                List<HttpInterfaceImpactDTO.CallChainNode> newChain = new ArrayList<>(current.chain);
                HttpInterfaceImpactDTO.CallChainNode callerNode = createChainNode(caller, current.chain.size());
                newChain.add(callerNode);
                visited.put(caller, newChain);
                
                if (isHttpInterfaceMethod(caller, version)) {
                    result.put(caller, newChain);
                } else {
                    queue.offer(new ChainNode(caller, newChain));
                }
            }
        }

        return result;
    }

    /**
     * 创建调用链节点
     */
    private HttpInterfaceImpactDTO.CallChainNode createChainNode(String fullMethodName, int depth) {
        HttpInterfaceImpactDTO.CallChainNode node = new HttpInterfaceImpactDTO.CallChainNode();
        node.setFullMethodName(fullMethodName);
        node.setDepth(depth);
        
        String[] parts = parseFullMethodName(fullMethodName);
        node.setClassName(parts[0]);
        node.setMethodName(parts[1]);
        
        return node;
    }

    /**
     * 查找调用了指定方法的所有方法（调用者）
     * 通过MethodCall表中的calleeFullMethod字段查询
     * 只查 CALLS 类型的边（VIRTUAL/STATIC/SPECIAL/INTERFACE/DYNAMIC），
     * 排除 INHERITS/IMPLEMENTS 边（那些是类级别的继承关系，caller 存的是类名不是方法名）
     */
    private List<String> findCallers(String fullMethodName, String version) {
        LambdaQueryWrapper<MethodCall> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MethodCall::getCalleeFullMethod, fullMethodName)
               .eq(MethodCall::getVersion, version)
               .notIn(MethodCall::getCallType, Arrays.asList("INHERITS", "IMPLEMENTS"))
               .select(MethodCall::getCallerFullMethod);

        List<MethodCall> calls = methodCallMapper.selectList(wrapper);
        return calls.stream()
                .map(MethodCall::getCallerFullMethod)
                .distinct()
                .collect(Collectors.toList());
    }

    /**
     * 查找重写了指定方法的子类方法（沿 INHERITS/IMPLEMENTS 边）
     *
     * method_call 表中 INHERITS/IMPLEMENTS 边的存储格式：
     * - caller_full_method = 子类名（如 com.example.ChildClass）
     * - callee_full_method = 父类名（如 com.example.ParentClass）
     * - call_type = "INHERITS" 或 "IMPLEMENTS"
     *
     * 本方法的逻辑：
     * 1. 从 fullMethodName 解析出父类名和方法名+签名
     * 2. 查 method_call 表：callee = 父类名 且 callType IN (INHERITS, IMPLEMENTS) → 得到子类列表
     * 3. 查 method_info 表：子类中是否有同名同签名方法 → 返回子类的对应方法全名
     *
     * @param fullMethodName 父类方法全名（com.example.ParentClass.foo(ILjava/lang/String;)V）
     * @param version 版本号
     * @return 重写方法的全名列表
     */
    private List<String> findOverriders(String fullMethodName, String version) {
        if (fullMethodName == null || !fullMethodName.contains(".")) {
            return Collections.emptyList();
        }

        // 解析类名和方法名+签名
        // fullMethodName 格式：com.example.ParentClass.foo(ILjava/lang/String;)V
        int parenIdx = fullMethodName.indexOf('(');
        String beforeParen = parenIdx > 0 ? fullMethodName.substring(0, parenIdx) : fullMethodName;
        String methodSignature = parenIdx > 0 ? fullMethodName.substring(parenIdx) : "";
        int lastDot = beforeParen.lastIndexOf('.');
        if (lastDot < 0) return Collections.emptyList();

        String parentClassName = beforeParen.substring(0, lastDot);
        String methodName = beforeParen.substring(lastDot + 1);

        // 1. 查 INHERITS/IMPLEMENTS 边，找到所有子类
        LambdaQueryWrapper<MethodCall> inheritWrapper = new LambdaQueryWrapper<>();
        inheritWrapper.eq(MethodCall::getCalleeFullMethod, parentClassName)
                      .eq(MethodCall::getVersion, version)
                      .in(MethodCall::getCallType, Arrays.asList("INHERITS", "IMPLEMENTS"))
                      .select(MethodCall::getCallerFullMethod);

        List<MethodCall> inheritEdges = methodCallMapper.selectList(inheritWrapper);
        if (inheritEdges.isEmpty()) {
            return Collections.emptyList();
        }

        // 2. 在子类中查找同名同签名方法
        List<String> childClasses = inheritEdges.stream()
                .map(MethodCall::getCallerFullMethod)
                .distinct()
                .collect(Collectors.toList());

        LambdaQueryWrapper<MethodInfo> methodWrapper = new LambdaQueryWrapper<>();
        methodWrapper.in(MethodInfo::getFullClassName, childClasses)
                     .eq(MethodInfo::getMethodName, methodName)
                     .eq(MethodInfo::getSignature, methodSignature)
                     .eq(MethodInfo::getVersion, version)
                     .select(MethodInfo::getFullClassName, MethodInfo::getMethodName,
                             MethodInfo::getSignature);

        List<MethodInfo> overriders = methodInfoMapper.selectList(methodWrapper);
        return overriders.stream()
                .map(m -> m.getFullClassName() + "." + m.getMethodName() + m.getSignature())
                .collect(Collectors.toList());
    }

    /**
     * BFS hop 深度映射到风险级别
     * hop=0 → critical（变更方法本身就是入口）
     * hop=1 → high（入口直接调用了变更方法）
     * hop=2 → medium（隔了一层）
     * hop≥3 → low（间接影响）
     */
    private String hopToRiskLevel(int hop) {
        if (hop <= 0) return "critical";
        if (hop == 1) return "high";
        if (hop == 2) return "medium";
        return "low";
    }

    /**
     * 判断变更方法和入口方法是否跨包
     * 比较两个方法全名的类名部分，提取包名进行比较
     */
    private boolean isCrossPackage(String changedMethod, String interfaceMethod) {
        String changedPackage = extractPackageName(changedMethod);
        String interfacePackage = extractPackageName(interfaceMethod);
        return !changedPackage.equals(interfacePackage);
    }

    /**
     * 从方法全名提取包名
     * 如 com.example.Foo.bar()V → com.example
     */
    private String extractPackageName(String fullMethodName) {
        if (fullMethodName == null) return "";
        int parenIdx = fullMethodName.indexOf('(');
        String beforeParen = parenIdx > 0 ? fullMethodName.substring(0, parenIdx) : fullMethodName;
        int lastDot = beforeParen.lastIndexOf('.');
        if (lastDot <= 0) return "";
        String className = beforeParen.substring(0, lastDot);
        int pkgEnd = className.lastIndexOf('.');
        return pkgEnd > 0 ? className.substring(0, pkgEnd) : "";
    }

    /**
     * 判断方法是否是 HTTP/MQ 接口方法
     * 基于 method_info.entry_type 字段判断（http_entry / mq_entry）
     * 不再使用类名关键词判断
     */
    private boolean isHttpInterfaceMethod(String fullMethodName, String version) {
        if (fullMethodName == null || !fullMethodName.contains(".")) {
            return false;
        }

        // 解析类名和方法名
        // fullMethodName 格式：com.example.Foo.bar(ILjava/lang/String;)V
        int parenIdx = fullMethodName.indexOf('(');
        String beforeParen = parenIdx > 0 ? fullMethodName.substring(0, parenIdx) : fullMethodName;
        int lastDot = beforeParen.lastIndexOf('.');
        if (lastDot < 0) return false;

        String className = beforeParen.substring(0, lastDot);
        String methodName = beforeParen.substring(lastDot + 1);

        LambdaQueryWrapper<MethodInfo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MethodInfo::getFullClassName, className)
               .eq(MethodInfo::getMethodName, methodName)
               .eq(MethodInfo::getVersion, version)
               .in(MethodInfo::getEntryType, "http_entry", "mq_entry")
               .last("LIMIT 1");

        MethodInfo method = methodInfoMapper.selectOne(wrapper);
        return method != null;
    }

    /**
     * 从方法注解推断 HTTP 方法类型
     * 解析 annotations JSON，找 @GetMapping/@PostMapping 等注解
     * 如果是 MQ 入口，返回 "MQ"
     * 默认返回 "POST"
     */
    private String inferHttpMethod(String fullMethodName, String version) {
        if (fullMethodName == null) return "POST";

        // 解析类名和方法名
        int parenIdx = fullMethodName.indexOf('(');
        String beforeParen = parenIdx > 0 ? fullMethodName.substring(0, parenIdx) : fullMethodName;
        int lastDot = beforeParen.lastIndexOf('.');
        if (lastDot < 0) return "POST";

        String className = beforeParen.substring(0, lastDot);
        String methodName = beforeParen.substring(lastDot + 1);

        LambdaQueryWrapper<MethodInfo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MethodInfo::getFullClassName, className)
               .eq(MethodInfo::getMethodName, methodName)
               .eq(MethodInfo::getVersion, version)
               .select(MethodInfo::getAnnotations, MethodInfo::getEntryType)
               .last("LIMIT 1");

        MethodInfo method = methodInfoMapper.selectOne(wrapper);
        if (method == null) return "POST";

        // MQ 入口
        if ("mq_entry".equals(method.getEntryType())) {
            return "MQ";
        }

        String annotations = method.getAnnotations();
        if (annotations == null || annotations.isEmpty()) return "POST";

        // annotations JSON 格式：[{"type":"org.springframework...GetMapping","value":["/path"]}, ...]
        // 用 contains 简单匹配（JSON 结构固定，不会误判）
        if (annotations.contains("GetMapping")) return "GET";
        if (annotations.contains("PostMapping")) return "POST";
        if (annotations.contains("PutMapping")) return "PUT";
        if (annotations.contains("DeleteMapping")) return "DELETE";
        if (annotations.contains("PatchMapping")) return "PATCH";
        // 兼容 @RequestMapping(method = RequestMethod.GET)
        if (annotations.contains("RequestMapping")) {
            if (annotations.contains("GET")) return "GET";
            if (annotations.contains("POST")) return "POST";
            if (annotations.contains("PUT")) return "PUT";
            if (annotations.contains("DELETE")) return "DELETE";
        }
        return "POST";
    }

    /**
     * 构建ImpactAnalysisDTO结果对象
     * 将变更方法和受影响接口组装成DTO返回
     */
    private void buildResult(ImpactAnalysisDTO result, Set<String> changedMethods,
                            Map<String, Map<String, Integer>> affectedInterfaces,
                            Set<String> allAffectedInterfaces,
                            String sourceVersion, String targetVersion) {

        List<ImpactAnalysisDTO.ChangedMethodImpact> changedMethodImpacts = new ArrayList<>();

        for (String changedMethod : changedMethods) {
            ImpactAnalysisDTO.ChangedMethodImpact impact = new ImpactAnalysisDTO.ChangedMethodImpact();
            impact.setFullMethodName(changedMethod);

            String[] parts = parseFullMethodName(changedMethod);
            impact.setClassName(parts[0]);
            impact.setMethodName(parts[1]);

            Map<String, Integer> interfaces = affectedInterfaces.getOrDefault(changedMethod, Collections.emptyMap());
            for (Map.Entry<String, Integer> entry : interfaces.entrySet()) {
                String iface = entry.getKey();
                int hop = entry.getValue();
                ImpactAnalysisDTO.AffectedInterface affectedInterface = new ImpactAnalysisDTO.AffectedInterface();
                affectedInterface.setFullMethodName(iface);

                String[] ifaceParts = parseFullMethodName(iface);
                affectedInterface.setClassName(ifaceParts[0]);
                affectedInterface.setInterfaceName(ifaceParts[1]);
                affectedInterface.setHttpMethod(inferHttpMethod(iface, targetVersion));
                affectedInterface.setCallDepth(hop);
                affectedInterface.setRiskLevel(hopToRiskLevel(hop));
                affectedInterface.setCrossPackage(isCrossPackage(changedMethod, iface));

                impact.getAffectedInterfaces().add(affectedInterface);
            }

            changedMethodImpacts.add(impact);
        }

        result.setChangedMethods(changedMethodImpacts);
        result.setAffectedInterfaces(new ArrayList<>(allAffectedInterfaces));
        result.setTotalChangedMethods(changedMethods.size());
        result.setTotalAffectedInterfaces(allAffectedInterfaces.size());
    }

    /**
     * 构建HttpInterfaceImpactDTO结果对象
     * 包含完整的调用链信息
     */
    private void buildHttpInterfaceResult(HttpInterfaceImpactDTO result,
                                         Map<String, List<HttpInterfaceImpactDTO.CallChainNode>> interfaceCallChains,
                                         Set<String> changedMethods,
                                         String version) {
        
        List<HttpInterfaceImpactDTO.HttpInterfaceChange> httpInterfaceChanges = new ArrayList<>();
        
        for (Map.Entry<String, List<HttpInterfaceImpactDTO.CallChainNode>> entry : interfaceCallChains.entrySet()) {
            String httpInterface = entry.getKey();
            List<HttpInterfaceImpactDTO.CallChainNode> chain = entry.getValue();
            
            HttpInterfaceImpactDTO.HttpInterfaceChange change = new HttpInterfaceImpactDTO.HttpInterfaceChange();
            change.setFullMethodName(httpInterface);
            
            String[] parts = parseFullMethodName(httpInterface);
            change.setClassName(parts[0]);
            change.setMethodName(parts[1]);
            change.setHttpMethod(inferHttpMethod(httpInterface, version));
            
            for (HttpInterfaceImpactDTO.CallChainNode node : chain) {
                if (!node.getFullMethodName().equals(httpInterface)) {
                    change.getChangedMethods().add(node.getFullMethodName());
                }
            }
            
            change.setCallChain(chain);
            
            httpInterfaceChanges.add(change);
        }
        
        httpInterfaceChanges.sort(Comparator.comparing(HttpInterfaceImpactDTO.HttpInterfaceChange::getClassName)
                .thenComparing(HttpInterfaceImpactDTO.HttpInterfaceChange::getMethodName));
        
        result.setAffectedHttpInterfaces(httpInterfaceChanges);
        result.setTotalAffectedHttpInterfaces(httpInterfaceChanges.size());
    }

    /**
     * 解析完整方法名，返回类名和方法名
     */
    private String[] parseFullMethodName(String fullMethodName) {
        int lastDot = fullMethodName.lastIndexOf(".");
        if (lastDot > 0) {
            String className = fullMethodName.substring(0, lastDot);
            String methodName = fullMethodName.substring(lastDot + 1);
            return new String[]{className, methodName};
        }
        return new String[]{"", fullMethodName};
    }

    /**
     * 保存影响分析结果到数据库
     * 将每个变更方法及其影响的接口关系存入ImpactAnalysisResult表
     */
    private void saveAnalysisResults(String analysisId, String repositoryId,
                                    String sourceBranch, String targetBranch,
                                    Set<String> changedMethods,
                                    Map<String, Map<String, Integer>> affectedInterfaces) {

        List<ImpactAnalysisResult> results = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();

        for (String changedMethod : changedMethods) {
            Map<String, Integer> interfaces = affectedInterfaces.getOrDefault(changedMethod, Collections.emptyMap());
            
            if (interfaces.isEmpty()) {
                ImpactAnalysisResult r = new ImpactAnalysisResult();
                r.setAnalysisId(analysisId);
                r.setRepositoryId(repositoryId);
                r.setSourceBranch(sourceBranch);
                r.setTargetBranch(targetBranch);
                r.setChangedMethod(changedMethod);
                r.setAffectedMethod(null);
                r.setAffectedInterface(null);
                r.setCallChain(changedMethod);
                r.setImpactLevel(1);
                r.setAnalysisTime(now);
                results.add(r);
            } else {
                for (String iface : interfaces.keySet()) {
                    ImpactAnalysisResult r = new ImpactAnalysisResult();
                    r.setAnalysisId(analysisId);
                    r.setRepositoryId(repositoryId);
                    r.setSourceBranch(sourceBranch);
                    r.setTargetBranch(targetBranch);
                    r.setChangedMethod(changedMethod);
                    r.setAffectedMethod(null);
                    r.setAffectedInterface(iface);
                    r.setCallChain(changedMethod + " -> " + iface);
                    r.setImpactLevel(2);
                    r.setAnalysisTime(now);
                    results.add(r);
                }
            }
        }
        
        for (ImpactAnalysisResult r : results) {
            impactAnalysisResultMapper.insert(r);
        }
        
        log.info("保存影响分析结果: analysisId={}, 结果数量={}", analysisId, results.size());
    }

    /**
     * 内部类，用于BFS追踪调用链时保存中间状态
     */
    private static class ChainNode {
        String methodName;
        List<HttpInterfaceImpactDTO.CallChainNode> chain;
        
        ChainNode(String methodName, List<HttpInterfaceImpactDTO.CallChainNode> chain) {
            this.methodName = methodName;
            this.chain = chain;
        }
    }

    /**
     * 使用Git Diff分析两个分支之间的代码差异
     * 
     * <p>这是新的分析方法，直接通过git命令获取差异，不需要先打包JAR。
     * 相比传统的全量分析方法，这种方式更快速、更精确。
     * 
     * <h3>核心优势</h3>
     * <ul>
     *   <li><b>速度快</b>：直接使用git diff，不需要打包和解析字节码</li>
     *   <li><b>更精确</b>：直接分析源代码差异，避免字节码解析的误差</li>
     *   <li><b>更轻量</b>：不需要生成和处理大型JAR文件</li>
     * </ul>
     * 
     * <h3>前置条件</h3>
     * <p>必须先通过{@link CoreService#analyzeCodeRepository}分析基准分支，
     * 生成方法调用关系数据，存储在数据库中。Git Diff分析依赖这些数据进行调用链追踪。
     * 
     * <h3>执行流程</h3>
     * <ol>
     *   <li>执行git fetch更新远程分支信息</li>
     *   <li>使用git diff获取修改的文件列表</li>
     *   <li>获取每个文件的diff内容</li>
     *   <li>解析diff内容，提取修改的方法签名</li>
     *   <li>根据方法签名查询数据库获取完整方法信息</li>
     *   <li>使用BFS算法追踪每个变更方法影响的HTTP接口</li>
     *   <li>保存分析结果到数据库</li>
     * </ol>
     * 
     * <h3>使用示例</h3>
     * <pre>{@code
     * // 1. 先分析基准分支（生成方法调用关系数据）
     * coreService.analyzeCodeRepository(repositoryId, sourceBranch, "BOOT-INF/classes", "com.smart");
     * 
     * // 2. 使用Git Diff分析分支差异
     * ImpactAnalysisDTO result = branchDiffAnalyzer.analyzeBranchDiffWithGit(
     *     repositoryPath,
     *     repositoryId,
     *     sourceBranch,
     *     targetBranch,
     *     version
     * );
     * }</pre>
     * 
     * <h3>与传统方法对比</h3>
     * <table border="1">
     *   <tr>
     *     <th>对比项</th>
     *     <th>传统方法（analyzeBranchDiff）</th>
     *     <th>Git Diff方法（analyzeBranchDiffWithGit）</th>
     *   </tr>
     *   <tr>
     *     <td>前置步骤</td>
     *     <td>需要分析两个分支的JAR包</td>
     *     <td>只需分析基准分支</td>
     *   </tr>
     *   <tr>
     *     <td>差异获取</td>
     *     <td>全量数据比较</td>
     *     <td>git diff增量获取</td>
     *   </tr>
     *   <tr>
     *     <td>速度</td>
     *     <td>较慢（需要打包、解析）</td>
     *     <td>快（直接获取差异）</td>
     *   </tr>
     * </table>
     * 
     * @param repositoryPath 仓库本地路径，必须是git仓库的根目录
     * @param repositoryId 代码仓库ID，用于关联分析结果
     * @param sourceBranch 源分支（基准分支），可以是本地分支或远程分支
     * @param targetBranch 目标分支（变更分支），可以是本地分支或远程分支
     * @param version 分析版本号，用于查询数据库中的方法调用关系（基准分支的版本号）
     * @return 包含变更方法和受影响接口的完整分析结果
     * @see GitDiffService
     * @see CoreService#analyzeBranchDiffWithGit
     */
    public ImpactAnalysisDTO analyzeBranchDiffWithGit(String repositoryPath, String repositoryId,
                                                      String sourceBranch, String targetBranch, String version) {
        String analysisId = CommonUtils.generateUUID();
        
        ImpactAnalysisDTO result = new ImpactAnalysisDTO();
        result.setAnalysisId(analysisId);
        result.setSourceBranch(sourceBranch);
        result.setTargetBranch(targetBranch);
        result.setRepositoryId(repositoryId);

        try {
            log.info("开始Git Diff分析: repositoryPath={}, sourceBranch={}, targetBranch={}", 
                    repositoryPath, sourceBranch, targetBranch);
            
            gitDiffService.fetchRemote(repositoryPath);
            
            List<GitDiffService.FileDiffInfo> modifiedFiles = gitDiffService.getModifiedFilesWithPaths(
                    repositoryPath, sourceBranch, targetBranch);
            
            log.info("获取到修改的文件数量: {}", modifiedFiles.size());
            
            Set<String> changedMethods = new HashSet<>();
            
            for (GitDiffService.FileDiffInfo fileInfo : modifiedFiles) {
                try {
                    String diffContent = gitDiffService.getFileDiff(
                            repositoryPath, sourceBranch, targetBranch, fileInfo.getRelativePath());
                    
                    Set<String> methods = gitDiffService.extractModifiedMethods(diffContent);
                    
                    Set<String> fullMethodNames = findFullMethodNames(fileInfo, methods, version);
                    changedMethods.addAll(fullMethodNames);
                    
                } catch (Exception e) {
                    log.warn("分析文件差异失败: {}, 错误: {}", fileInfo.getRelativePath(), e.getMessage());
                }
            }
            
            log.info("提取到修改的方法数量: {}", changedMethods.size());
            
            Map<String, Map<String, Integer>> affectedInterfaces = new HashMap<>();
            Set<String> allAffectedInterfaces = new HashSet<>();

            for (String changedMethod : changedMethods) {
                Map<String, Integer> interfaces = traceToHttpInterfaces(changedMethod, version);
                affectedInterfaces.put(changedMethod, interfaces);
                allAffectedInterfaces.addAll(interfaces.keySet());
            }
            
            buildResult(result, changedMethods, affectedInterfaces, allAffectedInterfaces, version, version);
            
            saveAnalysisResults(analysisId, repositoryId, sourceBranch, targetBranch, 
                    changedMethods, affectedInterfaces);
            
            log.info("Git Diff分析完成: analysisId={}, 变更方法={}, 受影响接口={}", 
                    analysisId, changedMethods.size(), allAffectedInterfaces.size());
            
        } catch (Exception e) {
            log.error("Git Diff分析失败: {}", e.getMessage(), e);
            result.setTotalChangedMethods(0);
            result.setTotalAffectedInterfaces(0);
        }
        
        return result;
    }

    /**
     * 根据文件路径和方法名查找完整的方法签名
     * 
     * <p>从数据库中查询匹配的方法信息，将方法名转换为完整的方法签名。
     * 这是Git Diff分析的关键步骤，因为git diff只能提取方法名，
     * 需要通过数据库查询获取完整的方法签名（包含类名、方法名、参数列表）。
     * 
     * <h3>查询逻辑</h3>
     * <ol>
     *   <li>从文件路径提取类名（如com.example.Demo）</li>
     *   <li>根据类名、版本号、方法名列表查询数据库</li>
     *   <li>组装完整的方法签名（类名.方法名(参数列表)）</li>
     * </ol>
     * 
     * <h3>示例</h3>
     * <pre>{@code
     * FileDiffInfo fileInfo = new FileDiffInfo(
     *     "src/main/java/com/example/Demo.java",
     *     "/path/to/repo/src/main/java/com/example/Demo.java"
     * );
     * Set<String> methodNames = new HashSet<>(Arrays.asList("method1", "method2"));
     * Set<String> fullNames = findFullMethodNames(fileInfo, methodNames, "v1.0.0");
     * // 返回: ["com.example.Demo.method1(String)", "com.example.Demo.method2(int)"]
     * }</pre>
     * 
     * @param fileInfo 文件差异信息，包含文件路径
     * @param methodNames 方法名称集合，从git diff中提取
     * @param version 分析版本号，用于查询数据库
     * @return 完整的方法签名集合，格式为"类名.方法名(参数列表)"
     */
    private Set<String> findFullMethodNames(GitDiffService.FileDiffInfo fileInfo, 
                                            Set<String> methodNames, String version) {
        Set<String> fullMethodNames = new HashSet<>();
        
        if (methodNames.isEmpty()) {
            return fullMethodNames;
        }
        
        String className = extractClassNameFromPath(fileInfo.getRelativePath());
        
        if (className == null || className.isEmpty()) {
            return fullMethodNames;
        }
        
        LambdaQueryWrapper<MethodInfo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MethodInfo::getFullClassName, className)
               .eq(MethodInfo::getVersion, version)
               .in(MethodInfo::getMethodName, methodNames);
        
        List<MethodInfo> methods = methodInfoMapper.selectList(wrapper);
        
        for (MethodInfo method : methods) {
            String fullMethodName = method.getFullClassName() + "." + method.getMethodName() + method.getSignature();
            fullMethodNames.add(fullMethodName);
        }
        
        return fullMethodNames;
    }

    /**
     * 从文件路径中提取类名
     * 
     * <p>将Java源文件的相对路径转换为完整的类名。
     * 支持标准Maven/Gradle项目结构（src/main/java和src/test/java）。
     * 
     * <h3>转换规则</h3>
     * <ul>
     *   <li>路径分隔符（/或\）转换为包分隔符（.）</li>
     *   <li>移除src/main/java或src/test/java前缀</li>
     *   <li>移除.java后缀</li>
     * </ul>
     * 
     * <h3>示例</h3>
     * <pre>{@code
     * extractClassNameFromPath("src/main/java/com/example/Demo.java")
     * // 返回: "com.example.Demo"
     * 
     * extractClassNameFromPath("src/test/java/com/example/DemoTest.java")
     * // 返回: "com.example.DemoTest"
     * 
     * extractClassNameFromPath("com/example/Demo.java")
     * // 返回: null（不符合标准项目结构）
     * }</pre>
     * 
     * <h3>注意事项</h3>
     * <ul>
     *   <li>只支持标准Maven/Gradle项目结构</li>
     *   <li>不支持非标准目录结构</li>
     *   <li>只处理.java文件，其他文件返回null</li>
     * </ul>
     * 
     * @param filePath 文件相对路径，相对于项目根目录
     * @return 完整的类名，如果路径不符合标准结构则返回null
     */
    private String extractClassNameFromPath(String filePath) {
        if (filePath == null || !filePath.endsWith(".java")) {
            return null;
        }
        
        String path = filePath.replace('\\', '/');
        
        int srcMainIndex = path.indexOf("/src/main/java/");
        int srcTestIndex = path.indexOf("/src/test/java/");
        int srcIndex = -1;
        String prefix = "";
        
        if (srcMainIndex != -1) {
            srcIndex = srcMainIndex;
            prefix = "/src/main/java/";
        } else if (srcTestIndex != -1) {
            srcIndex = srcTestIndex;
            prefix = "/src/test/java/";
        }
        
        if (srcIndex == -1) {
            return null;
        }
        
        String classPath = path.substring(srcIndex + prefix.length());
        classPath = classPath.substring(0, classPath.length() - ".java".length());
        String className = classPath.replace('/', '.');
        
        return className;
    }

}
