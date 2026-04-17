package com.example.jaranalyzer.database.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.jaranalyzer.model.JarInfo;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface JarInfoMapper extends BaseBatchOperationMapper<JarInfo> {
}
