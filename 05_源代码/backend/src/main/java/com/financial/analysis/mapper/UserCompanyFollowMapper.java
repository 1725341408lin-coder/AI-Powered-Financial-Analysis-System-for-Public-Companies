package com.financial.analysis.mapper;

import com.financial.analysis.domain.UserCompanyFollow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface UserCompanyFollowMapper {

    int insert(UserCompanyFollow record);

    int updateById(UserCompanyFollow record);

    int deleteById(@Param("id") Long followId);

    UserCompanyFollow selectById(@Param("id") Long followId);

    List<UserCompanyFollow> selectList(UserCompanyFollow record);

    long count(UserCompanyFollow record);

}
