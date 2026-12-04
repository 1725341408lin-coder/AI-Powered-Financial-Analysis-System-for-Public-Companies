package com.financial.analysis.mapper;

import com.financial.analysis.domain.SysLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SysLogMapper {

    int insert(SysLog record);

    int updateById(SysLog record);

    int deleteById(@Param("id") Long logId);

    SysLog selectById(@Param("id") Long logId);

    List<SysLog> selectList(SysLog record);

    long count(SysLog record);

}
