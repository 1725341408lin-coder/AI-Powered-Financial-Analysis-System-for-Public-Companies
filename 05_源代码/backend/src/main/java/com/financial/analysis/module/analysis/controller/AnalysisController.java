package com.financial.analysis.module.analysis.controller;

import com.financial.analysis.common.Result;
import com.financial.analysis.domain.AnalysisPlan;
import com.financial.analysis.domain.AnalysisTask;
import com.financial.analysis.security.UserContext;
import com.financial.analysis.module.analysis.service.AnalysisService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 智能分析模块：方案 / 任务 / 结果。
 */
@RestController
@RequestMapping("/api/analysis")
public class AnalysisController {

    private final AnalysisService analysisService;

    public AnalysisController(AnalysisService analysisService) {
        this.analysisService = analysisService;
    }

    @PostMapping("/plans")
    public Result<Long> createPlan(@RequestBody AnalysisPlan plan) {
        return Result.ok(analysisService.createPlan(UserContext.getUserId(), plan));
    }

    @GetMapping("/plans")
    public Result<List<AnalysisPlan>> listPlans(@RequestParam(required = false) Integer shareScope) {
        return Result.ok(analysisService.listPlans(UserContext.getUserId(), shareScope));
    }

    @PostMapping("/tasks")
    public Result<Long> createTask(@RequestBody AnalysisTask task) {
        return Result.ok(analysisService.createTask(UserContext.getUserId(), task.getPlanId(),
                task.getCompanyId(), task.getYearStart(), task.getYearEnd()));
    }

    @GetMapping("/tasks/{id}")
    public Result<AnalysisTask> taskStatus(@PathVariable Long id) {
        return Result.ok(analysisService.taskStatus(id));
    }
}
