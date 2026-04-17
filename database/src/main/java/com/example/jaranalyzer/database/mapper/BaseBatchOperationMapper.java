package com.example.jaranalyzer.database.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;


/**
 * @author e-tong.cheng
 */
public interface BaseBatchOperationMapper<T> extends BaseMapper<T> {
    int insertBatchSomeColumn(List<T> list);
}
