package com.example.jaranalyzer.model;

import javax.persistence.*;

@Entity
@Table(name = "method_info")
public class MethodInfo {
    @Id
    @Column(name = "method_id")
    private String methodId;
    
    @Column(name = "method_name")
    private String methodName;
    
    @Column(name = "signature")
    private String signature;
    
    @Column(name = "return_type")
    private String returnType;
    
    @Column(name = "parameter_types")
    private String[] parameterTypes;
    
    @Column(name = "class_id")
    private String classId;
    
    @Column(name = "full_class_name")
    private String fullClassName;
    
    @Column(name = "access_modifier")
    private String accessModifier;
    
    @Column(name = "is_static")
    private boolean isStatic;
    
    @Column(name = "is_abstract")
    private boolean isAbstract;
    
    @Column(name = "is_final")
    private boolean isFinal;
    
    @Column(name = "is_native")
    private boolean isNative;
    
    @Column(name = "is_synchronized")
    private boolean isSynchronized;

    @Column(name = "version")
    private String version;

    @Column(name = "jar_id")
    private String jarId;

    public MethodInfo() {
    }

    public MethodInfo(String methodId, String methodName, String signature, String returnType, String[] parameterTypes, String classId, String fullClassName) {
        this.methodId = methodId;
        this.methodName = methodName;
        this.signature = signature;
        this.returnType = returnType;
        this.parameterTypes = parameterTypes;
        this.classId = classId;
        this.fullClassName = fullClassName;
    }

    public String getMethodId() {
        return methodId;
    }

    public void setMethodId(String methodId) {
        this.methodId = methodId;
    }

    public String getMethodName() {
        return methodName;
    }

    public void setMethodName(String methodName) {
        this.methodName = methodName;
    }

    public String getSignature() {
        return signature;
    }

    public void setSignature(String signature) {
        this.signature = signature;
    }

    public String getReturnType() {
        return returnType;
    }

    public void setReturnType(String returnType) {
        this.returnType = returnType;
    }

    public String[] getParameterTypes() {
        return parameterTypes;
    }

    public void setParameterTypes(String[] parameterTypes) {
        this.parameterTypes = parameterTypes;
    }

    public String getClassId() {
        return classId;
    }

    public void setClassId(String classId) {
        this.classId = classId;
    }

    public String getFullClassName() {
        return fullClassName;
    }

    public void setFullClassName(String fullClassName) {
        this.fullClassName = fullClassName;
    }

    public String getAccessModifier() {
        return accessModifier;
    }

    public void setAccessModifier(String accessModifier) {
        this.accessModifier = accessModifier;
    }

    public boolean isStatic() {
        return isStatic;
    }

    public void setStatic(boolean aStatic) {
        isStatic = aStatic;
    }

    public boolean isAbstract() {
        return isAbstract;
    }

    public void setAbstract(boolean anAbstract) {
        isAbstract = anAbstract;
    }

    public boolean isFinal() {
        return isFinal;
    }

    public void setFinal(boolean aFinal) {
        isFinal = aFinal;
    }

    public boolean isNative() {
        return isNative;
    }

    public void setNative(boolean aNative) {
        isNative = aNative;
    }

    public boolean isSynchronized() {
        return isSynchronized;
    }

    public void setSynchronized(boolean synchronizedValue) {
        isSynchronized = synchronizedValue;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public String getJarId() {
        return jarId;
    }

    public void setJarId(String jarId) {
        this.jarId = jarId;
    }
}
