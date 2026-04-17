package com.example.jaranalyzer.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@TableName("method_call")
@Data
public class MethodCall {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("call_id")
    private String callId;
    
    @TableField("caller_method_id")
    private String callerMethodId;
    
    @TableField("caller_full_method")
    private String callerFullMethod;
    
    @TableField("callee_method_id")
    private String calleeMethodId;
    
    @TableField("callee_full_method")
    private String calleeFullMethod;
    
    @TableField("jar_id")
    private String jarId;
    
    @TableField("call_line_number")
    private int callLineNumber;
    
    @TableField("call_type")
    private String callType;
    
    @TableField("version")
    private String version;

    public MethodCall() {
    }

}
