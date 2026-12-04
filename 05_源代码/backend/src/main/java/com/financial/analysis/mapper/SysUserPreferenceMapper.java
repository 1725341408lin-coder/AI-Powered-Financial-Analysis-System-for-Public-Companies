package com.financial.analysis.mapper;

import com.financial.analysis.domain.SysUserPreference;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SysUserPreferenceMapper {

    int insert(SysUserPreference record);

    int updateById(SysUserPreference record);

    int deleteById(@Param("id") Long userId);

    SysUserPreference selectById(@Param("id") Long userId);

    List<SysUserPreference> selectList(SysUserPreference record);

    long count(SysUserPreference record);

}
