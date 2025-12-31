package com.example.jaranalyzer.database.dao;

import com.example.jaranalyzer.model.JarInfo;
import com.example.jaranalyzer.database.DBConnectionManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;

public class JarInfoDAO {

    private static final String INSERT_JAR_INFO = "" +
            "INSERT INTO jar_info (jar_id, jar_name, jar_path, version, create_time, analyze_time, source_repo, source_branch, source_commit_id) " +
            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

    public void insertJarInfo(JarInfo jarInfo) throws SQLException {
        try (Connection conn = DBConnectionManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(INSERT_JAR_INFO)) {
            
            stmt.setString(1, jarInfo.getJarId());
            stmt.setString(2, jarInfo.getJarName());
            stmt.setString(3, jarInfo.getJarPath());
            stmt.setString(4, jarInfo.getVersion());
            stmt.setTimestamp(5, Timestamp.valueOf(jarInfo.getCreateTime()));
            stmt.setTimestamp(6, Timestamp.valueOf(jarInfo.getAnalyzeTime()));
            stmt.setString(7, jarInfo.getSourceRepo());
            stmt.setString(8, jarInfo.getSourceBranch());
            stmt.setString(9, jarInfo.getSourceCommitId());
            
            stmt.executeUpdate();
        }
    }

    private static final String UPDATE_JAR_INFO = "" +
            "UPDATE jar_info SET jar_name = ?, jar_path = ?, analyze_time = ?, source_repo = ?, source_branch = ?, source_commit_id = ? " +
            "WHERE jar_id = ? AND version = ?";

    public void updateJarInfo(JarInfo jarInfo) throws SQLException {
        try (Connection conn = DBConnectionManager.getConnection();
             PreparedStatement stmt = conn.prepareStatement(UPDATE_JAR_INFO)) {
            
            stmt.setString(1, jarInfo.getJarName());
            stmt.setString(2, jarInfo.getJarPath());
            stmt.setTimestamp(3, Timestamp.valueOf(jarInfo.getAnalyzeTime()));
            stmt.setString(4, jarInfo.getSourceRepo());
            stmt.setString(5, jarInfo.getSourceBranch());
            stmt.setString(6, jarInfo.getSourceCommitId());
            stmt.setString(7, jarInfo.getJarId());
            stmt.setString(8, jarInfo.getVersion());
            
            stmt.executeUpdate();
        }
    }

    private static final String SELECT_JAR_INFO_BY_ID = "SELECT * FROM jar_info WHERE jar_id = ?";

    public JarInfo selectJarInfoById(String jarId) throws SQLException {
        // 实现查询逻辑
        return null;
    }
}