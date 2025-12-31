package com.example.jaranalyzer.database.dao;

import com.example.jaranalyzer.model.MethodCall;
import com.example.jaranalyzer.database.DBConnectionManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class MethodCallDAO {

    private static final String INSERT_METHOD_CALL = "" +
            "INSERT INTO method_call (call_id, caller_method_id, caller_full_method, callee_method_id, callee_full_method, jar_id, call_line_number, call_type, version) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

    public void insertMethodCall(MethodCall methodCall) throws SQLException {
        try (Connection conn = DBConnectionManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(INSERT_METHOD_CALL)) {
            
            stmt.setString(1, methodCall.getCallId());
            stmt.setString(2, methodCall.getCallerMethodId());
            stmt.setString(3, methodCall.getCallerFullMethod());
            stmt.setString(4, methodCall.getCalleeMethodId());
            stmt.setString(5, methodCall.getCalleeFullMethod());
            stmt.setString(6, methodCall.getJarId());
            stmt.setInt(7, methodCall.getCallLineNumber());
            stmt.setString(8, methodCall.getCallType());
            stmt.setString(9, methodCall.getVersion());
            
            stmt.executeUpdate();
        }
    }

    // 批量插入方法调用关系，提高性能
    public void batchInsertMethodCalls(java.util.List<MethodCall> methodCalls) throws SQLException {
        if (methodCalls == null || methodCalls.isEmpty()) {
            return;
        }

        try (Connection conn = DBConnectionManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(INSERT_METHOD_CALL)) {
            
            // 禁用自动提交，提高批量插入性能
            conn.setAutoCommit(false);
            
            try {
                for (MethodCall methodCall : methodCalls) {
                    stmt.setString(1, methodCall.getCallId());
                    stmt.setString(2, methodCall.getCallerMethodId());
                    stmt.setString(3, methodCall.getCallerFullMethod());
                    stmt.setString(4, methodCall.getCalleeMethodId());
                    stmt.setString(5, methodCall.getCalleeFullMethod());
                    stmt.setString(6, methodCall.getJarId());
                    stmt.setInt(7, methodCall.getCallLineNumber());
                    stmt.setString(8, methodCall.getCallType());
                    stmt.setString(9, methodCall.getVersion());
                    
                    stmt.addBatch();
                }
                
                // 执行批量插入
                stmt.executeBatch();
                
                // 提交事务
                conn.commit();
            } catch (SQLException e) {
                // 回滚事务
                conn.rollback();
                throw e;
            } finally {
                // 恢复自动提交
                conn.setAutoCommit(true);
            }
        }
    }
}