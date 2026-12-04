package com.financial.analysis.module.ai.controller;

import com.financial.analysis.common.Result;
import com.financial.analysis.module.ai.service.AIGatewayService;
import com.financial.analysis.module.ai.service.AiConfigService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * AI 配置接口：前端「系统管理 → AI 模型设置」读写大模型网关配置。
 */
@RestController
@RequestMapping("/api/ai")
public class AiConfigController {

    private final AiConfigService aiConfigService;
    private final AIGatewayService aiGatewayService;

    public AiConfigController(AiConfigService aiConfigService, AIGatewayService aiGatewayService) {
        this.aiConfigService = aiConfigService;
        this.aiGatewayService = aiGatewayService;
    }

    @GetMapping("/config")
    public Result<Map<String, String>> getConfig() {
        return Result.ok(aiConfigService.getConfig());
    }

    @PutMapping("/config")
    public Result<Void> updateConfig(@RequestBody Map<String, String> config) {
        aiConfigService.updateConfig(config);
        return Result.ok();
    }

    /**
     * 测试当前 AI 配置是否可用：发一条简单问题并返回模型回复。
     */
    @PostMapping("/test")
    public Result<String> test() {
        return Result.ok(aiGatewayService.generate("你好，请回复“连接成功”四个字。", "无"));
    }
}
