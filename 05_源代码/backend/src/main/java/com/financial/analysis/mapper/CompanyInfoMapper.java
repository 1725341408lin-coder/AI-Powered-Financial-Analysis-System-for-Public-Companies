package com.financial.analysis.mapper;

import com.financial.analysis.domain.CompanyInfo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface CompanyInfoMapper {

    int insert(CompanyInfo record);

    int updateById(CompanyInfo record);

    int deleteById(@Param("id") Long companyId);

    CompanyInfo selectById(@Param("id") Long companyId);

    List<CompanyInfo> selectList(CompanyInfo record);

    long count(CompanyInfo record);

}
