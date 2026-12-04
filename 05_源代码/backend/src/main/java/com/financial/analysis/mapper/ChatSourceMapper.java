package com.financial.analysis.mapper;

import com.financial.analysis.domain.ChatSource;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ChatSourceMapper {

    int insert(ChatSource record);

    int updateById(ChatSource record);

    int deleteById(@Param("id") Long sourceId);

    ChatSource selectById(@Param("id") Long sourceId);

    List<ChatSource> selectList(ChatSource record);

    long count(ChatSource record);

}
