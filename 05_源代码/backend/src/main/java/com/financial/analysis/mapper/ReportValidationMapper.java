package com.financial.analysis.mapper;

import com.financial.analysis.domain.ReportValidation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ReportValidationMapper {

    int insert(ReportValidation record);

    int updateById(ReportValidation record);

    int deleteById(@Param("id") Long validationId);

    ReportValidation selectById(@Param("id") Long validationId);

    List<ReportValidation> selectList(ReportValidation record);

    long count(ReportValidation record);

}
