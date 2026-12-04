package com.financial.analysis.mapper;

import com.financial.analysis.domain.SysRole;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SysRoleMapper {

    int insert(SysRole record);

    int updateById(SysRole record);

    int deleteById(@Param("id") String roleCode);

    SysRole selectById(@Param("id") String roleCode);

    List<SysRole> selectList(SysRole record);

    long count(SysRole record);

}
