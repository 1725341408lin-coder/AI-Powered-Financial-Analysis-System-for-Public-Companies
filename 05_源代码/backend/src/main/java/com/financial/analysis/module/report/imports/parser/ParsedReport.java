package com.financial.analysis.module.report.imports.parser;

import java.util.ArrayList;
import java.util.List;

/**
 * 单个报表文件的解析结果：表头包含多个报告期，后续每行是一个科目的多期数值。
 */
public class ParsedReport {

    /** 报表类型：BS / IS / CF */
    private String statementType;

    /** 表头报告期，格式 yyyyMMdd */
    private List<String> periods = new ArrayList<>();

    /** 数据行 */
    private List<Row> rows = new ArrayList<>();

    public static class Row {
        /** 源文件行号（1 起） */
        private final int rowNo;
        /** 科目名称 */
        private final String itemName;
        /** 各报告期原始数值，与 periods 一一对应 */
        private final List<String> values;

        public Row(int rowNo, String itemName, List<String> values) {
            this.rowNo = rowNo;
            this.itemName = itemName;
            this.values = values;
        }

        public int getRowNo() {
            return rowNo;
        }

        public String getItemName() {
            return itemName;
        }

        public List<String> getValues() {
            return values;
        }
    }

    public String getStatementType() {
        return statementType;
    }

    public void setStatementType(String statementType) {
        this.statementType = statementType;
    }

    public List<String> getPeriods() {
        return periods;
    }

    public List<Row> getRows() {
        return rows;
    }
}