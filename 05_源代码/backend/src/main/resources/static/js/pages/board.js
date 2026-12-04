/**
 * ============================================================
 * 页面模块：财务看板  ★ 交接模块（可独立开发/维护）
 * ------------------------------------------------------------
 * 职责：
 *   1. 选择公司 + 报告期，展示该期的财务指标
 *   2. 触发指标重算
 *   3. 「打开报表」：调用系统默认程序打开原始文件
 *      （容器部署时自动降级为下载）
 * 依赖后端：
 *   GET  /api/reports?companyId=            取可选报告期
 *   GET  /api/indicators?companyId=&reportDate=
 *   POST /api/indicators/calc?companyId=    重算指标
 *   POST /api/reports/{id}/open             打开原始报表
 * ============================================================
 */
(function () {
  const { ref, reactive, computed, onMounted } = Vue;
  const { Api, H, store, loadCompanies, ElMessage } = window.App;

  window.PageBoard = {
    template: `
      <div>
        <div class="page-title">财务看板</div>
        <div class="card">
          <div style="display:flex; gap:12px; margin-bottom:14px; flex-wrap:wrap; align-items:center">
            <el-select v-model="query.companyId" placeholder="选择公司" style="width:240px" @change="onCompanyChange">
              <el-option v-for="c in store.companies" :key="c.companyId" :label="c.companyName + ' (' + c.stockCode + ')'" :value="c.companyId" />
            </el-select>
            <el-select v-model="query.reportDate" placeholder="选择报告期" style="width:180px" clearable @change="loadIndicators">
              <el-option v-for="d in dates" :key="d" :label="d" :value="d" />
            </el-select>
            <el-button type="primary" @click="loadIndicators">查询</el-button>
            <el-button type="success" :loading="calculating" icon="Refresh" @click="calc">重新计算指标</el-button>
            <el-button type="warning" icon="Document" :disabled="!query.reportDate" :loading="opening" @click="openReport">打开报表</el-button>
            <span class="hint">共 {{ indicators.length }} 条指标</span>
          </div>
          <el-alert v-if="!indicators.length" type="info" :closable="false" show-icon
                    title="暂无指标数据：请先导入报表，或点击「重新计算指标」" style="margin-bottom:12px" />
          <el-table :data="indicators" size="small" v-loading="loading" height="500">
            <el-table-column prop="indicatorName" label="指标" width="150" />
            <el-table-column prop="indicatorCode" label="编码" width="180" />
            <el-table-column label="数值" width="140" align="right">
              <template #default="{row}">{{ H.formatAmount(row.indicatorValue) }}</template>
            </el-table-column>
            <el-table-column prop="unit" label="单位" width="70" />
            <el-table-column prop="calcFormula" label="计算口径" show-overflow-tooltip />
          </el-table>
        </div>
      </div>`,
    setup() {
      const query = reactive({ companyId: null, reportDate: '' });
      const reports = ref([]);
      const indicators = ref([]);
      const loading = ref(false);
      const calculating = ref(false);
      const opening = ref(false);

      const dates = computed(() => {
        const set = new Set(reports.value.map((r) => r.reportDate).filter(Boolean));
        return [...set].sort().reverse();
      });

      async function loadReports() {
        if (!query.companyId) { reports.value = []; return; }
        try {
          reports.value = (await Api.get('/api/reports?companyId=' + query.companyId)) || [];
        } catch (e) {
          reports.value = [];
        }
      }

      async function onCompanyChange() {
        query.reportDate = '';
        await loadReports();
        if (dates.value.length) query.reportDate = dates.value[0];
        await loadIndicators();
      }

      async function loadIndicators() {
        if (!query.companyId) { indicators.value = []; return; }
        loading.value = true;
        try {
          let url = '/api/indicators?companyId=' + query.companyId;
          if (query.reportDate) url += '&reportDate=' + query.reportDate;
          indicators.value = (await Api.get(url)) || [];
        } catch (e) {
          ElMessage.error(e.message);
        } finally {
          loading.value = false;
        }
      }

      async function calc() {
        if (!query.companyId) return ElMessage.warning('请先选择公司');
        calculating.value = true;
        try {
          const n = await Api.post('/api/indicators/calc?companyId=' + query.companyId, {});
          ElMessage.success('指标计算完成，共 ' + n + ' 项');
          await loadReports();
          await loadIndicators();
        } catch (e) {
          ElMessage.error(e.message);
        } finally {
          calculating.value = false;
        }
      }

      async function openReport() {
        if (!query.reportDate) return ElMessage.warning('请先选择报告期');
        const report = reports.value.find((r) => r.reportDate === query.reportDate && r.statementType === 'BS')
          || reports.value.find((r) => r.reportDate === query.reportDate);
        if (!report) return ElMessage.warning('该报告期没有关联的报表文件');
        opening.value = true;
        try {
          const res = await Api.post('/api/reports/' + report.reportId + '/open', {});
          if (res.opened) {
            ElMessage.success(res.message || '已用默认程序打开');
          } else {
            ElMessage.warning({ message: res.message || '已改为下载', duration: 6000 });
            if (res.downloadUrl) window.open(res.downloadUrl, '_blank');
          }
        } catch (e) {
          ElMessage.error(e.message);
        } finally {
          opening.value = false;
        }
      }

      onMounted(async () => {
        if (!store.companies.length) await loadCompanies();
        if (!query.companyId && store.companies.length) query.companyId = store.companies[0].companyId;
        await loadReports();
        if (dates.value.length) query.reportDate = dates.value[0];
        await loadIndicators();
      });

      return { store, H, query, reports, indicators, loading, calculating, opening, dates,
               onCompanyChange, loadIndicators, calc, openReport };
    },
  };
})();