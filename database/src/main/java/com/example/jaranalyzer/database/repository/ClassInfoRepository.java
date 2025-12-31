package com.example.jaranalyzer.database.repository;

import com.example.jaranalyzer.model.ClassInfo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ClassInfoRepository extends JpaRepository<ClassInfo, String> {
    // 可以添加自定义查询方法
}
