package com.financial.analysis.module.analysis.service;

import com.financial.analysis.domain.AnalysisPlan;
import com.financial.analysis.domain.AnalysisTask;

import java.util.List;

public interface AnalysisService {

    Long createPlan(Long userId, AnalysisPlan plan);

    List<AnalysisPlan> listPlans(Long userId, Integer shareScope);

    Long createTask(Long userId, Long planId, Long companyId, Integer yearStart, Integer yearEnd);

    AnalysisTask taskStatus(Long taskId);
}
