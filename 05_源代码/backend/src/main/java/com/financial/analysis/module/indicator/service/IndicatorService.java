package com.financial.analysis.module.indicator.service;

import com.financial.analysis.domain.FinancialIndicator;
import com.financial.analysis.domain.IndicatorAlert;

import java.util.List;

public interface IndicatorService {

    List<FinancialIndicator> list(Long companyId, String indicatorCode, String reportType, String reportDate);

    /**
     * 计算指标。
     *
     * @param reportDate 报告日期 yyyy-MM-dd；传 null 表示计算该公司全部报告期
     */
    int calc(Long companyId, String reportDate);

    List<IndicatorAlert> alerts(String alertStatus);

    void handleAlert(Long alertId, String alertStatus);
}