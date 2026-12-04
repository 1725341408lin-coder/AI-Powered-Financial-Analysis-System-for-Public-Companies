package com.financial.analysis.module.chat.service.impl;

import com.financial.analysis.common.BusinessException;
import com.financial.analysis.common.ErrorCode;
import com.financial.analysis.domain.ChatMessage;
import com.financial.analysis.domain.ChatSession;
import com.financial.analysis.domain.ChatSessionReport;
import com.financial.analysis.domain.CompanyInfo;
import com.financial.analysis.domain.FinancialIndicator;
import com.financial.analysis.domain.FinancialReport;
import com.financial.analysis.domain.ReportItem;
import com.financial.analysis.mapper.ChatMessageMapper;
import com.financial.analysis.mapper.ChatSessionMapper;
import com.financial.analysis.mapper.ChatSessionReportMapper;
import com.financial.analysis.mapper.CompanyInfoMapper;
import com.financial.analysis.mapper.FinancialIndicatorMapper;
import com.financial.analysis.mapper.FinancialReportMapper;
import com.financial.analysis.mapper.ReportItemMapper;
import com.financial.analysis.module.ai.service.AIGatewayService;
import com.financial.analysis.module.chat.service.ChatService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class ChatServiceImpl implements ChatService {

    private static final String SYSTEM_PROMPT = "你是上市公司财务分析助手。你会收到某份财务报表的结构化数据与同期财务指标，"
            + "请严格基于这些数据回答问题，回答简洁专业；数据中没有的内容请明确说明无法判断，不要编造数字。";

    /** 单份报表最多注入的科目条数，控制上下文长度 */
    private static final int MAX_ITEMS = 130;

    private final ChatSessionMapper sessionMapper;
    private final ChatSessionReportMapper sessionReportMapper;
    private final ChatMessageMapper messageMapper;
    private final FinancialReportMapper reportMapper;
    private final ReportItemMapper reportItemMapper;
    private final FinancialIndicatorMapper indicatorMapper;
    private final CompanyInfoMapper companyMapper;
    private final AIGatewayService aiGatewayService;

    public ChatServiceImpl(ChatSessionMapper sessionMapper,
                           ChatSessionReportMapper sessionReportMapper,
                           ChatMessageMapper messageMapper,
                           FinancialReportMapper reportMapper,
                           ReportItemMapper reportItemMapper,
                           FinancialIndicatorMapper indicatorMapper,
                           CompanyInfoMapper companyMapper,
                           AIGatewayService aiGatewayService) {
        this.sessionMapper = sessionMapper;
        this.sessionReportMapper = sessionReportMapper;
        this.messageMapper = messageMapper;
        this.reportMapper = reportMapper;
        this.reportItemMapper = reportItemMapper;
        this.indicatorMapper = indicatorMapper;
        this.companyMapper = companyMapper;
        this.aiGatewayService = aiGatewayService;
    }

    @Override
    @Transactional
    public Long createSession(Long userId, String title, Long companyId, List<Long> reportIds) {
        ChatSession session = new ChatSession();
        session.setSessionNo("CHAT" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + UUID.randomUUID().toString().substring(0, 4));
        session.setUserId(userId);
        session.setCompanyId(companyId);
        // 兼容字段：记录首个报表
        if (reportIds != null && !reportIds.isEmpty()) {
            session.setReportId(reportIds.get(0));
        }
        session.setTitle(title == null || title.isBlank() ? "新会话" : title);
        session.setIsSaved(0);
        session.setMessageCount(0);
        sessionMapper.insert(session);

        if (reportIds != null) {
            for (Long reportId : reportIds) {
                if (reportId == null) {
                    continue;
                }
                ChatSessionReport link = new ChatSessionReport();
                link.setSessionId(session.getSessionId());
                link.setReportId(reportId);
                sessionReportMapper.insert(link);
            }
        }
        return session.getSessionId();
    }

    @Override
    public List<Long> listReportIds(Long sessionId) {
        ChatSessionReport probe = new ChatSessionReport();
        probe.setSessionId(sessionId);
        List<Long> ids = new ArrayList<>();
        for (ChatSessionReport link : sessionReportMapper.selectList(probe)) {
            ids.add(link.getReportId());
        }
        return ids;
    }

    @Override
    public List<ChatMessage> listMessages(Long sessionId) {
        ChatMessage probe = new ChatMessage();
        probe.setSessionId(sessionId);
        List<ChatMessage> list = messageMapper.selectList(probe);
        list.sort(Comparator.comparing(ChatMessage::getSequenceNo,
                Comparator.nullsLast(Comparator.naturalOrder())));
        return list;
    }

    @Override
    public List<ChatSession> listSessions(Long userId, Integer isSaved) {
        ChatSession probe = new ChatSession();
        probe.setUserId(userId);
        if (isSaved != null) {
            probe.setIsSaved(isSaved);
        }
        return sessionMapper.selectList(probe);
    }

    @Override
    @Transactional
    public ChatMessage send(Long userId, Long sessionId, String content) {
        ChatSession session = sessionMapper.selectById(sessionId);
        if (session == null || !session.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.NOT_FOUND.getCode(), "会话不存在");
        }
        int seq = (session.getMessageCount() == null ? 0 : session.getMessageCount()) + 1;
        ChatMessage userMsg = new ChatMessage();
        userMsg.setSessionId(sessionId);
        userMsg.setSequenceNo(seq);
        userMsg.setMessageRole("USER");
        userMsg.setContent(content);
        userMsg.setGenerationStatus("SUCCESS");
        messageMapper.insert(userMsg);

        ChatMessage aiMsg = new ChatMessage();
        aiMsg.setSessionId(sessionId);
        aiMsg.setSequenceNo(seq + 1);
        aiMsg.setMessageRole("ASSISTANT");
        try {
            String context = buildReportContext(session);
            aiMsg.setContent(aiGatewayService.generate(content, context));
            aiMsg.setGenerationStatus("SUCCESS");
        } catch (Exception e) {
            aiMsg.setContent("AI 回答生成失败：" + (e.getMessage() == null ? "未知原因" : e.getMessage()));
            aiMsg.setGenerationStatus("FAILED");
            aiMsg.setErrorMessage(e.getMessage());
        }
        messageMapper.insert(aiMsg);

        ChatSession update = new ChatSession();
        update.setSessionId(sessionId);
        update.setMessageCount(seq + 1);
        update.setLastMessageAt(LocalDateTime.now());
        sessionMapper.updateById(update);
        return aiMsg;
    }

    /**
     * 构造注入给大模型的上下文：公司信息 + 每份所选报表的科目数据 + 同期财务指标。
     * 会话可关联多张报表（如资产负债表 + 利润表 + 现金流量表）。
     */
    private String buildReportContext(ChatSession session) {
        List<Long> reportIds = listReportIds(session.getSessionId());
        if (reportIds.isEmpty() && session.getReportId() != null) {
            reportIds = List.of(session.getReportId());
        }
        if (reportIds.isEmpty()) {
            String company = companyName(session.getCompanyId());
            return "【数据范围】未指定具体报表" + (company == null ? "" : "，公司：" + company);
        }

        StringBuilder sb = new StringBuilder();
        Long companyId = session.getCompanyId();
        sb.append("【公司】").append(companyName(companyId)).append('\n');
        sb.append("【本次分析涉及的报表】共 ").append(reportIds.size()).append(" 份\n\n");

        for (Long reportId : reportIds) {
            FinancialReport report = reportMapper.selectById(reportId);
            if (report == null) {
                continue;
            }
            sb.append("—— ").append(statementName(report.getStatementType()))
                    .append(" · ").append(report.getReportDate())
                    .append("（期间 ").append(report.getReportType())
                    .append("，单位 ").append(report.getUnit() == null ? "元" : report.getUnit())
                    .append("）——\n");

            ReportItem probe = new ReportItem();
            probe.setReportId(report.getReportId());
            List<ReportItem> items = reportItemMapper.selectList(probe);
            items.sort(Comparator.comparing(ReportItem::getSourceRowNo,
                    Comparator.nullsLast(Comparator.naturalOrder())));
            int limit = Math.min(items.size(), MAX_ITEMS);
            for (int i = 0; i < limit; i++) {
                ReportItem item = items.get(i);
                sb.append(item.getItemName()).append("：").append(format(item.getAmount())).append('\n');
            }
            if (items.size() > limit) {
                sb.append("（另有 ").append(items.size() - limit).append(" 个科目未列出）\n");
            }
            sb.append('\n');

            // 同期指标，便于模型直接引用
            FinancialIndicator ip = new FinancialIndicator();
            ip.setCompanyId(report.getCompanyId());
            ip.setReportDate(report.getReportDate());
            List<FinancialIndicator> indicators = indicatorMapper.selectList(ip);
            if (!indicators.isEmpty()) {
                sb.append("【").append(report.getReportDate()).append(" 同期财务指标】\n");
                for (FinancialIndicator ind : indicators) {
                    if (ind.getIndicatorValue() == null) {
                        continue;
                    }
                    sb.append(ind.getIndicatorName()).append("：")
                            .append(ind.getIndicatorValue().stripTrailingZeros().toPlainString())
                            .append(ind.getUnit() == null ? "" : ind.getUnit()).append('\n');
                }
                sb.append('\n');
            }
        }
        return sb.toString();
    }

    private String companyName(Long companyId) {
        if (companyId == null) {
            return null;
        }
        CompanyInfo c = companyMapper.selectById(companyId);
        return c == null ? null : c.getCompanyName() + "（" + c.getStockCode() + "）";
    }

    private static String statementName(String type) {
        if ("BS".equals(type)) {
            return "资产负债表";
        }
        if ("IS".equals(type)) {
            return "利润表";
        }
        if ("CF".equals(type)) {
            return "现金流量表";
        }
        return String.valueOf(type);
    }

    private static String format(BigDecimal v) {
        return v == null ? "-" : String.format("%,.2f", v);
    }

    @Override
    @Transactional
    public void saveSession(Long userId, Long sessionId) {
        ChatSession session = sessionMapper.selectById(sessionId);
        if (session == null || !session.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.NOT_FOUND.getCode(), "会话不存在");
        }
        ChatSession update = new ChatSession();
        update.setSessionId(sessionId);
        update.setIsSaved(1);
        sessionMapper.updateById(update);
    }

    /** 供外部（如 AI 网关）复用的系统提示词 */
    public static String systemPrompt() {
        return SYSTEM_PROMPT;
    }
}