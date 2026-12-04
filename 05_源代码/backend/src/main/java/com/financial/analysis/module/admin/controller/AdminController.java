package com.financial.analysis.module.admin.controller;

import com.financial.analysis.common.Result;
import com.financial.analysis.domain.Notification;
import com.financial.analysis.domain.SysAnnouncement;
import com.financial.analysis.domain.SysUser;
import com.financial.analysis.mapper.NotificationMapper;
import com.financial.analysis.mapper.SysAnnouncementMapper;
import com.financial.analysis.mapper.SysUserMapper;
import com.financial.analysis.security.UserContext;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 后台管理与消息通知模块。
 * 一期：系统管理仅展示用户角色（不可编辑）；消息通知列表与未读数由前端写死为 0。
 */
@RestController
@RequestMapping("/api")
public class AdminController {

    private final SysUserMapper userMapper;
    private final NotificationMapper notificationMapper;
    private final SysAnnouncementMapper announcementMapper;

    public AdminController(SysUserMapper userMapper,
                           NotificationMapper notificationMapper,
                           SysAnnouncementMapper announcementMapper) {
        this.userMapper = userMapper;
        this.notificationMapper = notificationMapper;
        this.announcementMapper = announcementMapper;
    }

    /** 系统管理：展示所有注册用户的角色信息（仅管理员访问，一期只读） */
    @GetMapping("/users")
    public Result<List<SysUser>> listUsers() {
        List<SysUser> users = userMapper.selectList(new SysUser());
        users.forEach(u -> u.setPasswordHash(null));
        return Result.ok(users);
    }

    @GetMapping("/notifications")
    public Result<List<Notification>> myNotifications(@RequestParam(required = false) Integer isRead) {
        Notification probe = new Notification();
        probe.setUserId(UserContext.getUserId());
        if (isRead != null) {
            probe.setIsRead(isRead);
        }
        return Result.ok(notificationMapper.selectList(probe));
    }

    @PutMapping("/notifications/{id}/read")
    public Result<Void> markRead(@PathVariable Long id) {
        Notification update = new Notification();
        update.setNotificationId(id);
        update.setIsRead(1);
        update.setReadAt(LocalDateTime.now());
        notificationMapper.updateById(update);
        return Result.ok();
    }

    @GetMapping("/announcements")
    public Result<List<SysAnnouncement>> announcements() {
        SysAnnouncement probe = new SysAnnouncement();
        probe.setStatus("PUBLISHED");
        return Result.ok(announcementMapper.selectList(probe));
    }

    @PostMapping("/announcements")
    public Result<Long> publish(@RequestBody SysAnnouncement announcement) {
        announcement.setPublisherId(UserContext.getUserId());
        announcement.setStatus("PUBLISHED");
        announcement.setPublishedAt(LocalDateTime.now());
        announcementMapper.insert(announcement);
        return Result.ok(announcement.getAnnouncementId());
    }
}
