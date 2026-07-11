package com.example.jaranalyzer.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@TableName("method_info")
@Data
public class MethodInfo {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("method_id")
    private String methodId;
    
    @TableField("method_name")
    private String methodName;
    
    @TableField("signature")
    private String signature;
    
    @TableField("return_type")
    private String returnType;
    
    @TableField("parameter_types")
    private String parameterTypes;
    
    @TableField("class_id")
    private String classId;
    
    @TableField("full_class_name")
    private String fullClassName;
    
    @TableField("access_modifier")
    private String accessModifier;
    
    @TableField("is_static")
    private boolean isStatic;
    
    @TableField("is_abstract")
    private boolean isAbstract;
    
    @TableField("is_final")
    private boolean isFinal;
    
    @TableField("is_native")
    private boolean isNative;
    
    @TableField("is_synchronized")
    private boolean isSynchronized;

    @TableField("annotations")
    private String annotations;

    @TableField("entry_type")
    private String entryType;

    @TableField("method_body_hash")
    private String methodBodyHash;

    @TableField("version")
    private String version;

    @TableField("jar_id")
    private String jarId;

    public boolean getIsStatic() {
        return isStatic;
    }

    public boolean getIsAbstract() {
        return isAbstract;
    }

    public boolean getIsFinal() {
        return isFinal;
    }

    public boolean getIsNative() {
        return isNative;
    }

    public boolean getIsSynchronized() {
        return isSynchronized;
    }

    public MethodInfo() {
    }

}
