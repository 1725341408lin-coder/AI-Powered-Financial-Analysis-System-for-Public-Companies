package com.financial.analysis.module.ai.service.impl;

import com.financial.analysis.domain.SysParam;
import com.financial.analysis.mapper.SysParamMapper;
import com.financial.analysis.module.ai.service.AiConfigService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * AI 配置：内存缓存 + 数据库持久化（sys_param）。
 * 首次启动从数据库读取；前端保存时同步写入数据库，重启后仍生效。
 */
@Slf4j
@Service
public class AiConfigServiceImpl implements AiConfigService {

    private static final String K_URL = "ai.api.url";
    private static final String K_KEY = "ai.api.key";
    private static final String K_MODEL = "ai.api.model";

    private final Map<String, String> config = new ConcurrentHashMap<>();
    private final SysParamMapper paramMapper;

    public AiConfigServiceImpl(
            @Value("${ai.api.url:}") String url,
            @Value("${ai.api.key:}") String key,
            @Value("${ai.api.model:}") String model,
            SysParamMapper paramMapper) {
        this.paramMapper = paramMapper;
        config.put("url", url == null ? "" : url);
        config.put("key", key == null ? "" : key);
        config.put("model", model == null ? "" : model);
        loadFromDb();
    }

    private void loadFromDb() {
        try {
            SysParam probe = new SysParam();
            probe.setParamKey(null);
            for (SysParam p : paramMapper.selectList(probe)) {
                String k = p.getParamKey();
                String v = p.getParamValue() == null ? "" : p.getParamValue();
                if (K_URL.equals(k)) {
                    config.put("url", v);
                } else if (K_KEY.equals(k)) {
                    config.put("key", v);
                } else if (K_MODEL.equals(k)) {
                    config.put("model", v);
                }
            }
        } catch (Exception e) {
            log.warn("读取 AI 配置失败，使用默认值：{}", e.getMessage());
        }
    }

    @Override
    public Map<String, String> getConfig() {
        return new LinkedHashMap<>(config);
    }

    @Override
    public void updateConfig(Map<String, String> c) {
        if (c.containsKey("url")) {
            config.put("url", nullSafe(c.get("url")));
            saveParam(K_URL, "AI 接口地址", config.get("url"));
        }
        if (c.containsKey("key")) {
            config.put("key", nullSafe(c.get("key")));
            saveParam(K_KEY, "AI 接口 Key", config.get("key"));
        }
        if (c.containsKey("model")) {
            config.put("model", nullSafe(c.get("model")));
            saveParam(K_MODEL, "AI 模型名称", config.get("model"));
        }
    }

    private void saveParam(String key, String name, String value) {
        try {
            SysParam probe = new SysParam();
            probe.setParamKey(key);
            List<SysParam> existing = paramMapper.selectList(probe);
            if (!existing.isEmpty()) {
                SysParam upd = new SysParam();
                upd.setParamId(existing.get(0).getParamId());
                upd.setParamValue(value);
                paramMapper.updateById(upd);
                return;
            }
            SysParam p = new SysParam();
            p.setParamKey(key);
            p.setParamName(name);
            p.setParamValue(value == null ? "" : value);
            p.setParamType("STRING");
            paramMapper.insert(p);
        } catch (Exception e) {
            log.warn("保存 AI 配置失败：{}", e.getMessage());
        }
    }

    private static String nullSafe(String s) {
        return s == null ? "" : s.trim();
    }
}