package com.financial.analysis.module.report.imports.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 导入结果：批次信息 + 每个文件的解析与入库明细。
 */
@Data
public class ImportResult {

    private Long batchId;
    private String batchNo;
    private String status;
    private int totalPeriods;
    private int totalRows;
    private int successRows;
    private int failedRows;
    private List<FileResult> files = new ArrayList<>();

    @Data
    public static class FileResult {
        private String fileName;
        private String statementType;
        private int periods;
        private int successRows;
        private int failedRows;
        private boolean success;
        private String message;

        public static FileResult ok(String fileName, String statementType, int periods, int successRows) {
            FileResult r = new FileResult();
            r.setFileName(fileName);
            r.setStatementType(statementType);
            r.setPeriods(periods);
            r.setSuccessRows(successRows);
            r.setSuccess(true);
            return r;
        }

        public static FileResult fail(String fileName, String message) {
            FileResult r = new FileResult();
            r.setFileName(fileName);
            r.setSuccess(false);
            r.setMessage(message);
            return r;
        }
    }
}