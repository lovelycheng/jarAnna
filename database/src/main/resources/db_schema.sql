-- 数据库表结构设计
-- 用于存储jar包分析结果和方法调用链路

-- 升级语句（用于已有库）：取消下面的注释执行即可升级
-- ALTER TABLE method_info ADD COLUMN annotations TEXT COMMENT '方法注解（JSON格式存储，包含注解类型和属性，用于识别HTTP/MQ入口）' AFTER is_synchronized;
-- ALTER TABLE method_info ADD COLUMN entry_type VARCHAR(16) DEFAULT 'method' COMMENT '入口类型（method/http_entry/mq_entry）' AFTER annotations;
-- ALTER TABLE method_info ADD INDEX idx_entry_type (entry_type);

-- 1. jar包信息表
CREATE TABLE IF NOT EXISTS jar_info
(
    id               bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    jar_id           VARCHAR(64)     null COMMENT 'jar包唯一标识符',
    jar_name         VARCHAR(255)    NOT NULL COMMENT 'jar包名称',
    jar_path         VARCHAR(512)    NOT NULL COMMENT 'jar包路径',
    version          VARCHAR(32)     NOT NULL COMMENT '版本号',
    create_time      DATETIME        NOT NULL COMMENT '创建时间',
    analyze_time     DATETIME        NOT NULL COMMENT '分析时间',
    source_repo      VARCHAR(512) COMMENT '源代码仓库地址',
    source_branch    VARCHAR(64) COMMENT '源代码分支',
    source_commit_id VARCHAR(64) COMMENT '源代码提交ID',
    PRIMARY KEY (`id`),
    INDEX idx_version (version),
    INDEX idx_create_time (create_time)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='jar包基本信息表';

-- 2. 类信息表
CREATE TABLE IF NOT EXISTS class_info
(
    id               bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    class_id         VARCHAR(64)     null COMMENT '类唯一标识符',
    class_name       VARCHAR(255)    NOT NULL COMMENT '类名',
    package_name     VARCHAR(255) COMMENT '包名',
    full_class_name  VARCHAR(512)    NOT NULL COMMENT '完整类名（包名+类名）',
    jar_id           VARCHAR(64)     NOT NULL COMMENT '所属jar包ID',
    super_class_name VARCHAR(512) COMMENT '父类名',
    interfaces       TEXT COMMENT '实现的接口列表（JSON格式存储）',
    is_interface     BOOLEAN DEFAULT FALSE COMMENT '是否为接口',
    is_abstract      BOOLEAN DEFAULT FALSE COMMENT '是否为抽象类',
    is_enum          BOOLEAN DEFAULT FALSE COMMENT '是否为枚举',
    version          VARCHAR(32)     NOT NULL COMMENT '版本号',
    service_type     VARCHAR(32) DEFAULT 'UNKNOWN' COMMENT '服务类型（CONTROLLER/FACADE/REPOSITORY/COMPONENT/API/OTHER/UNKNOWN）',
    annotations      TEXT COMMENT '类上的注解列表（JSON格式存储）',
    PRIMARY KEY (`id`),
    INDEX idx_full_class_name (full_class_name),
    INDEX idx_jar_id (jar_id),
    INDEX idx_version (version),
    INDEX idx_service_type (service_type)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='类信息表';

-- 3. 方法信息表
CREATE TABLE IF NOT EXISTS method_info
(
    id              bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    method_id       VARCHAR(64)     null COMMENT '方法唯一标识符',
    method_name     VARCHAR(255)    NOT NULL COMMENT '方法名',
    signature       VARCHAR(512)    NOT NULL COMMENT '方法签名',
    return_type     VARCHAR(255)    NOT NULL COMMENT '返回类型',
    parameter_types TEXT COMMENT '参数类型（JSON格式存储）',
    class_id        VARCHAR(64)     NOT NULL COMMENT '所属类ID',
    jar_id          VARCHAR(64)     NOT NULL COMMENT '所属jar包ID',
    full_class_name VARCHAR(512)    NOT NULL COMMENT '完整类名',
    access_modifier VARCHAR(16)     NOT NULL COMMENT '访问修饰符（public/private/protected/default）',
    is_static       BOOLEAN DEFAULT FALSE COMMENT '是否为静态方法',
    is_abstract     BOOLEAN DEFAULT FALSE COMMENT '是否为抽象方法',
    is_final        BOOLEAN DEFAULT FALSE COMMENT '是否为final方法',
    is_native       BOOLEAN DEFAULT FALSE COMMENT '是否为native方法',
    is_synchronized BOOLEAN DEFAULT FALSE COMMENT '是否为synchronized方法',
    annotations     TEXT COMMENT '方法注解（JSON格式存储，包含注解类型和属性，用于识别HTTP/MQ入口）',
    entry_type      VARCHAR(16) DEFAULT 'method' COMMENT '入口类型（method/http_entry/mq_entry）',
    method_body_hash VARCHAR(64) COMMENT '方法体字节码 hash（md5），用于检测方法体变更（签名相同但实现变化）',
    version         VARCHAR(32)     NOT NULL COMMENT '版本号',
    PRIMARY KEY (`id`),
    INDEX idx_full_class_name (full_class_name),
    INDEX idx_method_name (method_name),
    INDEX idx_class_id (class_id),
    INDEX idx_version (version),
    INDEX idx_entry_type (entry_type),
    INDEX idx_jar_id (jar_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='方法信息表';

-- 4. 方法调用关系表
CREATE TABLE IF NOT EXISTS method_call
(
    id                 bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    call_id            VARCHAR(64)     null COMMENT '调用关系唯一标识符',
    caller_method_id   VARCHAR(64) COMMENT '调用方方法ID',
    caller_full_method VARCHAR(1024)   NOT NULL COMMENT '调用方完整方法签名',
    callee_method_id   VARCHAR(64) COMMENT '被调用方方法ID',
    callee_full_method VARCHAR(1024)   NOT NULL COMMENT '被调用方完整方法签名',
    jar_id             VARCHAR(64)     NOT NULL COMMENT '所属jar包ID',
    call_line_number   INT COMMENT '调用行号',
    call_type          VARCHAR(16)     NOT NULL COMMENT '调用类型（VIRTUAL/STATIC/SPECIAL/INTERFACE/DYNAMIC/UNKNOWN）',
    version            VARCHAR(32)     NOT NULL COMMENT '版本号',
    PRIMARY KEY (`id`),
    INDEX idx_caller_full_method (caller_full_method(255)),
    INDEX idx_callee_full_method (callee_full_method(255)),
    INDEX idx_jar_id (jar_id),
    INDEX idx_version (version)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='方法调用关系表';

-- 5. 版本信息表（用于管理版本号）
CREATE TABLE IF NOT EXISTS version_info
(
    id          bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    version_id  VARCHAR(64) NOT NULL COMMENT '版本唯一标识符',
    version     VARCHAR(32)     NOT NULL COMMENT '版本号',
    description TEXT COMMENT '版本描述',
    create_time DATETIME        NOT NULL COMMENT '创建时间',
    is_active   BOOLEAN DEFAULT TRUE COMMENT '是否为当前活跃版本',
    PRIMARY KEY (`id`),
    UNIQUE KEY uk_version_id (version_id),
    INDEX idx_version (version),
    INDEX idx_is_active (is_active)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='版本信息表';

-- 6. 影响分析结果表
CREATE TABLE IF NOT EXISTS impact_analysis_result
(
    id                  bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    analysis_id         VARCHAR(64)     NOT NULL COMMENT '分析任务ID',
    repository_id       VARCHAR(64)     NOT NULL COMMENT '代码仓ID',
    source_branch       VARCHAR(64)     NOT NULL COMMENT '源分支',
    target_branch       VARCHAR(64)     NOT NULL COMMENT '目标分支',
    changed_method      VARCHAR(1024)   COMMENT '变更方法（完整方法名）',
    affected_method     VARCHAR(1024)   COMMENT '受影响方法',
    affected_interface  VARCHAR(1024)   COMMENT '受影响接口',
    call_chain          TEXT            COMMENT '调用链',
    impact_level        INT             COMMENT '影响级别（1=方法变更, 2=接口受影响）',
    analysis_time       DATETIME        NOT NULL COMMENT '分析时间',
    PRIMARY KEY (`id`),
    INDEX idx_analysis_id (analysis_id),
    INDEX idx_repository_branch (repository_id, source_branch, target_branch)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='影响分析结果表';


