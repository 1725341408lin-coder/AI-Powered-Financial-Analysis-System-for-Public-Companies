package com.financial.analysis.mapper;

import com.financial.analysis.domain.IndicatorAlert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface IndicatorAlertMapper {

    int insert(IndicatorAlert record);

    int updateById(IndicatorAlert record);

    int deleteById(@Param("id") Long alertId);

    IndicatorAlert selectById(@Param("id") Long alertId);

    List<IndicatorAlert> selectList(IndicatorAlert record);

    long count(IndicatorAlert record);

}
