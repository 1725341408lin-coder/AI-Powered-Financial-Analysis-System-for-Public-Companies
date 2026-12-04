package com.financial.analysis.mapper;

import com.financial.analysis.domain.FinancialIndicator;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface FinancialIndicatorMapper {

    int insert(FinancialIndicator record);

    int updateById(FinancialIndicator record);

    int deleteById(@Param("id") Long indicatorId);

    FinancialIndicator selectById(@Param("id") Long indicatorId);

    List<FinancialIndicator> selectList(FinancialIndicator record);

    long count(FinancialIndicator record);

}
