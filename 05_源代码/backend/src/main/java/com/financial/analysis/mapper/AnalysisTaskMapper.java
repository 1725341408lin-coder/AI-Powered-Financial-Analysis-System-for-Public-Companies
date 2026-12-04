package com.financial.analysis.mapper;

import com.financial.analysis.domain.AnalysisTask;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AnalysisTaskMapper {

    int insert(AnalysisTask record);

    int updateById(AnalysisTask record);

    int deleteById(@Param("id") Long taskId);

    AnalysisTask selectById(@Param("id") Long taskId);

    List<AnalysisTask> selectList(AnalysisTask record);

    long count(AnalysisTask record);

}
