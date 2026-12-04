package com.financial.analysis.module.indicator.service.impl;

import com.financial.analysis.common.BusinessException;
import com.financial.analysis.common.ErrorCode;
import com.financial.analysis.domain.FinancialIndicator;
import com.financial.analysis.domain.FinancialReport;
import com.financial.analysis.domain.IndicatorAlert;
import com.financial.analysis.domain.ReportItem;
import com.financial.analysis.mapper.FinancialIndicatorMapper;
import com.financial.analysis.mapper.FinancialReportMapper;
import com.financial.analysis.mapper.IndicatorAlertMapper;
import com.financial.analysis.mapper.ReportItemMapper;
import com.financial.analysis.security.UserContext;
import com.financial.analysis.module.indicator.service.IndicatorService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

@Service
public class IndicatorServiceImpl implements IndicatorService {

    private static final String SCOPE = "UNKNOWN";

    private final FinancialIndicatorMapper indicatorMapper;
    private final IndicatorAlertMapper alertMapper;
    private final FinancialReportMapper reportMapper;
    private final ReportItemMapper itemMapper;

    public IndicatorServiceImpl(FinancialIndicatorMapper indicatorMapper,
                                IndicatorAlertMapper alertMapper,
                                FinancialReportMapper reportMapper,
                                ReportItemMapper itemMapper) {
        this.indicatorMapper = indicatorMapper;
        this.alertMapper = alertMapper;
        this.reportMapper = reportMapper;
        this.itemMapper = itemMapper;
    }

    @Override
    public List<FinancialIndicator> list(Long companyId, String indicatorCode, String reportType, String reportDate) {
        FinancialIndicator probe = new FinancialIndicator();
        probe.setCompanyId(companyId);
        probe.setIndicatorCode(indicatorCode);
        probe.setReportType(reportType);
        if (reportDate != null && !reportDate.isBlank()) {
            probe.setReportDate(LocalDate.parse(reportDate));
        }
        List<FinancialIndicator> list = indicatorMapper.selectList(probe);
        list.sort(Comparator.comparing(FinancialIndicator::getReportDate).reversed()
                .thenComparing(FinancialIndicator::getIndicatorCode));
        return list;
    }

    @Override
    @Transactional
    public int calc(Long companyId, String reportDate) {
        FinancialReport allProbe = new FinancialReport();
        allProbe.setCompanyId(companyId);
        List<FinancialReport> allReports = reportMapper.selectList(allProbe);
        if (allReports.isEmpty()) {
            throw new BusinessException("该公司还没有导入报表数据，请先到「报表导入」上传");
        }

        TreeSet<LocalDate> dates = new TreeSet<>();
        if (reportDate == null || reportDate.isBlank()) {
            allReports.stream().map(FinancialReport::getReportDate).filter(java.util.Objects::nonNull).forEach(dates::add);
        } else {
            dates.add(LocalDate.parse(reportDate));
        }

        int count = 0;
        for (LocalDate date : dates) {
            count += calcOnePeriod(companyId, date, allReports);
        }
        return count;
    }

