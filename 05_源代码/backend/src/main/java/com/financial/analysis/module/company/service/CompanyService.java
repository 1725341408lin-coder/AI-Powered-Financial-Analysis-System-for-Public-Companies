package com.financial.analysis.module.company.service;

import com.financial.analysis.common.PageResult;
import com.financial.analysis.domain.CompanyInfo;

public interface CompanyService {

    PageResult<CompanyInfo> page(int page, int size, String stockCode, String industryCode, Integer status);

    CompanyInfo detail(Long companyId);

    Long create(CompanyInfo company);

    void update(Long companyId, CompanyInfo company);

    void follow(Long userId, Long companyId, Integer sortNo);

    void unfollow(Long userId, Long companyId);
}
