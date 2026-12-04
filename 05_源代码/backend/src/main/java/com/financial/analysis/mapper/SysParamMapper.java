package com.financial.analysis.mapper;

import com.financial.analysis.domain.SysParam;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SysParamMapper {

    int insert(SysParam record);

    int updateById(SysParam record);

    int deleteById(@Param("id") Long paramId);

    SysParam selectById(@Param("id") Long paramId);

    List<SysParam> selectList(SysParam record);

    long count(SysParam record);

}
