package com.financial.analysis.mapper;

import com.financial.analysis.domain.SysAnnouncement;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SysAnnouncementMapper {

    int insert(SysAnnouncement record);

    int updateById(SysAnnouncement record);

    int deleteById(@Param("id") Long announcementId);

    SysAnnouncement selectById(@Param("id") Long announcementId);

    List<SysAnnouncement> selectList(SysAnnouncement record);

    long count(SysAnnouncement record);

}
