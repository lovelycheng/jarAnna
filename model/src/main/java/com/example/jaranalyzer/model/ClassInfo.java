package com.example.jaranalyzer.model;

import javax.persistence.*;

@Entity
@Table(name = "class_info")
public class ClassInfo {
    @Id
    @Column(name = "class_id")
    private String classId;
    
    @Column(name = "class_name")
    private String className;
    
    @Column(name = "package_name")
    private String packageName;
    
    @Column(name = "full_class_name")
    private String fullClassName;
    
    @Column(name = "jar_id")
    private String jarId;
    
    @Column(name = "super_class_name")
    private String superClassName;
    
    @Column(name = "interfaces")
    private String[] interfaces;
    
    @Column(name = "is_interface")
    private boolean isInterface;
    
    @Column(name = "is_abstract")
    private boolean isAbstract;
    
    @Column(name = "is_enum")
    private boolean isEnum;

    @Column(name = "version")
    private String version;

    public ClassInfo() {
    }

    public ClassInfo(String classId, String className, String packageName, String fullClassName, String jarId, String superClassName) {
        this.classId = classId;
        this.className = className;
        this.packageName = packageName;
        this.fullClassName = fullClassName;
        this.jarId = jarId;
        this.superClassName = superClassName;
    }

    public String getClassId() {
        return classId;
    }

    public void setClassId(String classId) {
        this.classId = classId;
    }

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public String getPackageName() {
        return packageName;
    }

    public void setPackageName(String packageName) {
        this.packageName = packageName;
    }

    public String getFullClassName() {
        return fullClassName;
    }

    public void setFullClassName(String fullClassName) {
        this.fullClassName = fullClassName;
    }

    public String getJarId() {
        return jarId;
    }

    public void setJarId(String jarId) {
        this.jarId = jarId;
    }

    public String getSuperClassName() {
        return superClassName;
    }

    public void setSuperClassName(String superClassName) {
        this.superClassName = superClassName;
    }

    public String[] getInterfaces() {
        return interfaces;
    }

    public void setInterfaces(String[] interfaces) {
        this.interfaces = interfaces;
    }

    public boolean isInterface() {
        return isInterface;
    }

    public void setInterface(boolean anInterface) {
        isInterface = anInterface;
    }

    public boolean isAbstract() {
        return isAbstract;
    }

    public void setAbstract(boolean anAbstract) {
        isAbstract = anAbstract;
    }

    public boolean isEnum() {
        return isEnum;
    }

    public void setEnum(boolean anEnum) {
        isEnum = anEnum;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }
}
