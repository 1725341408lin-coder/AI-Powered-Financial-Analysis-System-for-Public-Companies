package com.financial.analysis.module.company.controller;

import com.financial.analysis.common.PageResult;
import com.financial.analysis.common.Result;
import com.financial.analysis.domain.CompanyInfo;
import com.financial.analysis.security.UserContext;
import com.financial.analysis.module.company.service.CompanyService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 公司档案管理模块。
 */
@RestController
@RequestMapping("/api/companies")
public class CompanyController {

    private final CompanyService companyService;

    public CompanyController(CompanyService companyService) {
        this.companyService = companyService;
    }

    @GetMapping
    public Result<PageResult<CompanyInfo>> page(@RequestParam(defaultValue = "1") int page,
                                                @RequestParam(defaultValue = "10") int size,
                                                @RequestParam(required = false) String stockCode,
                                                @RequestParam(required = false) String industryCode,
                                                @RequestParam(required = false) Integer status) {
        return Result.ok(companyService.page(page, size, stockCode, industryCode, status));
    }

    @GetMapping("/{id}")
    public Result<CompanyInfo> detail(@PathVariable Long id) {
        return Result.ok(companyService.detail(id));
    }

    @PostMapping
    public Result<Long> create(@RequestBody CompanyInfo company) {
        return Result.ok(companyService.create(company));
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody CompanyInfo company) {
        companyService.update(id, company);
        return Result.ok();
    }

    @PostMapping("/{id}/follow")
    public Result<Void> follow(@PathVariable Long id, @RequestParam(defaultValue = "0") Integer sortNo) {
        companyService.follow(UserContext.getUserId(), id, sortNo);
        return Result.ok();
    }

    @DeleteMapping("/{id}/follow")
    public Result<Void> unfollow(@PathVariable Long id) {
        companyService.unfollow(UserContext.getUserId(), id);
        return Result.ok();
    }
}
