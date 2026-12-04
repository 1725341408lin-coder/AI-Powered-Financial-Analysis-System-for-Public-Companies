package com.financial.analysis.module.report.view.controller;

import com.financial.analysis.common.Result;
import com.financial.analysis.domain.FinancialReport;
import com.financial.analysis.domain.ReportItem;
import com.financial.analysis.mapper.FinancialReportMapper;
import com.financial.analysis.mapper.ReportItemMapper;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.awt.Desktop;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 报表数据查询：已导入报表列表、科目明细，以及原始文件下载 / 用默认程序打开。
 */
@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final FinancialReportMapper reportMapper;
    private final ReportItemMapper reportItemMapper;

    public ReportController(FinancialReportMapper reportMapper, ReportItemMapper reportItemMapper) {
        this.reportMapper = reportMapper;
        this.reportItemMapper = reportItemMapper;
    }

    @GetMapping
    public Result<List<FinancialReport>> list(@RequestParam Long companyId,
                                              @RequestParam(required = false) String statementType,
                                              @RequestParam(required = false) Integer reportYear) {
        FinancialReport probe = new FinancialReport();
        probe.setCompanyId(companyId);
        probe.setStatementType(statementType);
        probe.setReportYear(reportYear);
        List<FinancialReport> list = reportMapper.selectList(probe);
        list.sort(Comparator.comparing(FinancialReport::getReportDate).reversed());
        return Result.ok(list);
    }

    @GetMapping("/{id}/items")
    public Result<List<ReportItem>> items(@PathVariable Long id) {
        ReportItem probe = new ReportItem();
        probe.setReportId(id);
        List<ReportItem> list = reportItemMapper.selectList(probe);
        list.sort(Comparator.comparing(ReportItem::getSourceRowNo,
                Comparator.nullsLast(Comparator.naturalOrder())));
        return Result.ok(list);
    }

    /**
     * 下载原始报表文件。
     */
    @GetMapping("/{id}/file")
    public ResponseEntity<Resource> download(@PathVariable Long id) {
        FinancialReport report = reportMapper.selectById(id);
        if (report == null || report.getSourceFilePath() == null) {
            return ResponseEntity.notFound().build();
        }
        Path path = Paths.get(report.getSourceFilePath());
        if (!Files.exists(path)) {
            return ResponseEntity.notFound().build();
        }
        String fileName = report.getSourceFileName() == null ? "report.xls" : report.getSourceFileName();
        ContentDisposition cd = ContentDisposition.attachment()
                .filename(fileName, StandardCharsets.UTF_8).build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, cd.toString())
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(new FileSystemResource(path));
    }

    /**
     * 尝试用操作系统默认程序打开报表文件。
     * 容器部署时无法调用宿主程序，返回 opened=false 与下载地址，由前端降级为下载。
     */
    @PostMapping("/{id}/open")
    public Result<Map<String, Object>> open(@PathVariable Long id) {
        Map<String, Object> result = new HashMap<>();
        result.put("downloadUrl", "/api/reports/" + id + "/file");

        FinancialReport report = reportMapper.selectById(id);
        if (report == null || report.getSourceFilePath() == null) {
            result.put("opened", false);
            result.put("message", "该报表未保留原始文件，请重新导入");
            return Result.ok(result);
        }
        File file = new File(report.getSourceFilePath());
        if (!file.exists()) {
            result.put("opened", false);
            result.put("message", "原始文件已不存在：" + report.getSourceFilePath());
            return Result.ok(result);
        }
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                Desktop.getDesktop().open(file);
                result.put("opened", true);
                result.put("message", "已用系统默认程序打开");
                return Result.ok(result);
            }
        } catch (Exception e) {
            result.put("message", "调用默认程序失败：" + e.getMessage());
            result.put("opened", false);
            return Result.ok(result);
        }
        result.put("opened", false);
        result.put("message", "当前为容器部署，无法直接调用系统程序，已改为下载；文件路径：" + report.getSourceFilePath());
        return Result.ok(result);
    }
}