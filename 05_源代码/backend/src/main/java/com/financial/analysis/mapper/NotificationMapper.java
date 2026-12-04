package com.financial.analysis.mapper;

import com.financial.analysis.domain.Notification;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface NotificationMapper {

    int insert(Notification record);

    int updateById(Notification record);

    int deleteById(@Param("id") Long notificationId);

    Notification selectById(@Param("id") Long notificationId);

    List<Notification> selectList(Notification record);

    long count(Notification record);

}
