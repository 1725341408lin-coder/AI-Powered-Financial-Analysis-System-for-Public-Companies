package com.financial.analysis.mapper;

import com.financial.analysis.domain.ChatSession;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ChatSessionMapper {

    int insert(ChatSession record);

    int updateById(ChatSession record);

    int deleteById(@Param("id") Long sessionId);

    ChatSession selectById(@Param("id") Long sessionId);

    List<ChatSession> selectList(ChatSession record);

    long count(ChatSession record);

}
