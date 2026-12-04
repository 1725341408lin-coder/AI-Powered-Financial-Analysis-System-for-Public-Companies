package com.financial.analysis.mapper;

import com.financial.analysis.domain.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SysUserMapper {

    int insert(SysUser record);

    int updateById(SysUser record);

    int deleteById(@Param("id") Long userId);

    SysUser selectById(@Param("id") Long userId);

    List<SysUser> selectList(SysUser record);

    long count(SysUser record);

}
