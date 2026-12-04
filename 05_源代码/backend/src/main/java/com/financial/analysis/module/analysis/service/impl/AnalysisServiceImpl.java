package com.financial.analysis.module.analysis.service.impl;

import com.financial.analysis.common.BusinessException;
import com.financial.analysis.common.ErrorCode;
import com.financial.analysis.domain.AnalysisPlan;
import com.financial.analysis.domain.AnalysisTask;
import com.financial.analysis.mapper.AnalysisPlanMapper;
import com.financial.analysis.mapper.AnalysisTaskMapper;
import com.financial.analysis.module.analysis.service.AnalysisService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AnalysisServiceImpl implements AnalysisService {

    private final AnalysisPlanMapper planMapper;
    private final AnalysisTaskMapper taskMapper;

    public AnalysisServiceImpl(AnalysisPlanMapper planMapper, AnalysisTaskMapper taskMapper) {
        this.planMapper = planMapper;
        this.taskMapper = taskMapper;
    }

    @Override
    @Transactional
    public Long createPlan(Long userId, AnalysisPlan plan) {
        plan.setUserId(userId);
        planMapper.insert(plan);
        return plan.getPlanId();
    }

    @Override
    public List<AnalysisPlan> listPlans(Long userId, Integer shareScope) {
        AnalysisPlan probe = new AnalysisPlan();
        probe.setUserId(userId);
        if (shareScope != null) {
            probe.setShareScope(shareScope);
        }
        return planMapper.selectList(probe);
    }

    @Override
    @Transactional
    public Long createTask(Long userId, Long planId, Long companyId, Integer yearStart, Integer yearEnd) {
        AnalysisTask task = new AnalysisTask();
        task.setTaskNo("TASK" + java.time.LocalDateTime.now()
                .format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + java.util.UUID.randomUUID().toString().substring(0, 4));
        task.setUserId(userId);
        task.setPlanId(planId);
        task.setCompanyId(companyId);
        task.setYearStart(yearStart);
        task.setYearEnd(yearEnd);
        task.setTaskType("CUSTOM");
        task.setEngineType("SQL");
        task.setStatus("DRAFT");
        task.setProgress(java.math.BigDecimal.ZERO);
        task.setRetryCount(0);
        taskMapper.insert(task);
        return task.getTaskId();
    }

    @Override
    public AnalysisTask taskStatus(Long taskId) {
        AnalysisTask task = taskMapper.selectById(taskId);
        if (task == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return task;
    }
}
