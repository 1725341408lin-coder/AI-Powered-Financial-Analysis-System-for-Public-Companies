package com.financial.analysis.mapper;

import com.financial.analysis.domain.ReportItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ReportItemMapper {

    int insert(ReportItem record);

    int updateById(ReportItem record);

    int deleteById(@Param("id") Long itemId);

    ReportItem selectById(@Param("id") Long itemId);

    List<ReportItem> selectList(ReportItem record);

    long count(ReportItem record);

}
