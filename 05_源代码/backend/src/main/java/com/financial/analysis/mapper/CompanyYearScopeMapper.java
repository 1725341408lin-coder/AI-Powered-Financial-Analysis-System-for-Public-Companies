package com.financial.analysis.mapper;

import com.financial.analysis.domain.CompanyYearScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface CompanyYearScopeMapper {

    int insert(CompanyYearScope record);

    int updateById(CompanyYearScope record);

    int deleteById(@Param("id") Long scopeId);

    CompanyYearScope selectById(@Param("id") Long scopeId);

    List<CompanyYearScope> selectList(CompanyYearScope record);

    long count(CompanyYearScope record);

}
