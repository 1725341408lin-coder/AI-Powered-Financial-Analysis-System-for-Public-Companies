package com.financial.analysis.mapper;

import com.financial.analysis.domain.AnalysisPlan;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AnalysisPlanMapper {

    int insert(AnalysisPlan record);

    int updateById(AnalysisPlan record);

    int deleteById(@Param("id") Long planId);

    AnalysisPlan selectById(@Param("id") Long planId);

    List<AnalysisPlan> selectList(AnalysisPlan record);

    long count(AnalysisPlan record);

}
