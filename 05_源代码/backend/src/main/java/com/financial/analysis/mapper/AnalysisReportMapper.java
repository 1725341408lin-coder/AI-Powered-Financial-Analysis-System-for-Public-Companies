package com.financial.analysis.mapper;

import com.financial.analysis.domain.AnalysisReport;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AnalysisReportMapper {

    int insert(AnalysisReport record);

    int updateById(AnalysisReport record);

    int deleteById(@Param("id") Long reportFileId);

    AnalysisReport selectById(@Param("id") Long reportFileId);

    List<AnalysisReport> selectList(AnalysisReport record);

    long count(AnalysisReport record);

}
