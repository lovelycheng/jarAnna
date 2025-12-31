package com.example.jaranalyzer.database.repository;

import com.example.jaranalyzer.model.MethodCall;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MethodCallRepository extends JpaRepository<MethodCall, String> {
    // 可以添加自定义查询方法
}
