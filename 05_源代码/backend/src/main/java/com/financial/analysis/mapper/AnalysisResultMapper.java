package com.financial.analysis.mapper;

import com.financial.analysis.domain.AnalysisResult;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AnalysisResultMapper {

    int insert(AnalysisResult record);

    int updateById(AnalysisResult record);

    int deleteById(@Param("id") Long resultId);

    AnalysisResult selectById(@Param("id") Long resultId);

    List<AnalysisResult> selectList(AnalysisResult record);

    long count(AnalysisResult record);

}
