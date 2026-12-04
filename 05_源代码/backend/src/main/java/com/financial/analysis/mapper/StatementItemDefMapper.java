package com.financial.analysis.mapper;

import com.financial.analysis.domain.StatementItemDef;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface StatementItemDefMapper {

    int insert(StatementItemDef record);

    int updateById(StatementItemDef record);

    int deleteById(@Param("id") Long itemDefId);

    StatementItemDef selectById(@Param("id") Long itemDefId);

    List<StatementItemDef> selectList(StatementItemDef record);

    long count(StatementItemDef record);

}
