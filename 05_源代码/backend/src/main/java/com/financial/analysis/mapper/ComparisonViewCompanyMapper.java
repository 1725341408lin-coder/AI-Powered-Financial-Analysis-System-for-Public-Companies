package com.financial.analysis.mapper;

import com.financial.analysis.domain.ComparisonViewCompany;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ComparisonViewCompanyMapper {

    int insert(ComparisonViewCompany record);

    int updateById(ComparisonViewCompany record);

    int deleteById(@Param("id") Long viewCompanyId);

    ComparisonViewCompany selectById(@Param("id") Long viewCompanyId);

    List<ComparisonViewCompany> selectList(ComparisonViewCompany record);

    long count(ComparisonViewCompany record);

}
