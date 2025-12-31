-- 数据库表结构设计
-- 用于存储jar包分析结果和方法调用链路

-- 创建数据库（如果不存在）
CREATE DATABASE IF NOT EXISTS jar_analyzer DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE jar_analyzer;

-- 1. jar包信息表
CREATE TABLE IF NOT EXISTS jar_info (
    jar_id VARCHAR(64) PRIMARY KEY COMMENT 'jar包唯一标识符',
    jar_name VARCHAR(255) NOT NULL COMMENT 'jar包名称',
    jar_path VARCHAR(512) NOT NULL COMMENT 'jar包路径',
    version VARCHAR(32) NOT NULL COMMENT '版本号',
    create_time DATETIME NOT NULL COMMENT '创建时间',
    analyze_time DATETIME NOT NULL COMMENT '分析时间',
    source_repo VARCHAR(512) COMMENT '源代码仓库地址',
    source_branch VARCHAR(64) COMMENT '源代码分支',
    source_commit_id VARCHAR(64) COMMENT '源代码提交ID',
    INDEX idx_version (version),
    INDEX idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='jar包基本信息表';

-- 2. 类信息表
CREATE TABLE IF NOT EXISTS class_info (
    class_id VARCHAR(64) PRIMARY KEY COMMENT '类唯一标识符',
    class_name VARCHAR(255) NOT NULL COMMENT '类名',
    package_name VARCHAR(255) COMMENT '包名',
    full_class_name VARCHAR(512) NOT NULL COMMENT '完整类名（包名+类名）',
    jar_id VARCHAR(64) NOT NULL COMMENT '所属jar包ID',
    super_class_name VARCHAR(512) COMMENT '父类名',
    is_interface BOOLEAN DEFAULT FALSE COMMENT '是否为接口',
    is_abstract BOOLEAN DEFAULT FALSE COMMENT '是否为抽象类',
    is_enum BOOLEAN DEFAULT FALSE COMMENT '是否为枚举',
    version VARCHAR(32) NOT NULL COMMENT '版本号',
    FOREIGN KEY (jar_id) REFERENCES jar_info(jar_id) ON DELETE CASCADE,
    INDEX idx_full_class_name (full_class_name),
    INDEX idx_jar_id (jar_id),
    INDEX idx_version (version)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='类信息表';

-- 3. 方法信息表
CREATE TABLE IF NOT EXISTS method_info (
    method_id VARCHAR(64) PRIMARY KEY COMMENT '方法唯一标识符',
    method_name VARCHAR(255) NOT NULL COMMENT '方法名',
    signature VARCHAR(512) NOT NULL COMMENT '方法签名',
    return_type VARCHAR(255) NOT NULL COMMENT '返回类型',
    parameter_types TEXT COMMENT '参数类型（JSON格式存储）',
    class_id VARCHAR(64) NOT NULL COMMENT '所属类ID',
    full_class_name VARCHAR(512) NOT NULL COMMENT '完整类名',
    access_modifier VARCHAR(16) NOT NULL COMMENT '访问修饰符（public/private/protected/default）',
    is_static BOOLEAN DEFAULT FALSE COMMENT '是否为静态方法',
    is_abstract BOOLEAN DEFAULT FALSE COMMENT '是否为抽象方法',
    is_final BOOLEAN DEFAULT FALSE COMMENT '是否为final方法',
    is_native BOOLEAN DEFAULT FALSE COMMENT '是否为native方法',
    is_synchronized BOOLEAN DEFAULT FALSE COMMENT '是否为synchronized方法',
    version VARCHAR(32) NOT NULL COMMENT '版本号',
    FOREIGN KEY (class_id) REFERENCES class_info(class_id) ON DELETE CASCADE,
    INDEX idx_full_class_name (full_class_name),
    INDEX idx_method_name (method_name),
    INDEX idx_class_id (class_id),
    INDEX idx_version (version)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='方法信息表';

-- 4. 方法调用关系表
CREATE TABLE IF NOT EXISTS method_call (
    call_id VARCHAR(64) PRIMARY KEY COMMENT '调用关系唯一标识符',
    caller_method_id VARCHAR(64) COMMENT '调用方方法ID',
    caller_full_method VARCHAR(1024) NOT NULL COMMENT '调用方完整方法签名',
    callee_method_id VARCHAR(64) COMMENT '被调用方方法ID',
    callee_full_method VARCHAR(1024) NOT NULL COMMENT '被调用方完整方法签名',
    jar_id VARCHAR(64) NOT NULL COMMENT '所属jar包ID',
    call_line_number INT COMMENT '调用行号',
    call_type VARCHAR(16) NOT NULL COMMENT '调用类型（VIRTUAL/STATIC/SPECIAL/INTERFACE/DYNAMIC/UNKNOWN）',
    version VARCHAR(32) NOT NULL COMMENT '版本号',
    FOREIGN KEY (caller_method_id) REFERENCES method_info(method_id) ON DELETE SET NULL,
    FOREIGN KEY (callee_method_id) REFERENCES method_info(method_id) ON DELETE SET NULL,
    FOREIGN KEY (jar_id) REFERENCES jar_info(jar_id) ON DELETE CASCADE,
    INDEX idx_caller_full_method (caller_full_method(255)),
    INDEX idx_callee_full_method (callee_full_method(255)),
    INDEX idx_jar_id (jar_id),
    INDEX idx_version (version)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='方法调用关系表';

-- 5. 版本信息表（用于管理版本号）
CREATE TABLE IF NOT EXISTS version_info (
    version_id VARCHAR(64) PRIMARY KEY COMMENT '版本唯一标识符',
    version VARCHAR(32) NOT NULL COMMENT '版本号',
    description TEXT COMMENT '版本描述',
    create_time DATETIME NOT NULL COMMENT '创建时间',
    is_active BOOLEAN DEFAULT TRUE COMMENT '是否为当前活跃版本',
    INDEX idx_version (version),
    INDEX idx_is_active (is_active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='版本信息表';

-- 创建唯一索引，确保版本号的唯一性
ALTER TABLE version_info ADD UNIQUE INDEX uk_version (version);

-- 创建存储过程：获取当前活跃版本
DELIMITER //
CREATE PROCEDURE IF NOT EXISTS get_current_version(OUT current_version VARCHAR(32))
BEGIN
    SELECT version INTO current_version FROM version_info WHERE is_active = TRUE ORDER BY create_time DESC LIMIT 1;
END //
DELIMITER ;

-- 创建存储过程：创建新版本
DELIMITER //
CREATE PROCEDURE IF NOT EXISTS create_new_version(
    IN p_version VARCHAR(32),
    IN p_description TEXT,
    OUT new_version_id VARCHAR(64)
)
BEGIN
    -- 生成新版本ID
    SET new_version_id = UUID();
    
    -- 将当前活跃版本设置为不活跃
    UPDATE version_info SET is_active = FALSE WHERE is_active = TRUE;
    
    -- 插入新版本记录
    INSERT INTO version_info (version_id, version, description, create_time, is_active)
    VALUES (new_version_id, p_version, p_description, NOW(), TRUE);
END //
DELIMITER ;
