package com.example.jaranalyzer.database.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.jaranalyzer.model.ImpactAnalysisResult;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ImpactAnalysisResultMapper extends BaseBatchOperationMapper<ImpactAnalysisResult> {

    @Select("SELECT DISTINCT callee_full_method FROM method_call WHERE caller_full_method = #{fullMethodName} AND version = #{version}")
    List<String> findCallees(@Param("fullMethodName") String fullMethodName, @Param("version") String version);

    @Select("SELECT DISTINCT caller_full_method FROM method_call WHERE callee_full_method = #{fullMethodName} AND version = #{version}")
    List<String> findCallers(@Param("fullMethodName") String fullMethodName, @Param("version") String version);

    @Select("SELECT DISTINCT jar_id FROM jar_info WHERE source_branch = #{branch} AND source_repo = #{repositoryId}")
    List<String> findJarIdsByBranch(@Param("branch") String branch, @Param("repositoryId") String repositoryId);

    @Select("SELECT version FROM jar_info WHERE jar_id = #{jarId}")
    String findVersionByJarId(@Param("jarId") String jarId);

}
