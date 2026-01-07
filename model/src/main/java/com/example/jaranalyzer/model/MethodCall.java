package com.example.jaranalyzer.model;

import lombok.Data;

import javax.persistence.*;

@Entity
@Table(name = "method_call")
@Data
public class MethodCall {

    @Column(name = "call_id")
    private String callId;
    
    @Column(name = "caller_method_id")
    private String callerMethodId;
    
    @Column(name = "caller_full_method")
    private String callerFullMethod;
    
    @Column(name = "callee_method_id")
    private String calleeMethodId;
    
    @Column(name = "callee_full_method")
    private String calleeFullMethod;
    
    @Column(name = "jar_id")
    private String jarId;
    
    @Column(name = "call_line_number")
    private int callLineNumber;
    
    @Column(name = "call_type")
    private String callType;
    
    @Column(name = "version")
    private String version;
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE)
    private Long id;

    public MethodCall() {
    }

}
