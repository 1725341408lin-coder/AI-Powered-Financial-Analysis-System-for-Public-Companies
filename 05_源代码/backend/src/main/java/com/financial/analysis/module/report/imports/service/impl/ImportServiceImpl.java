package com.financial.analysis.module.report.imports.service.impl;

import com.financial.analysis.common.BusinessException;
import com.financial.analysis.common.ErrorCode;
import com.financial.analysis.domain.CompanyInfo;
import com.financial.analysis.domain.CompanyYearScope;
import com.financial.analysis.domain.FinancialReport;
import com.financial.analysis.domain.ImportBatch;
import com.financial.analysis.domain.ReportItem;
import com.financial.analysis.domain.StatementItemDef;
import com.financial.analysis.module.report.imports.dto.ImportResult;
import com.financial.analysis.module.report.imports.parser.ParsedReport;
import com.financial.analysis.module.report.imports.parser.ReportFileParser;
import com.financial.analysis.mapper.CompanyInfoMapper;
import com.financial.analysis.mapper.CompanyYearScopeMapper;
import com.financial.analysis.mapper.FinancialReportMapper;
import com.financial.analysis.mapper.ImportBatchMapper;
import com.financial.analysis.mapper.ReportItemMapper;
import com.financial.analysis.mapper.StatementItemDefMapper;
import com.financial.analysis.security.UserContext;
import com.financial.analysis.module.report.imports.service.ImportService;
import com.financial.analysis.module.indicator.service.IndicatorService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class ImportServiceImpl implements ImportService {

    private static final DateTimeFormatter BASIC = DateTimeFormatter.BASIC_ISO_DATE;

    private final ImportBatchMapper batchMapper;
    private final CompanyInfoMapper companyMapper;
    private final FinancialReportMapper reportMapper;
    private final ReportItemMapper reportItemMapper;
    private final StatementItemDefMapper itemDefMapper;
    private final CompanyYearScopeMapper yearScopeMapper;
    private final IndicatorService indicatorService;

    @org.springframework.beans.factory.annotation.Value("${app.upload-dir:./uploads}")
    private String uploadDir;

    public ImportServiceImpl(ImportBatchMapper batchMapper,
                             CompanyInfoMapper companyMapper,
                             FinancialReportMapper reportMapper,
                             ReportItemMapper reportItemMapper,
                             StatementItemDefMapper itemDefMapper,
                             CompanyYearScopeMapper yearScopeMapper,
                             IndicatorService indicatorService) {
        this.batchMapper = batchMapper;
        this.companyMapper = companyMapper;
        this.reportMapper = reportMapper;
        this.reportItemMapper = reportItemMapper;
        this.itemDefMapper = itemDefMapper;
        this.yearScopeMapper = yearScopeMapper;
        this.indicatorService = indicatorService;
    }

    @Override
    @Transactional
    public ImportResult importFiles(Long companyId, Integer yearStart, Integer yearEnd, MultipartFile[] files) {
        if (files == null || files.length == 0) {
            throw new BusinessException("请至少选择一个报表文件");
        }
        CompanyInfo company = companyMapper.selectById(companyId);
        if (company == null) {
            throw new BusinessException("公司不存在，请先在「公司档案」中新增公司");
        }

        ImportBatch batch = new ImportBatch();
        batch.setBatchNo("IMP" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + UUID.randomUUID().toString().substring(0, 4));
        batch.setCompanyId(companyId);
        batch.setReportYear(maxYear(yearStart, yearEnd));
        batch.setOperatorId(UserContext.getUserId());
        batch.setStatus("PARSING");
        batch.setTotalRows(0);
        batch.setSuccessRows(0);
        batch.setFailedRows(0);
        batch.setStartedAt(LocalDateTime.now());
        batchMapper.insert(batch);

        ImportResult result = new ImportResult();
        result.setBatchId(batch.getBatchId());
        result.setBatchNo(batch.getBatchNo());

        int totalRows = 0;
        int successRows = 0;
        int failedRows = 0;
        int totalPeriods = 0;
        int okFiles = 0;

        for (MultipartFile file : files) {
            String fileName = file.getOriginalFilename();
            if (file.isEmpty()) {
                result.getFiles().add(ImportResult.FileResult.fail(fileName, "文件为空"));
                continue;
            }
            try {
                byte[] bytes = file.getBytes();
                ParsedReport parsed = ReportFileParser.parse(bytes, fileName);
                Map<String, StatementItemDef> defs = itemDefsOf(parsed.getStatementType());
                // 留存原始文件，供「打开报表」使用
                String savedPath = saveUpload(bytes, batch.getBatchNo(), fileName);

                int fileSuccess = 0;
                int periods = 0;
                for (int col = 0; col < parsed.getPeriods().size(); col++) {
                    String period = parsed.getPeriods().get(col);
                    LocalDate reportDate = LocalDate.parse(period, BASIC);
                    int year = reportDate.getYear();
                    if (yearStart != null && year < yearStart) {
                        continue;
                    }
                    if (yearEnd != null && year > yearEnd) {
                        continue;
                    }
                    periods++;
                    FinancialReport report = upsertReport(batch, companyId, reportDate, parsed.getStatementType(), fileName, savedPath);
                    ensureYearScope(companyId, year);
                    fileSuccess += insertItems(report, parsed, col, defs);
                    totalRows += parsed.getRows().size();
                }
                totalPeriods += periods;
                successRows += fileSuccess;
                okFiles++;
                result.getFiles().add(ImportResult.FileResult.ok(fileName, parsed.getStatementType(), periods, fileSuccess));
            } catch (Exception e) {
                // 文件级失败不计入行数，避免破坏 success + failed <= total 的约束
                result.getFiles().add(ImportResult.FileResult.fail(fileName, e.getMessage()));
            }
        }

        String status = okFiles == 0 ? "FAILED" : (okFiles == files.length ? "SUCCESS" : "PARTIAL_SUCCESS");
        int safeTotal = Math.max(totalRows, successRows + failedRows);
        ImportBatch update = new ImportBatch();
        update.setBatchId(batch.getBatchId());
        update.setStatus(status);
        update.setTotalRows(safeTotal);
        update.setSuccessRows(successRows);
        update.setFailedRows(failedRows);
        update.setCompletedAt(LocalDateTime.now());
        batchMapper.updateById(update);

        result.setStatus(status);
        result.setTotalPeriods(totalPeriods);
        result.setTotalRows(totalRows);
        result.setSuccessRows(successRows);
        result.setFailedRows(failedRows);

        // 导入成功后自动计算财务指标，使「财务看板」立即可见
        if (okFiles > 0) {
            try {
                indicatorService.calc(companyId, null);
            } catch (Exception ignored) {
                // 指标计算失败不影响导入结果
            }
        }
        return result;
    }

    /**
     * 同公司、同报表类型、同报告期、同口径视为同一份报表：已存在则覆盖其科目明细。
     */
    private FinancialReport upsertReport(ImportBatch batch, Long companyId, LocalDate reportDate,
                                         String statementType, String fileName, String savedPath) {
        FinancialReport probe = new FinancialReport();
        probe.setCompanyId(companyId);
        probe.setStatementType(statementType);
        probe.setReportDate(reportDate);
        probe.setReportScope("UNKNOWN");
        List<FinancialReport> existing = reportMapper.selectList(probe);

        FinancialReport report;
        if (!existing.isEmpty()) {
            report = existing.get(0);
            // 覆盖导入：先清除旧明细
            ReportItem itemProbe = new ReportItem();
            itemProbe.setReportId(report.getReportId());
            reportItemMapper.selectList(itemProbe).forEach(i -> reportItemMapper.deleteById(i.getItemId()));

            FinancialReport upd = new FinancialReport();
            upd.setReportId(report.getReportId());
            upd.setBatchId(batch.getBatchId());
            upd.setDataStatus(1);
            upd.setImportedBy(UserContext.getUserId());
            upd.setArchivedAt(LocalDateTime.now());
            upd.setSourceFileName(fileName);
            upd.setSourceFilePath(savedPath);
            reportMapper.updateById(upd);
            report.setSourceFileName(fileName);
            report.setSourceFilePath(savedPath);
            return report;
        }

        report = new FinancialReport();
        report.setBatchId(batch.getBatchId());
        report.setCompanyId(companyId);
        report.setReportDate(reportDate);
        report.setReportYear(reportDate.getYear());
        report.setReportType(ReportFileParser.reportTypeOf(reportDate.format(BASIC)));
        report.setStatementType(statementType);
        report.setReportScope("UNKNOWN");
        // 资产负债表为时点值，利润表与现金流量表为累计值
        report.setValueBasis("BS".equals(statementType) ? "POINT" : "CUMULATIVE");
        report.setDataStatus(1);
        report.setUnit("元");
        report.setImportedBy(UserContext.getUserId());
        report.setArchivedAt(LocalDateTime.now());
        report.setSourceFileName(fileName);
        report.setSourceFilePath(savedPath);
        reportMapper.insert(report);
        return report;
    }

    /**
     * 将上传的报表文件留存到本地目录，返回绝对路径；失败不影响导入。
     */
    private String saveUpload(byte[] bytes, String batchNo, String fileName) {
        try {
            java.nio.file.Path dir = java.nio.file.Paths.get(uploadDir);
            java.nio.file.Files.createDirectories(dir);
            String safeName = fileName == null ? "report.xls" : fileName.replaceAll("[\\\\/:*?\"<>|]", "_");
            java.nio.file.Path target = dir.resolve(batchNo + "_" + safeName);
            java.nio.file.Files.write(target, bytes);
            return target.toAbsolutePath().normalize().toString();
        } catch (Exception e) {
            return null;
        }
    }

    private int insertItems(FinancialReport report, ParsedReport parsed, int col, Map<String, StatementItemDef> defs) {
        int count = 0;
        for (ParsedReport.Row row : parsed.getRows()) {
            StatementItemDef def = defs.get(ReportFileParser.normalizeItemName(row.getItemName()));
            if (def == null) {
                continue;
            }
            BigDecimal amount = ReportFileParser.parseAmount(row.getValues().get(col));
            if (amount == null) {
                continue;
            }
            ReportItem item = new ReportItem();
            item.setReportId(report.getReportId());
            item.setItemDefId(def.getItemDefId());
            item.setItemCode(def.getItemCode());
            item.setItemName(def.getItemName());
            item.setParentCode(def.getParentCode());
            item.setItemLevel(def.getItemLevel() == null ? 1 : def.getItemLevel());
            item.setAmount(amount);
            item.setUnit(def.getDefaultUnit() == null ? "元" : def.getDefaultUnit());
            item.setReportYear(report.getReportYear());
            item.setSourceRowNo(row.getRowNo());
            item.setSourceColumnNo(col + 2);
            item.setQualityStatus("VALID");
            reportItemMapper.insert(item);
            count++;
        }
        return count;
    }

    /**
     * 记录公司该年度应有报表范围，作为数据完整度计算的分母。
     */
    private void ensureYearScope(Long companyId, int year) {
        CompanyYearScope probe = new CompanyYearScope();
        probe.setCompanyId(companyId);
        probe.setReportYear(year);
        if (yearScopeMapper.count(probe) > 0) {
            return;
        }
        CompanyYearScope scope = new CompanyYearScope();
        scope.setCompanyId(companyId);
        scope.setReportYear(year);
        scope.setRequireBs(1);
        scope.setRequireIs(1);
        scope.setRequireCf(1);
        yearScopeMapper.insert(scope);
    }

    private Map<String, StatementItemDef> itemDefsOf(String statementType) {
        StatementItemDef probe = new StatementItemDef();
        probe.setStatementType(statementType);
        probe.setStatus(1);
        Map<String, StatementItemDef> map = new HashMap<>();
        for (StatementItemDef def : itemDefMapper.selectList(probe)) {
            map.putIfAbsent(ReportFileParser.normalizeItemName(def.getItemName()), def);
        }
        return map;
    }

    private int maxYear(Integer yearStart, Integer yearEnd) {
        if (yearEnd != null) {
            return yearEnd;
        }
        if (yearStart != null) {
            return yearStart;
        }
        return LocalDate.now().getYear();
    }

    @Override
    public ImportBatch progress(Long batchId) {
        ImportBatch batch = batchMapper.selectById(batchId);
        if (batch == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return batch;
    }

    @Override
    @Transactional
    public void archive(Long batchId) {
        ImportBatch batch = batchMapper.selectById(batchId);
        if (batch == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        ImportBatch update = new ImportBatch();
        update.setBatchId(batchId);
        update.setStatus("SUCCESS");
        update.setCompletedAt(LocalDateTime.now());
        batchMapper.updateById(update);
    }
}