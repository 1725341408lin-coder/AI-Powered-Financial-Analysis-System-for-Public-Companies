package com.financial.analysis.module.ai.service.impl;

import com.financial.analysis.common.BusinessException;
import com.financial.analysis.module.ai.service.AiConfigService;
import com.financial.analysis.module.ai.service.AIGatewayService;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

/**
 * 大模型 API 网关默认实现：通过 HTTP 调用外部 AI 大模型接口（OpenAI 兼容，含 OpenCodeGo 中转）。
 * 配置从 AiConfigService 运行时读取，可在前端「系统管理 → AI 模型设置」里修改。
 */
@Service
public class AIGatewayServiceImpl implements AIGatewayService {

    private final RestTemplate restTemplate;
    private final AiConfigService aiConfigService;

    public AIGatewayServiceImpl(AiConfigService aiConfigService) {
        org.springframework.http.client.SimpleClientHttpRequestFactory factory =
                new org.springframework.http.client.SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(10_000);
        factory.setReadTimeout(120_000);
        this.restTemplate = new RestTemplate(factory);
        this.aiConfigService = aiConfigService;
    }

    /**
     * 规范化接口地址：自动补齐协议、去掉尾部斜杠、补全 /v1/chat/completions 路径。
     */
    private String normalizeUrl(String raw) {
        if (raw == null) {
            return null;
        }
        String u = raw.trim();
        if (u.isEmpty()) {
            return null;
        }
        if (!u.startsWith("http://") && !u.startsWith("https://")) {
            u = "https://" + u;
        }
        while (u.endsWith("/")) {
            u = u.substring(0, u.length() - 1);
        }
        if (!u.endsWith("/chat/completions")) {
            if (u.endsWith("/v1")) {
                u = u + "/chat/completions";
            } else if (!u.contains("/v1")) {
                u = u + "/v1/chat/completions";
            }
        }
        return u;
    }

    @Override
    public String generate(String question, String context) {
        Map<String, String> cfg = aiConfigService.getConfig();
        String apiUrl = normalizeUrl(cfg.getOrDefault("url", ""));
        String apiKey = cfg.getOrDefault("key", "");
        String model = cfg.getOrDefault("model", "");

        if (apiUrl == null) {
            throw new BusinessException("请先在「AI 设置」中填写 API 地址，例如 https://api.openai.com/v1/chat/completions");
        }
        if (apiKey == null || apiKey.isBlank()) {
            throw new BusinessException("请先在「AI 设置」中填写 API Key");
        }
        if (model == null || model.isBlank()) {
            throw new BusinessException("请先在「AI 设置」中填写模型名称，例如 gpt-4o-mini 或 deepseek-chat");
        }
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (apiKey != null && !apiKey.isBlank()) {
            headers.set("Authorization", "Bearer " + apiKey);
        }
        Map<String, Object> body = Map.of(
                "model", model == null ? "" : model,
                "messages", List.of(
                        Map.of("role", "system", "content",
                                "你是上市公司财务分析助手。你会收到某份财务报表的结构化数据与同期财务指标，"
                                        + "请严格基于这些数据回答问题，回答简洁专业；数据中没有的内容请明确说明无法判断，不要编造数字。"),
                        Map.of("role", "user", "content", "数据上下文：\n" + context + "\n\n用户问题：" + question)
                )
        );
        HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
        ResponseEntity<Map> resp;
        try {
            resp = restTemplate.postForEntity(java.net.URI.create(apiUrl), request, Map.class);
        } catch (Exception e) {
            String msg = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            throw new BusinessException("请求 " + apiUrl + " 失败：" + msg
                    + "（请检查地址、Key 与模型名是否正确，或该接口是否需要代理）");
        }
        Map<String, Object> respBody = resp.getBody();
        if (respBody == null) {
            throw new BusinessException("AI 网关返回为空");
        }
        try {
            List<Map<String, Object>> choices = (List<Map<String, Object>>) respBody.get("choices");
            Map<String, Object> first = choices.get(0);
            Map<String, Object> message = (Map<String, Object>) first.get("message");
            Object content = message.get("content");
            return content == null ? "" : content.toString();
        } catch (Exception e) {
            throw new BusinessException("AI 网关响应格式无法解析");
        }
    }
}
