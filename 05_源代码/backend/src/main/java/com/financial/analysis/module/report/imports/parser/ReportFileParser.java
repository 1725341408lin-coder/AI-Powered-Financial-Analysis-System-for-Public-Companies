package com.financial.analysis.module.report.imports.parser;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import java.io.ByteArrayInputStream;
import java.nio.charset.Charset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * 三大财务报表文件解析器，支持三种输入：
 * <ol>
 *   <li>.xlsx（ZIP/OOXML 二进制，Apache POI XSSF）</li>
 *   <li>.xls（OLE2 二进制，Apache POI HSSF）</li>
 *   <li>以制表符分隔的文本（本实训样例 .xls，GBK 编码 TSV）</li>
 * </ol>
 * 统一结构：第 1 行为「报表日期 + 多个报告期」，其后每行首列为科目名称、后续各列为各期数值。
 */
public final class ReportFileParser {

    private static final Charset GBK = Charset.forName("GBK");
    private static final DateTimeFormatter YYYYMMDD = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final DataFormatter CELL_FORMATTER = new DataFormatter();

    private ReportFileParser() {
    }

    public static ParsedReport parse(byte[] bytes, String fileName) {
        if (isOle2(bytes) || isZip(bytes)) {
            return parseExcel(bytes, fileName);
        }
        return parseText(bytes, fileName);
    }

    /** OLE2 复合文档魔数（老版 .xls） */
    private static boolean isOle2(byte[] b) {
        return b != null && b.length > 8
                && (b[0] & 0xFF) == 0xD0 && (b[1] & 0xFF) == 0xCF
                && (b[2] & 0xFF) == 0x11 && (b[3] & 0xFF) == 0xE0;
    }

    /** ZIP 魔数（.xlsx） */
    private static boolean isZip(byte[] b) {
        return b != null && b.length > 4
                && b[0] == 0x50 && b[1] == 0x4B && b[2] == 0x03 && b[3] == 0x04;
    }

