package com.financial.analysis.mapper;

import com.financial.analysis.domain.ChatSessionReport;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ChatSessionReportMapper {

    int insert(ChatSessionReport record);

    int updateById(ChatSessionReport record);

    int deleteById(@Param("id") Long sessionReportId);

    ChatSessionReport selectById(@Param("id") Long sessionReportId);

    List<ChatSessionReport> selectList(ChatSessionReport record);

    long count(ChatSessionReport record);

}
