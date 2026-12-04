package com.financial.analysis.module.chat.controller;

import com.financial.analysis.common.Result;
import com.financial.analysis.domain.ChatMessage;
import com.financial.analysis.domain.ChatSession;
import com.financial.analysis.security.UserContext;
import com.financial.analysis.module.chat.service.ChatService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 智能对话助手模块：会话管理 + AI 问答。
 */
@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping("/sessions")
    public Result<Long> createSession(@RequestBody Map<String, Object> body) {
        Long companyId = body.get("company_id") == null ? null : Long.valueOf(body.get("company_id").toString());
        String title = body.get("title") == null ? null : body.get("title").toString();

        List<Long> reportIds = new ArrayList<>();
        Object raw = body.get("report_ids");
        if (raw instanceof List<?> list) {
            for (Object o : list) {
                if (o != null) {
                    reportIds.add(Long.valueOf(o.toString()));
                }
            }
        } else if (body.get("report_id") != null) {
            reportIds.add(Long.valueOf(body.get("report_id").toString()));
        }
        return Result.ok(chatService.createSession(UserContext.getUserId(), title, companyId, reportIds));
    }

    @GetMapping("/sessions/{id}/messages")
    public Result<List<ChatMessage>> messages(@PathVariable Long id) {
        return Result.ok(chatService.listMessages(id));
    }

    @GetMapping("/sessions/{id}/reports")
    public Result<List<Long>> sessionReports(@PathVariable Long id) {
        return Result.ok(chatService.listReportIds(id));
    }

    @GetMapping("/sessions")
    public Result<List<ChatSession>> listSessions(@RequestParam(required = false) Integer isSaved) {
        return Result.ok(chatService.listSessions(UserContext.getUserId(), isSaved));
    }

    @PostMapping("/sessions/{id}/messages")
    public Result<ChatMessage> send(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        String content = body.get("content") == null ? "" : body.get("content").toString();
        return Result.ok(chatService.send(UserContext.getUserId(), id, content));
    }

    @PutMapping("/sessions/{id}/save")
    public Result<Void> save(@PathVariable Long id) {
        chatService.saveSession(UserContext.getUserId(), id);
        return Result.ok();
    }
}
