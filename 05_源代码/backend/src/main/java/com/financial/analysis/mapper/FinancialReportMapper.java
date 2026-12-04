package com.financial.analysis.mapper;

import com.financial.analysis.domain.FinancialReport;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface FinancialReportMapper {

    int insert(FinancialReport record);

    int updateById(FinancialReport record);

    int deleteById(@Param("id") Long reportId);

    FinancialReport selectById(@Param("id") Long reportId);

    List<FinancialReport> selectList(FinancialReport record);

    long count(FinancialReport record);

}
