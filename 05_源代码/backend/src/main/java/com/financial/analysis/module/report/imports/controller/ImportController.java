package com.financial.analysis.module.report.imports.controller;

import com.financial.analysis.common.Result;
import com.financial.analysis.domain.ImportBatch;
import com.financial.analysis.module.report.imports.dto.ImportResult;
import com.financial.analysis.module.report.imports.service.ImportService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 报表导入与校验模块：支持一次上传三大报表、多年度 Excel 文件。
 */
@RestController
@RequestMapping("/api/import")
public class ImportController {

    private final ImportService importService;

    public ImportController(ImportService importService) {
        this.importService = importService;
    }

    @PostMapping("/batches")
    public Result<ImportResult> importFiles(@RequestParam Long companyId,
                                            @RequestParam(required = false) Integer yearStart,
                                            @RequestParam(required = false) Integer yearEnd,
                                            @RequestParam("files") MultipartFile[] files) {
        return Result.ok(importService.importFiles(companyId, yearStart, yearEnd, files));
    }

    @GetMapping("/batches/{id}")
    public Result<ImportBatch> progress(@PathVariable Long id) {
        return Result.ok(importService.progress(id));
    }

    @PostMapping("/batches/{id}/archive")
    public Result<Void> archive(@PathVariable Long id) {
        importService.archive(id);
        return Result.ok();
    }
}