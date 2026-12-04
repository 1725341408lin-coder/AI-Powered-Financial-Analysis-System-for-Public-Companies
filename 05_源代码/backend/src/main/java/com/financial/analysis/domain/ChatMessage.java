package com.financial.analysis.domain;

import lombok.Data;

/**
 * 实体：chat_message
 */
@Data
public class ChatMessage {

    /** 消息主键 */
    private Long messageId;
    /** 所属会话 */
    private Long sessionId;
    /** 会话内消息序号 */
    private Integer sequenceNo;
    /** 消息角色：USER/ASSISTANT/SYSTEM */
    private String messageRole;
    /** 消息纯文本内容 */
    private String content;
    /** 生成状态：STREAMING/SUCCESS/FAILED */
    private String generationStatus;
    /** 模型名称 */
    private String modelName;
    /** 生成失败原因 */
    private String errorMessage;
    /** 创建时间 */
    private java.time.LocalDateTime createdAt;
}