    private int calcOnePeriod(Long companyId, LocalDate date, List<FinancialReport> allReports) {
        FinancialReport current = allReports.stream()
                .filter(r -> date.equals(r.getReportDate()))
                .findFirst().orElse(null);
        if (current == null) {
            return 0;
        }
        Map<String, BigDecimal> bs = itemsOf(companyId, date, "BS");
        Map<String, BigDecimal> is = itemsOf(companyId, date, "IS");
        Map<String, BigDecimal> cf = itemsOf(companyId, date, "CF");

        // 上一期（同期间类型）用于增长率
        FinancialReport prev = allReports.stream()
                .filter(r -> r.getReportType().equals(current.getReportType())
                        && r.getReportDate().isBefore(date))
                .max(Comparator.comparing(FinancialReport::getReportDate))
                .orElse(null);
        Map<String, BigDecimal> prevIs = prev == null ? Map.of() : itemsOf(companyId, prev.getReportDate(), "IS");
        Map<String, BigDecimal> prevBs = prev == null ? Map.of() : itemsOf(companyId, prev.getReportDate(), "BS");

        BigDecimal revenue = is.get("IS_002");
        BigDecimal cost = is.get("IS_009");
        BigDecimal opProfit = is.get("IS_033");
        BigDecimal netProfit = is.get("IS_040");
        BigDecimal netProfitParent = is.get("IS_041");
        BigDecimal totalAssets = bs.get("BS_054");
        BigDecimal totalLiab = bs.get("BS_100");
        BigDecimal currentAssets = bs.get("BS_026");
        BigDecimal currentLiab = bs.get("BS_088");
        BigDecimal inventory = bs.get("BS_022");
        BigDecimal receivable = bs.get("BS_009");
        BigDecimal equityParent = bs.get("BS_111");
        BigDecimal opCash = cf.get("CF_026");

        Map<String, String[]> meta = new LinkedHashMap<>();
        // code -> {名称, 单位, 公式说明}
        meta.put("GROSS_MARGIN", new String[]{"毛利率", "%", "(营业收入-营业成本)/营业收入*100"});
        meta.put("NET_MARGIN", new String[]{"净利率", "%", "净利润/营业收入*100"});
        meta.put("OPERATING_MARGIN", new String[]{"营业利润率", "%", "营业利润/营业收入*100"});
        meta.put("ROA", new String[]{"总资产收益率", "%", "净利润/资产总计*100"});
        meta.put("ROE", new String[]{"净资产收益率", "%", "归母净利润/归母股东权益*100"});
        meta.put("DEBT_RATIO", new String[]{"资产负债率", "%", "负债合计/资产总计*100"});
        meta.put("CURRENT_RATIO", new String[]{"流动比率", "倍", "流动资产合计/流动负债合计"});
        meta.put("QUICK_RATIO", new String[]{"速动比率", "倍", "(流动资产合计-存货)/流动负债合计"});
        meta.put("TOTAL_ASSET_TURNOVER", new String[]{"总资产周转率", "次", "营业收入/资产总计"});
        meta.put("INVENTORY_TURNOVER", new String[]{"存货周转率", "次", "营业成本/存货"});
        meta.put("AR_TURNOVER", new String[]{"应收账款周转率", "次", "营业收入/应收账款"});
        meta.put("REVENUE_GROWTH", new String[]{"营收增长率", "%", "(本期-上期)/|上期|*100"});
        meta.put("NET_PROFIT_GROWTH", new String[]{"净利润增长率", "%", "(本期-上期)/|上期|*100"});
        meta.put("TOTAL_ASSET_GROWTH", new String[]{"总资产增长率", "%", "(期末-期初)/|期初|*100"});
        meta.put("NET_CASH_RATIO", new String[]{"净现比", "倍", "经营现金流净额/净利润"});

        Map<String, BigDecimal> values = new LinkedHashMap<>();
        values.put("GROSS_MARGIN", pct(sub(revenue, cost), revenue));
        values.put("NET_MARGIN", pct(netProfit, revenue));
        values.put("OPERATING_MARGIN", pct(opProfit, revenue));
        values.put("ROA", pct(netProfit, totalAssets));
        values.put("ROE", pct(netProfitParent, equityParent));
        values.put("DEBT_RATIO", pct(totalLiab, totalAssets));
        values.put("CURRENT_RATIO", div(currentAssets, currentLiab));
        values.put("QUICK_RATIO", div(sub(currentAssets, inventory), currentLiab));
        values.put("TOTAL_ASSET_TURNOVER", div(revenue, totalAssets));
        values.put("INVENTORY_TURNOVER", div(cost, inventory));
        values.put("AR_TURNOVER", div(revenue, receivable));
        values.put("REVENUE_GROWTH", pct(sub(revenue, prevIs.get("IS_002")), abs(prevIs.get("IS_002"))));
        values.put("NET_PROFIT_GROWTH", pct(sub(netProfit, prevIs.get("IS_040")), abs(prevIs.get("IS_040"))));
        values.put("TOTAL_ASSET_GROWTH", pct(sub(totalAssets, prevBs.get("BS_054")), abs(prevBs.get("BS_054"))));
        values.put("NET_CASH_RATIO", div(opCash, netProfit));

        int count = 0;
        for (Map.Entry<String, String[]> e : meta.entrySet()) {
            String code = e.getKey();
            String[] m = e.getValue();
            BigDecimal value = values.get(code);
            upsert(companyId, date, current, code, m[0], m[1], m[2], value);
            count++;
        }
        return count;
    }

