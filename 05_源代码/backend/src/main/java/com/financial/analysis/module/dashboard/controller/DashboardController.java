package com.financial.analysis.module.dashboard.controller;

import com.financial.analysis.common.Result;
import com.financial.analysis.domain.CompanyInfo;
import com.financial.analysis.domain.FinancialReport;
import com.financial.analysis.domain.ChatSession;
import com.financial.analysis.domain.IndicatorAlert;
import com.financial.analysis.mapper.CompanyInfoMapper;
import com.financial.analysis.mapper.FinancialReportMapper;
import com.financial.analysis.mapper.ChatSessionMapper;
import com.financial.analysis.mapper.IndicatorAlertMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 工作台统计接口。
 */
@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final CompanyInfoMapper companyMapper;
    private final FinancialReportMapper reportMapper;
    private final ChatSessionMapper sessionMapper;
    private final IndicatorAlertMapper alertMapper;

    public DashboardController(CompanyInfoMapper companyMapper,
                               FinancialReportMapper reportMapper,
                               ChatSessionMapper sessionMapper,
                               IndicatorAlertMapper alertMapper) {
        this.companyMapper = companyMapper;
        this.reportMapper = reportMapper;
        this.sessionMapper = sessionMapper;
        this.alertMapper = alertMapper;
    }

    @GetMapping("/stats")
    public Result<Map<String, Object>> stats() {
        CompanyInfo companyProbe = new CompanyInfo();
        companyProbe.setStatus(1);
        FinancialReport reportProbe = new FinancialReport();
        reportProbe.setDataStatus(1);
        IndicatorAlert alertProbe = new IndicatorAlert();
        alertProbe.setAlertStatus("PENDING");

        Map<String, Object> m = new HashMap<>();
        m.put("companyCount", companyMapper.count(companyProbe));
        m.put("reportCount", reportMapper.count(reportProbe));
        m.put("sessionCount", sessionMapper.count(new ChatSession()));
        m.put("alertCount", alertMapper.count(alertProbe));
        return Result.ok(m);
    }
}
