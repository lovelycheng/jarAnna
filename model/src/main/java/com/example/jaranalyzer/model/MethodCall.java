package com.example.jaranalyzer.model;

import javax.persistence.*;

@Entity
@Table(name = "method_call")
public class MethodCall {
    @Id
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

    public MethodCall() {
    }

    public MethodCall(String callId, String callerMethodId, String callerFullMethod, String calleeMethodId, String calleeFullMethod, String jarId) {
        this.callId = callId;
        this.callerMethodId = callerMethodId;
        this.callerFullMethod = callerFullMethod;
        this.calleeMethodId = calleeMethodId;
        this.calleeFullMethod = calleeFullMethod;
        this.jarId = jarId;
    }

    public String getCallId() {
        return callId;
    }

    public void setCallId(String callId) {
        this.callId = callId;
    }

    public String getCallerMethodId() {
        return callerMethodId;
    }

    public void setCallerMethodId(String callerMethodId) {
        this.callerMethodId = callerMethodId;
    }

    public String getCallerFullMethod() {
        return callerFullMethod;
    }

    public void setCallerFullMethod(String callerFullMethod) {
        this.callerFullMethod = callerFullMethod;
    }

    public String getCalleeMethodId() {
        return calleeMethodId;
    }

    public void setCalleeMethodId(String calleeMethodId) {
        this.calleeMethodId = calleeMethodId;
    }

    public String getCalleeFullMethod() {
        return calleeFullMethod;
    }

    public void setCalleeFullMethod(String calleeFullMethod) {
        this.calleeFullMethod = calleeFullMethod;
    }

    public String getJarId() {
        return jarId;
    }

    public void setJarId(String jarId) {
        this.jarId = jarId;
    }

    public int getCallLineNumber() {
        return callLineNumber;
    }

    public void setCallLineNumber(int callLineNumber) {
        this.callLineNumber = callLineNumber;
    }

    public String getCallType() {
        return callType;
    }

    public void setCallType(String callType) {
        this.callType = callType;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }
}