    private void upsert(Long companyId, LocalDate date, FinancialReport report,
                        String code, String name, String unit, String formula, BigDecimal value) {
        FinancialIndicator probe = new FinancialIndicator();
        probe.setCompanyId(companyId);
        probe.setIndicatorCode(code);
        probe.setReportDate(date);
        probe.setReportScope(SCOPE);
        List<FinancialIndicator> existing = indicatorMapper.selectList(probe);

        if (!existing.isEmpty()) {
            FinancialIndicator upd = new FinancialIndicator();
            upd.setIndicatorId(existing.get(0).getIndicatorId());
            upd.setIndicatorValue(value);
            upd.setCalcStatus(value == null ? "FAILED" : "SUCCESS");
            upd.setCalculatedAt(LocalDateTime.now());
            indicatorMapper.updateById(upd);
            return;
        }
        FinancialIndicator ind = new FinancialIndicator();
        ind.setCompanyId(companyId);
        ind.setReportDate(date);
        ind.setReportYear(report.getReportYear());
        ind.setReportType(report.getReportType());
        ind.setReportScope(SCOPE);
        ind.setIndicatorCode(code);
        ind.setIndicatorName(name);
        ind.setIndicatorValue(value);
        ind.setUnit(unit);
        ind.setCalcFormula(formula);
        ind.setCalcVersion("v1.0");
        ind.setCalcStatus(value == null ? "FAILED" : "SUCCESS");
        ind.setCalculatedAt(LocalDateTime.now());
        indicatorMapper.insert(ind);
    }

    /**
     * 取某公司某报告日某报表的「科目编码 -> 金额」映射。
     */
    private Map<String, BigDecimal> itemsOf(Long companyId, LocalDate date, String statementType) {
        FinancialReport probe = new FinancialReport();
        probe.setCompanyId(companyId);
        probe.setReportDate(date);
        probe.setStatementType(statementType);
        List<FinancialReport> reports = reportMapper.selectList(probe);
        if (reports.isEmpty()) {
            return Map.of();
        }
        ReportItem itemProbe = new ReportItem();
        itemProbe.setReportId(reports.get(0).getReportId());
        List<ReportItem> items = itemMapper.selectList(itemProbe);
        Map<String, BigDecimal> map = new HashMap<>();
        for (ReportItem item : items) {
            if (item.getAmount() != null) {
                map.put(item.getItemCode(), item.getAmount());
            }
        }
        return map;
    }

    private static BigDecimal sub(BigDecimal a, BigDecimal b) {
        if (a == null || b == null) {
            return null;
        }
        return a.subtract(b);
    }

    private static BigDecimal abs(BigDecimal a) {
        return a == null ? null : a.abs();
    }

    /** 除法，分母为空或 0 时返回 null（零分母保护）。 */
    private static BigDecimal div(BigDecimal a, BigDecimal b) {
        if (a == null || b == null || b.compareTo(BigDecimal.ZERO) == 0) {
            return null;
        }
        return a.divide(b, 6, RoundingMode.HALF_UP);
    }

    /** 百分比，结果保留 4 位小数。 */
    private static BigDecimal pct(BigDecimal a, BigDecimal b) {
        BigDecimal r = div(a, b);
        return r == null ? null : r.multiply(BigDecimal.valueOf(100)).setScale(4, RoundingMode.HALF_UP);
    }

    @Override
    public List<IndicatorAlert> alerts(String alertStatus) {
        IndicatorAlert probe = new IndicatorAlert();
        probe.setAlertStatus(alertStatus);
        return alertMapper.selectList(probe);
    }

    @Override
    @Transactional
    public void handleAlert(Long alertId, String alertStatus) {
        IndicatorAlert exist = alertMapper.selectById(alertId);
        if (exist == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        IndicatorAlert update = new IndicatorAlert();
        update.setAlertId(alertId);
        update.setAlertStatus(alertStatus);
        update.setHandledBy(UserContext.getUserId());
        update.setHandledAt(LocalDateTime.now());
        alertMapper.updateById(update);
    }
}