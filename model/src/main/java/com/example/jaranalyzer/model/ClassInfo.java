package com.example.jaranalyzer.model;

import lombok.Data;

import javax.persistence.*;

@Entity
@Table(name = "class_info")
@Data
public class ClassInfo {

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
    private String interfaces;
    
    @Column(name = "is_interface")
    private boolean isInterface;
    
    @Column(name = "is_abstract")
    private boolean isAbstract;
    
    @Column(name = "is_enum")
    private boolean isEnum;

    @Column(name = "version")
    private String version;
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE)
    private Long id;

    public ClassInfo() {
    }

}
