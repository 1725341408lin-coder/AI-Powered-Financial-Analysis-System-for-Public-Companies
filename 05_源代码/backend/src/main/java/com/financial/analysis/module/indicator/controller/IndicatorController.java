package com.financial.analysis.module.indicator.controller;

import com.financial.analysis.common.Result;
import com.financial.analysis.domain.FinancialIndicator;
import com.financial.analysis.domain.IndicatorAlert;
import com.financial.analysis.module.indicator.service.IndicatorService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 指标计算与预警模块。
 */
@RestController
@RequestMapping("/api")
public class IndicatorController {

    private final IndicatorService indicatorService;

    public IndicatorController(IndicatorService indicatorService) {
        this.indicatorService = indicatorService;
    }

    @GetMapping("/indicators")
    public Result<List<FinancialIndicator>> list(@RequestParam(required = false) Long companyId,
                                                 @RequestParam(required = false) String indicatorCode,
                                                 @RequestParam(required = false) String reportType,
                                                 @RequestParam(required = false) String reportDate) {
        return Result.ok(indicatorService.list(companyId, indicatorCode, reportType, reportDate));
    }

    /**
     * 触发指标计算；reportDate 为空表示计算该公司全部报告期。
     */
    @PostMapping("/indicators/calc")
    public Result<Integer> calc(@RequestParam Long companyId,
                                @RequestParam(required = false) String reportDate) {
        return Result.ok(indicatorService.calc(companyId, reportDate));
    }

    @GetMapping("/alerts")
    public Result<List<IndicatorAlert>> alerts(@RequestParam(required = false) String alertStatus) {
        return Result.ok(indicatorService.alerts(alertStatus));
    }

    @PutMapping("/alerts/{id}/status")
    public Result<Void> handleAlert(@PathVariable Long id, @RequestParam String alertStatus) {
        indicatorService.handleAlert(id, alertStatus);
        return Result.ok();
    }
}