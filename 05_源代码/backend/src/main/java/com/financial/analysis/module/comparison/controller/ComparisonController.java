package com.financial.analysis.module.comparison.controller;

import com.financial.analysis.common.Result;
import com.financial.analysis.domain.ComparisonView;
import com.financial.analysis.mapper.ComparisonViewMapper;
import com.financial.analysis.security.UserContext;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 对比分析模块：2-5 家公司同指标对比。
 */
@RestController
@RequestMapping("/api/comparisons")
public class ComparisonController {

    private final ComparisonViewMapper comparisonViewMapper;

    public ComparisonController(ComparisonViewMapper comparisonViewMapper) {
        this.comparisonViewMapper = comparisonViewMapper;
    }

    @PostMapping
    public Result<Long> create(@RequestBody ComparisonView view) {
        view.setUserId(UserContext.getUserId());
        comparisonViewMapper.insert(view);
        return Result.ok(view.getViewId());
    }

    @GetMapping
    public Result<List<ComparisonView>> list() {
        ComparisonView probe = new ComparisonView();
        probe.setUserId(UserContext.getUserId());
        return Result.ok(comparisonViewMapper.selectList(probe));
    }

    @GetMapping("/{id}")
    public Result<ComparisonView> detail(@PathVariable Long id) {
        return Result.ok(comparisonViewMapper.selectById(id));
    }
}
