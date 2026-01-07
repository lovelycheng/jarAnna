package com.example.jaranalyzer.model;

import lombok.Data;

import javax.persistence.*;

@Entity
@Table(name = "method_info")
@Data
public class MethodInfo {

    @Column(name = "method_id")
    private String methodId;
    
    @Column(name = "method_name")
    private String methodName;
    
    @Column(name = "signature")
    private String signature;
    
    @Column(name = "return_type")
    private String returnType;
    
    @Column(name = "parameter_types")
    private String parameterTypes;
    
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
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE)
    private Long id;

    public MethodInfo() {
    }

}
