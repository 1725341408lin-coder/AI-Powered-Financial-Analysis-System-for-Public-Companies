package com.financial.analysis.mapper;

import com.financial.analysis.domain.ChatMessage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ChatMessageMapper {

    int insert(ChatMessage record);

    int updateById(ChatMessage record);

    int deleteById(@Param("id") Long messageId);

    ChatMessage selectById(@Param("id") Long messageId);

    List<ChatMessage> selectList(ChatMessage record);

    long count(ChatMessage record);

}
