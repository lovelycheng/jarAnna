package com.example.jaranalyzer.database.dao;

import com.example.jaranalyzer.model.MethodInfo;
import com.example.jaranalyzer.database.DBConnectionManager;
import com.google.gson.Gson;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class MethodInfoDAO {

    private static final Gson gson = new Gson();

    private static final String INSERT_METHOD_INFO = "" +
            "INSERT INTO method_info (method_id, method_name, signature, return_type, parameter_types, class_id, full_class_name, access_modifier, is_static, is_abstract, is_final, is_native, is_synchronized, version) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

    public void insertMethodInfo(MethodInfo methodInfo) throws SQLException {
        try (Connection conn = DBConnectionManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(INSERT_METHOD_INFO)) {
            
            stmt.setString(1, methodInfo.getMethodId());
            stmt.setString(2, methodInfo.getMethodName());
            stmt.setString(3, methodInfo.getSignature());
            stmt.setString(4, methodInfo.getReturnType());
            stmt.setString(5, gson.toJson(methodInfo.getParameterTypes()));
            stmt.setString(6, methodInfo.getClassId());
            stmt.setString(7, methodInfo.getFullClassName());
            stmt.setString(8, methodInfo.getAccessModifier());
            stmt.setBoolean(9, methodInfo.isStatic());
            stmt.setBoolean(10, methodInfo.isAbstract());
            stmt.setBoolean(11, methodInfo.isFinal());
            stmt.setBoolean(12, methodInfo.isNative());
            stmt.setBoolean(13, methodInfo.isSynchronized());
            stmt.setString(14, methodInfo.getVersion());
            
            stmt.executeUpdate();
        }
    }

    private static final String UPDATE_METHOD_INFO = "" +
            "UPDATE method_info SET method_name = ?, signature = ?, return_type = ?, parameter_types = ?, full_class_name = ?, access_modifier = ?, is_static = ?, is_abstract = ?, is_final = ?, is_native = ?, is_synchronized = ? " +
            "WHERE method_id = ? AND version = ?";

    public void updateMethodInfo(MethodInfo methodInfo) throws SQLException {
        try (Connection conn = DBConnectionManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(UPDATE_METHOD_INFO)) {
            
            stmt.setString(1, methodInfo.getMethodName());
            stmt.setString(2, methodInfo.getSignature());
            stmt.setString(3, methodInfo.getReturnType());
            stmt.setString(4, gson.toJson(methodInfo.getParameterTypes()));
            stmt.setString(5, methodInfo.getFullClassName());
            stmt.setString(6, methodInfo.getAccessModifier());
            stmt.setBoolean(7, methodInfo.isStatic());
            stmt.setBoolean(8, methodInfo.isAbstract());
            stmt.setBoolean(9, methodInfo.isFinal());
            stmt.setBoolean(10, methodInfo.isNative());
            stmt.setBoolean(11, methodInfo.isSynchronized());
            stmt.setString(12, methodInfo.getMethodId());
            stmt.setString(13, methodInfo.getVersion());
            
            stmt.executeUpdate();
        }
    }
}