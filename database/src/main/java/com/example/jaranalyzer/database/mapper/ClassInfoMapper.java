package com.example.jaranalyzer.database.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.jaranalyzer.model.ClassInfo;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ClassInfoMapper extends BaseBatchOperationMapper<ClassInfo> {
}
