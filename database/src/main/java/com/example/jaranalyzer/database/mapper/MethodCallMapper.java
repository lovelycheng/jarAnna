package com.example.jaranalyzer.database.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.jaranalyzer.model.MethodCall;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MethodCallMapper extends BaseBatchOperationMapper<MethodCall> {
}