    // ------------------------------------------------------------------
    // 二进制 Excel 解析
    // ------------------------------------------------------------------
    private static ParsedReport parseExcel(byte[] bytes, String fileName) {
        try (Workbook workbook = WorkbookFactory.create(new ByteArrayInputStream(bytes))) {
            Sheet sheet = workbook.getSheetAt(0);
            if (sheet == null) {
                throw new IllegalArgumentException("Excel 中没有工作表");
            }
            int headerIndex = -1;
            for (int r = sheet.getFirstRowNum(); r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r);
                if (row == null) {
                    continue;
                }
                String first = cellText(row.getCell(0)).trim();
                if (first.startsWith("报表日期")) {
                    headerIndex = r;
                    break;
                }
            }
            if (headerIndex < 0) {
                throw new IllegalArgumentException("Excel 中未找到「报表日期」表头行");
            }

            ParsedReport report = new ParsedReport();
            Row header = sheet.getRow(headerIndex);
            for (int c = 1; c < header.getLastCellNum(); c++) {
                String period = periodOf(header.getCell(c));
                if (period != null) {
                    report.getPeriods().add(period);
                }
            }
            if (report.getPeriods().isEmpty()) {
                throw new IllegalArgumentException("表头未识别到任何报告期（应为 yyyyMMdd 或日期格式）");
            }

            StringBuilder names = new StringBuilder();
            for (int r = headerIndex + 1; r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r);
                if (row == null) {
                    continue;
                }
                String name = cellText(row.getCell(0)).trim();
                if (name.isEmpty() || "单位".equals(name)) {
                    continue;
                }
                List<String> values = new ArrayList<>();
                boolean hasValue = false;
                for (int c = 1; c <= report.getPeriods().size(); c++) {
                    String v = cellText(row.getCell(c)).trim();
                    values.add(v);
                    if (!v.isEmpty()) {
                        hasValue = true;
                    }
                }
                if (!hasValue) {
                    continue;
                }
                names.append(name).append('\n');
                report.getRows().add(new ParsedReport.Row(r + 1, name, values));
            }
            report.setStatementType(detectStatementType(names.toString(), fileName));
            if (report.getRows().isEmpty()) {
                throw new IllegalArgumentException("未解析到任何有效的科目数据行");
            }
            return report;
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalArgumentException("Excel 解析失败：" + e.getMessage());
        }
    }

    private static String cellText(Cell cell) {
        if (cell == null) {
            return "";
        }
        if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
            return cell.getLocalDateTimeCellValue().toLocalDate().format(YYYYMMDD);
        }
        return CELL_FORMATTER.formatCellValue(cell);
    }

    /** 报告期单元格取值：支持 20260930 数值、日期单元格与文本 */
    private static String periodOf(Cell cell) {
        if (cell == null) {
            return null;
        }
        if (cell.getCellType() == CellType.NUMERIC) {
            if (DateUtil.isCellDateFormatted(cell)) {
                return cell.getLocalDateTimeCellValue().toLocalDate().format(YYYYMMDD);
            }
            long v = (long) cell.getNumericCellValue();
            String s = String.valueOf(v);
            return s.matches("\\d{8}") ? s : null;
        }
        String s = CELL_FORMATTER.formatCellValue(cell).trim().replaceAll("[^0-9]", "");
        return s.matches("\\d{8}") ? s : null;
    }

    // ------------------------------------------------------------------
    // 文本 TSV 解析（GBK）
    // ------------------------------------------------------------------
    private static ParsedReport parseText(byte[] bytes, String fileName) {
        String text = new String(bytes, GBK);
        String[] lines = text.split("\r?\n", -1);

        ParsedReport report = new ParsedReport();
        report.setStatementType(detectStatementType(text, fileName));

        int headerIndex = -1;
        for (int i = 0; i < lines.length; i++) {
            if (lines[i] != null && lines[i].startsWith("报表日期")) {
                headerIndex = i;
                break;
            }
        }
        if (headerIndex < 0) {
            throw new IllegalArgumentException("文件缺少「报表日期」表头，无法识别格式");
        }

        String[] headerCells = lines[headerIndex].split("\t", -1);
        for (int i = 1; i < headerCells.length; i++) {
            String period = headerCells[i].trim();
            if (period.matches("\\d{8}")) {
                report.getPeriods().add(period);
            }
        }
        if (report.getPeriods().isEmpty()) {
            throw new IllegalArgumentException("表头未识别到任何报告期（应为 yyyyMMdd 格式）");
        }

        for (int i = headerIndex + 1; i < lines.length; i++) {
            String line = lines[i];
            if (line == null || line.isBlank()) {
                continue;
            }
            String[] cells = line.split("\t", -1);
            String name = cells[0].trim();
            if (name.isEmpty() || "单位".equals(name) || cells.length <= 1) {
                continue;
            }
            List<String> values = new ArrayList<>();
            for (int c = 1; c <= report.getPeriods().size(); c++) {
                values.add(c < cells.length ? cells[c].trim() : "");
            }
            if (values.stream().allMatch(String::isBlank)) {
                continue;
            }
            report.getRows().add(new ParsedReport.Row(i + 1, name, values));
        }
        if (report.getRows().isEmpty()) {
            throw new IllegalArgumentException("未解析到任何有效的科目数据行");
        }
        return report;
    }

    /**
     * 报表类型识别：优先依据文件名关键字，其次依据表内特征科目。
     */
    static String detectStatementType(String text, String fileName) {
        String fn = fileName == null ? "" : fileName;
        if (fn.contains("资产")) {
            return "BS";
        }
        if (fn.contains("利润")) {
            return "IS";
        }
        if (fn.contains("现金")) {
            return "CF";
        }
        if (text.contains("资产总计") && text.contains("负债合计")) {
            return "BS";
        }
        if (text.contains("营业收入") && text.contains("净利润")) {
            return "IS";
        }
        if (text.contains("经营活动产生的现金流量净额") || text.contains("经营活动现金流入小计")) {
            return "CF";
        }
        throw new IllegalArgumentException("无法识别报表类型，请在文件名中包含「资产负债表 / 利润表 / 现金流量表」");
    }

    /**
     * 报告期转期间类型：0331 -> Q1，0630 -> H1，0930 -> Q3，1231 -> ANNUAL。
     */
    public static String reportTypeOf(String period) {
        String monthDay = period.substring(4);
        return switch (monthDay) {
            case "0331" -> "Q1";
            case "0630" -> "H1";
            case "0930" -> "Q3";
            case "1231" -> "ANNUAL";
            default -> "ANNUAL";
        };
    }

    /**
     * 科目名称归一化，用于与标准科目定义匹配（去除空白与中英文冒号差异）。
     */
    public static String normalizeItemName(String name) {
        if (name == null) {
            return "";
        }
        return name.trim()
                .replace('：', ':')
                .replace("（", "(")
                .replace("）", ")")
                .replaceAll("\\s+", "")
                .replace(":", "");
    }

    /**
     * 解析金额，空白或非法值返回 null（金额空值保持 NULL，不以 0 代替）。
     */
    public static java.math.BigDecimal parseAmount(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String cleaned = raw.replace(",", "").replace("--", "").trim();
        if (cleaned.isEmpty()) {
            return null;
        }
        try {
            return new java.math.BigDecimal(cleaned);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}