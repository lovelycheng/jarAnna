package com.example.jaranalyzer.database.repository;

import com.example.jaranalyzer.model.JarInfo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface JarInfoRepository extends JpaRepository<JarInfo, String> {
    // 可以添加自定义查询方法

}
