package com.example.jaranalyzer.database;

import java.sql.*;
import java.util.Properties;

public class DBConnectionManager {
    private static final String DB_URL = "jdbc:mysql://localhost:3306/jar_analyzer?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    private static final String DB_USER = "root";
    private static final String DB_PASSWORD = "password";
    private static Connection connection;

    // 私有化构造函数，避免外部实例化
    private DBConnectionManager() {
    }

    // 获取数据库连接
    public static synchronized Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            Properties properties = new Properties();
            properties.setProperty("user", DB_USER);
            properties.setProperty("password", DB_PASSWORD);
            properties.setProperty("useUnicode", "true");
            properties.setProperty("characterEncoding", "UTF-8");
            
            connection = DriverManager.getConnection(DB_URL, properties);
        }
        return connection;
    }

    // 关闭数据库连接
    public static synchronized void closeConnection() {
        if (connection != null) {
            try {
                connection.close();
                connection = null;
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    // 测试数据库连接
    public static boolean testConnection() {
        try (Connection conn = getConnection()) {
            return conn != null && !conn.isClosed();
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // 执行SQL脚本（用于初始化数据库）
    public static void executeScript(String script) throws SQLException {
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {
            
            // 设置自动提交为false，确保脚本要么全部执行成功，要么全部回滚
            conn.setAutoCommit(false);
            
            try {
                // 分割SQL语句（简单实现，仅处理分号分隔的情况）
                String[] sqlStatements = script.split(";");
                
                for (String sql : sqlStatements) {
                    sql = sql.trim();
                    if (!sql.isEmpty()) {
                        stmt.execute(sql);
                    }
                }
                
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