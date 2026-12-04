package com.financial.analysis.mapper;

import com.financial.analysis.domain.SysDict;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SysDictMapper {

    int insert(SysDict record);

    int updateById(SysDict record);

    int deleteById(@Param("id") Long dictId);

    SysDict selectById(@Param("id") Long dictId);

    List<SysDict> selectList(SysDict record);

    long count(SysDict record);

}
