package com.financial.analysis.mapper;

import com.financial.analysis.domain.AnalysisPlanIndicator;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AnalysisPlanIndicatorMapper {

    int insert(AnalysisPlanIndicator record);

    int updateById(AnalysisPlanIndicator record);

    int deleteById(@Param("id") Long planItemId);

    AnalysisPlanIndicator selectById(@Param("id") Long planItemId);

    List<AnalysisPlanIndicator> selectList(AnalysisPlanIndicator record);

    long count(AnalysisPlanIndicator record);

}
