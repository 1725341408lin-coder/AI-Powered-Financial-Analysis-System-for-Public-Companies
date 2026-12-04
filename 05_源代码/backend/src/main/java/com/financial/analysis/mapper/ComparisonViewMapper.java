package com.financial.analysis.mapper;

import com.financial.analysis.domain.ComparisonView;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ComparisonViewMapper {

    int insert(ComparisonView record);

    int updateById(ComparisonView record);

    int deleteById(@Param("id") Long viewId);

    ComparisonView selectById(@Param("id") Long viewId);

    List<ComparisonView> selectList(ComparisonView record);

    long count(ComparisonView record);

}
