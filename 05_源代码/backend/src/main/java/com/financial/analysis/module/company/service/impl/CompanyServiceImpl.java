package com.financial.analysis.module.company.service.impl;

import com.financial.analysis.common.BusinessException;
import com.financial.analysis.common.Constants;
import com.financial.analysis.common.ErrorCode;
import com.financial.analysis.common.PageResult;
import com.financial.analysis.domain.CompanyInfo;
import com.financial.analysis.domain.UserCompanyFollow;
import com.financial.analysis.mapper.CompanyInfoMapper;
import com.financial.analysis.mapper.UserCompanyFollowMapper;
import com.financial.analysis.module.company.service.CompanyService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CompanyServiceImpl implements CompanyService {

    private final CompanyInfoMapper companyMapper;
    private final UserCompanyFollowMapper followMapper;

    public CompanyServiceImpl(CompanyInfoMapper companyMapper, UserCompanyFollowMapper followMapper) {
        this.companyMapper = companyMapper;
        this.followMapper = followMapper;
    }

    @Override
    public PageResult<CompanyInfo> page(int page, int size, String stockCode, String industryCode, Integer status) {
        int safeSize = Math.min(size <= 0 ? 10 : size, Constants.MAX_PAGE_SIZE);
        int safePage = Math.max(page, 1);
        CompanyInfo probe = new CompanyInfo();
        probe.setStockCode(stockCode);
        probe.setIndustryCode(industryCode);
        probe.setStatus(status);
        long total = companyMapper.count(probe);
        // 通用 Mapper 为无分页查询；分页逻辑由 Mapper XML 扩展，此处给出骨架（limit 在 XML 内通过 offset/size 传递）
        List<CompanyInfo> list = companyMapper.selectList(probe);
        return PageResult.of(total, safePage, safeSize, list);
    }

    @Override
    public CompanyInfo detail(Long companyId) {
        CompanyInfo c = companyMapper.selectById(companyId);
        if (c == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return c;
    }

    @Override
    @Transactional
    public Long create(CompanyInfo company) {
        if (isBlank(company.getCompanyName())) {
            throw new BusinessException("公司名称不能为空");
        }
        if (isBlank(company.getStockCode())) {
            throw new BusinessException("证券代码不能为空");
        }
        if (isBlank(company.getIndustryCode()) || isBlank(company.getIndustryName())) {
            throw new BusinessException("所属行业不能为空");
        }
        if (company.getMainBusiness() != null && company.getMainBusiness().length() > 500) {
            throw new BusinessException("主营业务不能超过 500 字");
        }
        CompanyInfo probe = new CompanyInfo();
        probe.setStockCode(company.getStockCode());
        if (companyMapper.count(probe) > 0) {
            throw new BusinessException(ErrorCode.DUPLICATE.getCode(), "证券代码已存在");
        }
        company.setStatus(1);
        if (isBlank(company.getReportCycle())) {
            company.setReportCycle("年报");
        }
        companyMapper.insert(company);
        return company.getCompanyId();
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    @Override
    @Transactional
    public void update(Long companyId, CompanyInfo company) {
        // 股票代码首次输入后不可修改；有报告的公司只允许停用不允许删除
        CompanyInfo exist = companyMapper.selectById(companyId);
        if (exist == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        company.setCompanyId(companyId);
        company.setStockCode(null); // 禁止修改证券代码
        companyMapper.updateById(company);
    }

    @Override
    @Transactional
    public void follow(Long userId, Long companyId, Integer sortNo) {
        UserCompanyFollow probe = new UserCompanyFollow();
        probe.setUserId(userId);
        probe.setCompanyId(companyId);
        if (followMapper.count(probe) > 0) {
            return; // 重复关注幂等
        }
        UserCompanyFollow f = new UserCompanyFollow();
        f.setUserId(userId);
        f.setCompanyId(companyId);
        f.setSortNo(sortNo == null ? 0 : sortNo);
        followMapper.insert(f);
    }

    @Override
    @Transactional
    public void unfollow(Long userId, Long companyId) {
        UserCompanyFollow probe = new UserCompanyFollow();
        probe.setUserId(userId);
        probe.setCompanyId(companyId);
        followMapper.selectList(probe).forEach(f -> followMapper.deleteById(f.getFollowId()));
    }
}
