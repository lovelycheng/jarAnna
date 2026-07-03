package com.example.jaranalyzer.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@TableName("class_info")
@Data
public class ClassInfo {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("class_id")
    private String classId;
    
    @TableField("class_name")
    private String className;
    
    @TableField("package_name")
    private String packageName;
    
    @TableField("full_class_name")
    private String fullClassName;
    
    @TableField("jar_id")
    private String jarId;
    
    @TableField("super_class_name")
    private String superClassName;
    
    @TableField("interfaces")
    private String interfaces;
    
    @TableField("is_interface")
    private boolean isInterface;
    
    @TableField("is_abstract")
    private boolean isAbstract;
    
    @TableField("is_enum")
    private boolean isEnum;

    @TableField("version")
    private String version;
    
    @TableField("service_type")
    private String serviceType;
    
    @TableField("annotations")
    private String annotations;

    public ClassInfo() {
    }

}
