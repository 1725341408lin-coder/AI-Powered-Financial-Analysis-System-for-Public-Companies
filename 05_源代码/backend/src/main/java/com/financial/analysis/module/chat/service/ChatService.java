package com.financial.analysis.module.chat.service;

import com.financial.analysis.domain.ChatMessage;
import com.financial.analysis.domain.ChatSession;

import java.util.List;

public interface ChatService {

    /**
     * 新建会话。
     *
     * @param reportIds 关联的报表集合（可多选；为空表示不绑定具体报表）
     */
    Long createSession(Long userId, String title, Long companyId, List<Long> reportIds);

    List<ChatSession> listSessions(Long userId, Integer isSaved);

    /** 查询会话已关联的报表主键集合 */
    List<Long> listReportIds(Long sessionId);

    /** 查询会话的历史消息，按序号升序 */
    List<ChatMessage> listMessages(Long sessionId);

    ChatMessage send(Long userId, Long sessionId, String content);

    void saveSession(Long userId, Long sessionId);
}