package com.financial.analysis.module.ai.service;

import java.util.Map;

/**
 * AI 配置服务：运行时读写大模型网关配置，供前端设置页保存 OpenCodeGo / OpenAI 兼容 key。
 */
public interface AiConfigService {

    Map<String, String> getConfig();

    void updateConfig(Map<String, String> config);
}
