package com.example.jaranalyzer.core;

import com.example.jaranalyzer.model.dto.FileDiff;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Git差异分析服务
 * 
 * <p>通过执行git命令获取分支之间的差异信息，是整个代码分析流程的优化组件。
 * 
 * <h3>核心定位</h3>
 * <p>在传统的代码分析流程中，需要先下载代码、打包JAR、解析字节码，然后才能进行差异分析。
 * 本服务通过git diff命令，直接获取两个分支之间的差异信息，避免了全量数据比较，
 * 大幅提升了分析效率。
 * 
 * <h3>前置条件</h3>
 * <ul>
 *   <li>需要先通过{@link CoreService#analyzeCodeRepository}分析基准分支，生成方法调用关系数据</li>
 *   <li>本地需要安装git命令行工具</li>
 *   <li>需要有访问远程仓库的权限</li>
 * </ul>
 * 
 * <h3>核心功能</h3>
 * <ul>
 *   <li>获取两个分支之间修改的文件列表</li>
 *   <li>获取文件的详细差异内容</li>
 *   <li>解析差异内容，提取修改的方法签名</li>
 *   <li>将相对路径转换为绝对路径</li>
 * </ul>
 * 
 * <h3>使用流程</h3>
 * <pre>{@code
 * // 1. 先分析基准分支（生成方法调用关系数据）
 * coreService.analyzeCodeRepository(repositoryId, sourceBranch, "BOOT-INF/classes", "com.smart");
 * 
 * // 2. 使用Git Diff分析分支差异
 * ImpactAnalysisDTO result = coreService.analyzeBranchDiffWithGit(
 *     repositoryId, sourceBranch, targetBranch, version
 * );
 * }</pre>
 * 
 * <h3>技术实现</h3>
 * <p>使用{@link ProcessBuilder}执行git命令，通过正则表达式解析输出结果。
 * 支持本地分支和远程分支（origin/branch-name格式）的比较。
 * 
 * @author jarAnalyzer
 * @version 1.0
 * @since 2026-04-17
 * @see BranchDiffAnalyzer#analyzeBranchDiffWithGit
 * @see CoreService#analyzeBranchDiffWithGit
 */
@Service
@Slf4j
public class GitDiffService {

    /**
     * 获取两个分支之间修改的文件列表
     * 
     * <p>执行{@code git diff branch1 branch2 --name-only}命令，获取两个分支之间所有修改的文件。
     * 只返回Java源文件（.java后缀），过滤掉其他类型的文件。
     * 
     * <h3>执行流程</h3>
     * <ol>
     *   <li>构建git diff命令</li>
     *   <li>在指定仓库目录下执行命令</li>
     *   <li>读取命令输出，过滤出Java文件</li>
     *   <li>返回文件相对路径列表</li>
     * </ol>
     * 
     * <h3>示例</h3>
     * <pre>{@code
     * List<String> files = gitDiffService.getModifiedFiles(
     *     "/path/to/repo", 
     *     "release", 
     *     "origin/df-020260416-merge"
     * );
     * // 返回: ["src/main/java/com/example/Demo.java", "src/main/java/com/example/Service.java"]
     * }</pre>
     * 
     * @param repositoryPath 仓库根目录路径，必须是git仓库的根目录
     * @param branch1 基准分支名称，可以是本地分支或远程分支（如origin/branch-name）
     * @param branch2 变更分支名称，可以是本地分支或远程分支（如origin/branch-name）
     * @return 修改的Java文件相对路径列表，相对于仓库根目录
     * @throws IOException 如果git命令执行失败或被中断
     * @throws IllegalArgumentException 如果参数为null或空
     */
    public List<String> getModifiedFiles(String repositoryPath, String branch1, String branch2) throws IOException {
        List<String> modifiedFiles = new ArrayList<>();
        
        ProcessBuilder pb = new ProcessBuilder(
            "git", "diff", branch1, branch2, "--name-only"
        );
        pb.directory(new File(repositoryPath));
        pb.redirectErrorStream(true);
        
        Process process = pb.start();
        
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.trim().isEmpty() && line.endsWith(".java")) {
                    modifiedFiles.add(line.trim());
                }
            }
        }
        
        int exitCode;
        try {
            exitCode = process.waitFor();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Git命令被中断", e);
        }
        
        if (exitCode != 0) {
            throw new IOException("Git diff命令执行失败，退出码: " + exitCode);
        }
        
        log.info("获取到修改的Java文件数量: {}", modifiedFiles.size());
        return modifiedFiles;
    }

    /**
     * 获取文件的绝对路径
     * 
     * <p>将文件的相对路径转换为绝对路径。使用{@link File}类进行路径拼接，
     * 自动处理不同操作系统的路径分隔符。
     * 
     * <h3>示例</h3>
     * <pre>{@code
     * String absPath = gitDiffService.getAbsolutePath(
     *     "/path/to/repo",
     *     "src/main/java/com/example/Demo.java"
     * );
     * // 返回: "/path/to/repo/src/main/java/com/example/Demo.java"
     * }</pre>
     * 
     * @param repositoryPath 仓库根目录路径
     * @param relativePath 文件相对路径，相对于仓库根目录
     * @return 文件的绝对路径
     */
    public String getAbsolutePath(String repositoryPath, String relativePath) {
        File file = new File(repositoryPath, relativePath);
        return file.getAbsolutePath();
    }

    /**
     * 获取文件的详细差异内容
     * 
     * <p>执行{@code git diff branch1 branch2 -- filePath}命令，获取指定文件在两个分支之间的详细差异。
     * 返回标准的git diff格式输出，包含添加、删除、修改的行信息。
     * 
     * <h3>输出格式</h3>
     * <pre>
     * diff --git a/path/to/file.java b/path/to/file.java
     * index 1234567..89abcde 100644
     * --- a/path/to/file.java
     * +++ b/path/to/file.java
     * @@ -1,5 +1,5 @@
     * -old line
     * +new line
     * </pre>
     * 
     * <h3>示例</h3>
     * <pre>{@code
     * String diff = gitDiffService.getFileDiff(
     *     "/path/to/repo",
     *     "release",
     *     "origin/df-020260416-merge",
     *     "src/main/java/com/example/Demo.java"
     * );
     * }</pre>
     * 
     * @param repositoryPath 仓库根目录路径
     * @param branch1 基准分支名称
     * @param branch2 变更分支名称
     * @param filePath 文件路径，可以是相对路径或绝对路径
     * @return 文件的差异内容，标准git diff格式
     * @throws IOException 如果git命令执行失败或被中断
     */
    public String getFileDiff(String repositoryPath, String branch1, String branch2, String filePath) throws IOException {
        ProcessBuilder pb = new ProcessBuilder(
            "git", "diff", branch1, branch2, "--", filePath
        );
        pb.directory(new File(repositoryPath));
        pb.redirectErrorStream(true);
        
        Process process = pb.start();
        
        StringBuilder diffOutput = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                diffOutput.append(line).append("\n");
            }
        }
        
        int exitCode;
        try {
            exitCode = process.waitFor();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Git命令被中断", e);
        }
        
        if (exitCode != 0) {
            throw new IOException("Git diff命令执行失败，退出码: " + exitCode);
        }
        
        return diffOutput.toString();
    }

    /**
     * 解析diff内容，提取修改的方法签名
     * 
     * <p>使用正则表达式解析git diff输出，提取被修改的方法名称。
     * 主要识别两种模式：
     * <ul>
     *   <li>diff hunk头部的方法签名（@@ ... @@后面的方法定义）</li>
     *   <li>新增行中的方法定义（以+开头的方法定义）</li>
     * </ul>
     * 
     * <h3>识别的方法模式</h3>
     * <ul>
     *   <li>public/private/protected 修饰的方法</li>
     *   <li>static 静态方法</li>
     *   <li>返回类型 + 方法名 + 参数列表</li>
     * </ul>
     * 
     * <h3>示例</h3>
     * <pre>{@code
     * String diff = "@@ -10,5 +10,6 @@ public class Demo {\n" +
     *               "    public void oldMethod() {}\n" +
     *               "+    public void newMethod() {}";
     * Set<String> methods = gitDiffService.extractModifiedMethods(diff);
     * // 返回: ["newMethod"]
     * }</pre>
     * 
     * <h3>注意事项</h3>
     * <ul>
     *   <li>只提取方法名，不包含完整的签名信息</li>
     *   <li>过滤掉class和interface关键字</li>
     *   <li>无法识别方法重载，同名方法只返回一个</li>
     * </ul>
     * 
     * @param diffContent git diff的输出内容
     * @return 修改的方法名称集合，只包含方法名，不包含类名和签名
     */
    public Set<String> extractModifiedMethods(String diffContent) {
        Set<String> modifiedMethods = new HashSet<>();

        Pattern methodPattern = Pattern.compile(
            "@@.*?@@\\s*(?:public|private|protected)?\\s*(?:static)?\\s*\\w+\\s+(\\w+)\\s*\\([^)]*\\)",
            Pattern.MULTILINE
        );

        Matcher matcher = methodPattern.matcher(diffContent);
        while (matcher.find()) {
            String methodName = matcher.group(1);
            if (!methodName.equals("class") && !methodName.equals("interface")) {
                modifiedMethods.add(methodName);
            }
        }

        Pattern addedLinePattern = Pattern.compile("^\\+.*?(?:public|private|protected)?\\s*(?:static)?\\s*\\w+\\s+(\\w+)\\s*\\([^)]*\\)", Pattern.MULTILINE);
        Matcher addedMatcher = addedLinePattern.matcher(diffContent);
        while (addedMatcher.find()) {
            String methodName = addedMatcher.group(1);
            if (!methodName.equals("class") && !methodName.equals("interface")) {
                modifiedMethods.add(methodName);
            }
        }

        log.debug("从diff中提取到修改的方法数量: {}", modifiedMethods.size());
        return modifiedMethods;
    }

    /**
     * 从 FileDiff 列表解析变更方法（用于华为云 commit diff 解析）
     * 返回格式：类名.方法名（不含参数，用于和快照对比结果匹配）
     *
     * 解析逻辑：
     * 1. 从文件路径提取全限定类名（src/main/java/com/example/Foo.java → com.example.Foo）
     * 2. 从 diff 内容提取变更方法名（复用 extractModifiedMethods 逻辑）
     * 3. 组合成 类名.方法名 格式
     *
     * 局限性：
     * - 只能识别 diff hunk header 或新增行里包含方法定义的情况
     * - 方法体内部变更但 hunk header 没有方法签名时，可能识别不到
     * - 这种情况下依赖 Phase 1 的快照对比（method_body_hash）兜底
     *
     * @param fileDiffs 文件 diff 列表
     * @return 变更方法集合（类名.方法名）
     */
    public Set<String> extractChangedMethodsFromFileDiffs(List<FileDiff> fileDiffs) {
        Set<String> result = new HashSet<>();
        if (fileDiffs == null || fileDiffs.isEmpty()) {
            return result;
        }

        for (FileDiff fd : fileDiffs) {
            // 跳过非 Java 文件
            String path = fd.getNewPath() != null && !fd.getNewPath().isEmpty()
                    ? fd.getNewPath() : fd.getOldPath();
            if (path == null || !path.endsWith(".java")) {
                continue;
            }

            String className = extractClassNameFromPath(path);
            if (className == null) {
                continue;
            }

            String diffContent = fd.getDiff();
            if (diffContent == null || diffContent.isEmpty()) {
                continue;
            }

            Set<String> methodNames = extractModifiedMethods(diffContent);
            for (String methodName : methodNames) {
                result.add(className + "." + methodName);
            }
        }

        log.debug("从 {} 个文件 diff 解析出 {} 个变更方法", fileDiffs.size(), result.size());
        return result;
    }

    /**
     * 从文件路径提取全限定类名
     * 例如：src/main/java/com/example/Foo.java → com.example.Foo
     *      src/main/java/com/example/Foo$Bar.java → com.example.Foo（内部类归到外部类）
     */
    private String extractClassNameFromPath(String path) {
        if (path == null || path.isEmpty()) return null;

        // 去掉 .java 后缀
        String p = path.endsWith(".java") ? path.substring(0, path.length() - 5) : path;

        // 处理内部类 Foo$Bar → Foo
        int dollarIdx = p.indexOf('$');
        if (dollarIdx > 0) {
            p = p.substring(0, dollarIdx);
        }

        // 把路径分隔符替换成 .
        p = p.replace('/', '.').replace('\\', '.');

        // 去掉前面的 src.main.java. 或 src.test.java. 前缀
        int srcIdx = p.indexOf("src.");
        if (srcIdx >= 0) {
            // 找到 src 后面的 main./test. 后开始截取
            int mainIdx = p.indexOf("main.", srcIdx);
            int testIdx = p.indexOf("test.", srcIdx);
            int start = -1;
            if (mainIdx >= 0 && (testIdx < 0 || mainIdx < testIdx)) {
                start = mainIdx + 5;  // "main.".length()
            } else if (testIdx >= 0) {
                start = testIdx + 5;  // "test.".length()
            }
            if (start >= 0 && start < p.length()) {
                p = p.substring(start);
            }
        }

        return p;
    }

    /**
     * 执行git fetch更新远程分支信息
     * 
     * <p>执行{@code git fetch}命令，从远程仓库获取最新的分支信息。
     * 这是分析远程分支差异的前置步骤，确保本地有最新的远程分支数据。
     * 
     * <h3>执行时机</h3>
     * <p>在分析远程分支（如origin/branch-name）之前，应该先调用此方法，
     * 确保本地有最新的远程分支信息。
     * 
     * <h3>错误处理</h3>
     * <p>如果git fetch执行失败，只会记录警告日志，不会抛出异常。
     * 这样可以继续执行后续的diff操作，即使远程分支信息不是最新的。
     * 
     * <h3>示例</h3>
     * <pre>{@code
     * gitDiffService.fetchRemote("/path/to/repo");
     * // 然后可以安全地分析远程分支
     * List<String> files = gitDiffService.getModifiedFiles(
     *     "/path/to/repo", 
     *     "release", 
     *     "origin/df-020260416-merge"
     * );
     * }</pre>
     * 
     * @param repositoryPath 仓库根目录路径
     * @throws IOException 如果git命令被中断
     */
    public void fetchRemote(String repositoryPath) throws IOException {
        ProcessBuilder pb = new ProcessBuilder("git", "fetch");
        pb.directory(new File(repositoryPath));
        pb.redirectErrorStream(true);
        
        Process process = pb.start();
        
        int exitCode;
        try {
            exitCode = process.waitFor();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Git fetch命令被中断", e);
        }
        
        if (exitCode != 0) {
            log.warn("Git fetch命令执行失败，退出码: {}，但继续执行", exitCode);
        } else {
            log.info("Git fetch执行成功");
        }
    }

    /**
     * 获取修改的文件及其绝对路径
     * 
     * <p>组合调用{@link #getModifiedFiles}和{@link #getAbsolutePath}方法，
     * 一次性返回所有修改文件的相对路径和绝对路径信息。
     * 
     * <h3>使用场景</h3>
     * <p>当需要同时获取文件的相对路径和绝对路径时，使用此方法比分别调用更高效。
     * 
     * <h3>示例</h3>
     * <pre>{@code
     * List<FileDiffInfo> files = gitDiffService.getModifiedFilesWithPaths(
     *     "/path/to/repo",
     *     "release",
     *     "origin/df-020260416-merge"
     * );
     * for (FileDiffInfo file : files) {
     *     System.out.println("相对路径: " + file.getRelativePath());
     *     System.out.println("绝对路径: " + file.getAbsolutePath());
     * }
     * }</pre>
     * 
     * @param repositoryPath 仓库根目录路径
     * @param branch1 基准分支名称
     * @param branch2 变更分支名称
     * @return 文件差异信息列表，包含相对路径和绝对路径
     * @throws IOException 如果git命令执行失败或被中断
     * @see FileDiffInfo
     */
    public List<FileDiffInfo> getModifiedFilesWithPaths(String repositoryPath, String branch1, String branch2) throws IOException {
        List<String> relativePaths = getModifiedFiles(repositoryPath, branch1, branch2);
        List<FileDiffInfo> fileDiffInfos = new ArrayList<>();
        
        for (String relativePath : relativePaths) {
            String absolutePath = getAbsolutePath(repositoryPath, relativePath);
            fileDiffInfos.add(new FileDiffInfo(relativePath, absolutePath));
        }
        
        return fileDiffInfos;
    }

    /**
     * 文件差异信息
     * 
     * <p>封装文件的相对路径和绝对路径信息，用于表示git diff分析结果中的单个文件。
     * 
     * <h3>使用场景</h3>
     * <p>在分析分支差异时，需要同时知道文件的相对路径（用于git操作）
     * 和绝对路径（用于文件系统操作），此类提供了这两个信息的封装。
     * 
     * <h3>示例</h3>
     * <pre>{@code
     * FileDiffInfo fileInfo = new FileDiffInfo(
     *     "src/main/java/com/example/Demo.java",
     *     "/path/to/repo/src/main/java/com/example/Demo.java"
     * );
     * String relative = fileInfo.getRelativePath();
     * String absolute = fileInfo.getAbsolutePath();
     * }</pre>
     * 
     * @see GitDiffService#getModifiedFilesWithPaths
     */
    public static class FileDiffInfo {
        private final String relativePath;
        private final String absolutePath;
        
        public FileDiffInfo(String relativePath, String absolutePath) {
            this.relativePath = relativePath;
            this.absolutePath = absolutePath;
        }
        
        public String getRelativePath() {
            return relativePath;
        }
        
        public String getAbsolutePath() {
            return absolutePath;
        }
    }
}
