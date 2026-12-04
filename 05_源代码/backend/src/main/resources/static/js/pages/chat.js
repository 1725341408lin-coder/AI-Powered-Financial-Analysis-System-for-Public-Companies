/**
 * 页面模块：智能问答
 * 职责：选公司 + 会话标题 + 多选报表 -> 新建会话 -> AI 基于所选报表分析
 * 依赖后端：
 *   GET  /api/reports?companyId=                选择报表
 *   POST /api/chat/sessions                     {title, company_id, report_ids[]}
 *   GET  /api/chat/sessions/{id}/messages       历史消息
 *   POST /api/chat/sessions/{id}/messages       {content}
 *   GET  /api/chat/sessions/{id}/reports        会话关联报表
 */
(function () {
  const { ref, reactive, computed, nextTick, onMounted } = Vue;
  const { Api, H, store, loadCompanies, loadSessions, ElMessage } = window.App;

  window.PageChat = {
    template: `
      <div>
        <div class="page-title">智能问答</div>
        <div class="card">
          <div style="display:flex; gap:12px; margin-bottom:12px; flex-wrap:wrap; align-items:center">
            <el-select v-model="form.companyId" placeholder="选择公司" style="width:230px" @change="onCompanyChange">
              <el-option v-for="c in store.companies" :key="c.companyId" :label="c.companyName + ' (' + c.stockCode + ')'" :value="c.companyId" />
            </el-select>
            <el-input v-model="form.title" placeholder="会话标题（可选）" style="width:220px" clearable />
            <el-button icon="Document" @click="openPicker">选择报表</el-button>
            <el-button type="success" icon="Plus" @click="newChat">新建会话</el-button>
            <span class="hint" v-if="form.reportIds.length">已选 {{ form.reportIds.length }} 份：{{ selectedLabel }}</span>
            <span class="hint" v-else>未选报表时 AI 只能做通用回答，建议先「选择报表」</span>
          </div>
          <div class="chat-box">
            <div class="chat-msgs" ref="msgBox">
              <div v-if="!messages.length" style="text-align:center; color:#bbb; padding-top:60px">
                选择公司与报表后点击「新建会话」，即可基于该报表数据提问<br/>
                例如：“分析一下这家公司这一期的偿债能力”
              </div>
              <div v-for="(m, i) in messages" :key="i" class="msg" :class="m.role==='USER'?'user':'ai'">
                <div v-if="m.role==='USER'" class="bubble">{{ m.content }}</div>
                <div v-else class="bubble md-body" v-html="H.renderMarkdown(m.content)"></div>
              </div>
            </div>
            <div class="chat-input">
              <el-input v-model="input" placeholder="请输入问题，回车发送" size="large" @keyup.enter="send" />
              <el-button type="primary" size="large" :loading="sending" @click="send">发送</el-button>
            </div>
          </div>
        </div>

        <el-dialog v-model="pickerVisible" title="选择报表（可多选）" width="820px">
          <el-alert v-if="!reports.length" type="info" :closable="false" show-icon
                    title="该公司还没有已导入的报表，请先到「报表导入」上传" />
          <template v-else>
            <div class="hint" style="margin-bottom:8px">点击行即可勾选/取消，支持同时选择多张报表（如资产负债表 + 利润表 + 现金流量表）</div>
            <el-table :data="reports" size="small" height="420" @row-click="toggle" :row-class-name="rowClass" style="cursor:pointer">
              <el-table-column width="60" align="center">
                <template #default="{row}">
                  <span v-if="isPicked(row)" style="color:#67c23a;font-size:18px;font-weight:700">✓</span>
                  <span v-else style="color:#dcdfe6;font-size:16px">○</span>
                </template>
              </el-table-column>
              <el-table-column prop="reportDate" label="报告日期" width="130" />
              <el-table-column label="报表类型" width="140">
                <template #default="{row}">{{ H.statementName(row.statementType) }}</template>
              </el-table-column>
              <el-table-column prop="reportType" label="期间" width="100" />
              <el-table-column prop="reportYear" label="年度" width="90" />
              <el-table-column label="状态" width="100">
                <template #default="{row}">
                  <el-tag size="small" :type="row.dataStatus===1?'success':'info'">{{ row.dataStatus===1?'已归档':'草稿' }}</el-tag>
                </template>
              </el-table-column>
            </el-table>
          </template>
          <template #footer>
            <span class="hint" style="float:left;line-height:32px">已选 {{ pickedIds.length }} 份</span>
            <el-button @click="pickerVisible=false">取消</el-button>
            <el-button type="primary" :disabled="!pickedIds.length" @click="confirmPick">确定</el-button>
          </template>
        </el-dialog>
      </div>`,
    setup() {
      const form = reactive({ title: '', companyId: null, reportIds: [] });
      const reports = ref([]);
      const pickerVisible = ref(false);
      const pickedIds = ref([]);
      const messages = ref([]);
      const input = ref('');
      const sending = ref(false);
      const msgBox = ref(null);
      const sessionId = ref(null);

      const selectedLabel = computed(() => form.reportIds.map((id) => {
        const r = reports.value.find((x) => x.reportId === id);
        return r ? H.statementName(r.statementType) + ' ' + r.reportDate : '#' + id;
      }).join('；'));

      async function loadReports() {
        if (!form.companyId) { reports.value = []; return; }
        try {
          reports.value = (await Api.get('/api/reports?companyId=' + form.companyId)) || [];
        } catch (e) {
          reports.value = [];
        }
      }
      async function onCompanyChange() {
        form.reportIds = [];
        pickedIds.value = [];
        await loadReports();
      }
      async function openPicker() {
        if (!form.companyId) return ElMessage.warning('请先选择公司');
        await loadReports();
        pickedIds.value = [...form.reportIds];
        pickerVisible.value = true;
      }
      function isPicked(row) { return pickedIds.value.includes(row.reportId); }
      function toggle(row) {
        const i = pickedIds.value.indexOf(row.reportId);
        if (i >= 0) pickedIds.value.splice(i, 1);
        else pickedIds.value.push(row.reportId);
      }
      function rowClass({ row }) { return isPicked(row) ? 'picked-row' : ''; }
      function confirmPick() {
        form.reportIds = [...pickedIds.value];
        pickerVisible.value = false;
        ElMessage.success('已选择 ' + form.reportIds.length + ' 份报表');
      }

      function scrollBottom() {
        nextTick(() => { if (msgBox.value) msgBox.value.scrollTop = msgBox.value.scrollHeight; });
      }

      async function newChat() {
        if (!form.companyId) return ElMessage.warning('请先选择公司');
        if (!form.reportIds.length) return ElMessage.warning('请先点「选择报表」选定要分析的报表');
        try {
          sessionId.value = await Api.post('/api/chat/sessions', {
            title: form.title || '新会话',
            company_id: form.companyId,
            report_ids: form.reportIds,
          });
          messages.value = [];
          ElMessage.success('会话已创建，可以开始提问了');
          await loadSessions();
        } catch (e) {
          ElMessage.error(e.message);
        }
      }

      async function send() {
        const q = input.value.trim();
        if (!q) return;
        if (!sessionId.value) {
          await newChat();
          if (!sessionId.value) return;
        }
        messages.value.push({ role: 'USER', content: q });
        input.value = '';
        sending.value = true;
        scrollBottom();
        try {
          const m = await Api.post('/api/chat/sessions/' + sessionId.value + '/messages', { content: q });
          messages.value.push({ role: 'ASSISTANT', content: m.content });
        } catch (e) {
          messages.value.push({ role: 'ASSISTANT', content: '回答失败：' + e.message });
        } finally {
          sending.value = false;
          scrollBottom();
        }
      }

      async function openSession(row) {
        sessionId.value = row.sessionId;
        form.title = row.title;
        form.companyId = row.companyId;
        messages.value = [];
        try {
          const history = (await Api.get('/api/chat/sessions/' + row.sessionId + '/messages')) || [];
          messages.value = history
            .filter((m) => m.messageRole === 'USER' || m.messageRole === 'ASSISTANT')
            .map((m) => ({ role: m.messageRole, content: m.content }));
          form.reportIds = (await Api.get('/api/chat/sessions/' + row.sessionId + '/reports')) || [];
          await loadReports();
          scrollBottom();
        } catch (e) {
          ElMessage.error('加载会话记录失败：' + e.message);
        }
      }

      onMounted(async () => {
        if (!store.companies.length) await loadCompanies();
        if (!form.companyId && store.companies.length) form.companyId = store.companies[0].companyId;
        await loadReports();
        // 从工作台跳转过来时，自动打开对应会话
        if (store.pendingSession) {
          const row = store.pendingSession;
          store.pendingSession = null;
          await openSession(row);
        }
      });

      return { store, H, form, reports, pickerVisible, pickedIds, messages, input, sending, msgBox,
               selectedLabel, onCompanyChange, openPicker, isPicked, toggle, rowClass, confirmPick, newChat, send };
    },
  };
})();