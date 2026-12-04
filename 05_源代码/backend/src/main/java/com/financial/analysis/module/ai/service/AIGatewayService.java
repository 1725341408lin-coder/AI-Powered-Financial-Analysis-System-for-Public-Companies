package com.financial.analysis.module.ai.service;

import com.financial.analysis.domain.ChatMessage;

/**
 * 大模型 API 网关：封装外部 AI 大模型的调用（一期采用 API 接口，非本地部署）。
 */
public interface AIGatewayService {

    /**
     * 根据用户问题与上下文生成 AI 纯文本答案。
     *
     * @param question 用户问题
     * @param context  数据上下文（公司/年度范围等结构化摘要）
     * @return AI 生成的答案文本
     */
    String generate(String question, String context);
}
