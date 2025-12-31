package com.example.jaranalyzer.database.dao;

import com.example.jaranalyzer.model.ClassInfo;
import com.example.jaranalyzer.database.DBConnectionManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class ClassInfoDAO {

    private static final String INSERT_CLASS_INFO = "" +
            "INSERT INTO class_info (class_id, class_name, package_name, full_class_name, jar_id, super_class_name, is_interface, is_abstract, is_enum, version) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

    public void insertClassInfo(ClassInfo classInfo) throws SQLException {
        try (Connection conn = DBConnectionManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(INSERT_CLASS_INFO)) {
            
            stmt.setString(1, classInfo.getClassId());
            stmt.setString(2, classInfo.getClassName());
            stmt.setString(3, classInfo.getPackageName());
            stmt.setString(4, classInfo.getFullClassName());
            stmt.setString(5, classInfo.getJarId());
            stmt.setString(6, classInfo.getSuperClassName());
            stmt.setBoolean(7, classInfo.isInterface());
            stmt.setBoolean(8, classInfo.isAbstract());
            stmt.setBoolean(9, classInfo.isEnum());
            stmt.setString(10, classInfo.getVersion());
            
            stmt.executeUpdate();
        }
    }

    private static final String UPDATE_CLASS_INFO = "" +
            "UPDATE class_info SET class_name = ?, package_name = ?, full_class_name = ?, super_class_name = ?, is_interface = ?, is_abstract = ?, is_enum = ? " +
            "WHERE class_id = ? AND version = ?";

    public void updateClassInfo(ClassInfo classInfo) throws SQLException {
        try (Connection conn = DBConnectionManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(UPDATE_CLASS_INFO)) {
            
            stmt.setString(1, classInfo.getClassName());
            stmt.setString(2, classInfo.getPackageName());
            stmt.setString(3, classInfo.getFullClassName());
            stmt.setString(4, classInfo.getSuperClassName());
            stmt.setBoolean(5, classInfo.isInterface());
            stmt.setBoolean(6, classInfo.isAbstract());
            stmt.setBoolean(7, classInfo.isEnum());
            stmt.setString(8, classInfo.getClassId());
            stmt.setString(9, classInfo.getVersion());
            
            stmt.executeUpdate();
        }
    }
}