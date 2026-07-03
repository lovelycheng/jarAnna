-- 为class_info表添加接口列表、服务类型和注解字段
-- 用于支持基于注解的服务类型识别功能

ALTER TABLE class_info
ADD COLUMN interfaces TEXT COMMENT '实现的接口列表（JSON格式存储）' AFTER super_class_name,
ADD COLUMN service_type VARCHAR(32) DEFAULT 'UNKNOWN' COMMENT '服务类型（CONTROLLER/FACADE/REPOSITORY/COMPONENT/API/OTHER/UNKNOWN）' AFTER version,
ADD COLUMN annotations TEXT COMMENT '类上的注解列表（JSON格式存储）' AFTER service_type;

-- 添加索引以支持按服务类型查询
CREATE INDEX idx_service_type ON class_info(service_type);
