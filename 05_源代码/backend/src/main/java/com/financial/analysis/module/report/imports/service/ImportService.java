package com.financial.analysis.module.report.imports.service;

import com.financial.analysis.domain.ImportBatch;
import com.financial.analysis.module.report.imports.dto.ImportResult;
import org.springframework.web.multipart.MultipartFile;

public interface ImportService {

    /**
     * 解析并导入多个报表文件（支持一次上传三大报表、多年度）。
     *
     * @param companyId 已登记公司主键
     * @param yearStart 起始年度（含），可为 null 表示不限制
     * @param yearEnd   结束年度（含），可为 null 表示不限制
     * @param files     报表文件
     */
    ImportResult importFiles(Long companyId, Integer yearStart, Integer yearEnd, MultipartFile[] files);

    ImportBatch progress(Long batchId);

    void archive(Long batchId);
}