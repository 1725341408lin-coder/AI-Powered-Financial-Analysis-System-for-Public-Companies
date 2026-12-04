/**
 * ============================================================
 * 页面模块：报表数据  ★ 交接模块（可独立开发/维护）
 * ------------------------------------------------------------
 * 职责：
 *   1. 按公司 + 报表类型筛选已导入报表
 *   2. 点击行打开抽屉，查看该报表的科目明细
 * 依赖后端：
 *   GET /api/reports?companyId=&statementType=&reportYear=
 *   GET /api/reports/{id}/items
 * 数据结构：FinancialReport / ReportItem（见 domain 包）
 * ============================================================
 */
(function () {
  const { ref, reactive, onMounted } = Vue;
  const { Api, H, store, loadCompanies, ElMessage } = window.App;

  window.PageReports = {
    template: `
      <div>
        <div class="page-title">报表数据</div>
        <div class="card">
          <div style="display:flex; gap:12px; margin-bottom:14px; flex-wrap:wrap; align-items:center">
            <el-select v-model="query.companyId" placeholder="选择公司" style="width:240px" @change="load">
              <el-option v-for="c in store.companies" :key="c.companyId" :label="c.companyName + ' (' + c.stockCode + ')'" :value="c.companyId" />
            </el-select>
            <el-select v-model="query.statementType" placeholder="全部报表类型" style="width:160px" clearable @change="load">
              <el-option label="资产负债表" value="BS" />
              <el-option label="利润表" value="IS" />
              <el-option label="现金流量表" value="CF" />
            </el-select>
            <el-button type="primary" @click="load">查询</el-button>
            <span class="hint">共 {{ reports.length }} 份报表，点击任意行查看科目明细</span>
          </div>
          <el-table :data="reports" size="small" v-loading="loading" @row-click="open" style="cursor:pointer">
            <el-table-column prop="reportDate" label="报告日期" width="130" />
            <el-table-column label="报表类型" width="130">
              <template #default="{row}">{{ H.statementName(row.statementType) }}</template>
            </el-table-column>
            <el-table-column prop="reportType" label="期间" width="100" />
            <el-table-column prop="reportYear" label="年度" width="90" />
            <el-table-column prop="reportScope" label="口径" width="110" />
            <el-table-column prop="unit" label="单位" width="80" />
            <el-table-column label="状态" width="100">
              <template #default="{row}">
                <el-tag size="small" :type="row.dataStatus===1?'success':'info'">{{ row.dataStatus===1?'已归档':'草稿' }}</el-tag>
              </template>
            </el-table-column>
          </el-table>
        </div>

        <el-drawer v-model="drawer" :title="current ? (H.statementName(current.statementType) + ' · ' + current.reportDate) : '科目明细'" size="45%">
          <el-table :data="items" size="small" v-loading="itemsLoading" height="calc(100vh - 140px)">
            <el-table-column prop="itemName" label="科目名称" />
            <el-table-column prop="itemCode" label="编码" width="100" />
            <el-table-column label="金额" width="170" align="right">
              <template #default="{row}">{{ H.formatAmount(row.amount) }}</template>
            </el-table-column>
            <el-table-column prop="unit" label="单位" width="70" />
          </el-table>
        </el-drawer>
      </div>`,
    setup() {
      const query = reactive({ companyId: null, statementType: '' });
      const reports = ref([]);
      const items = ref([]);
      const current = ref(null);
      const drawer = ref(false);
      const loading = ref(false);
      const itemsLoading = ref(false);

      async function load() {
        const cid = query.companyId || (store.companies[0] && store.companies[0].companyId);
        if (!cid) { reports.value = []; return; }
        query.companyId = cid;
        loading.value = true;
        try {
          let url = '/api/reports?companyId=' + cid;
          if (query.statementType) url += '&statementType=' + query.statementType;
          reports.value = (await Api.get(url)) || [];
        } catch (e) {
          ElMessage.error(e.message);
        } finally {
          loading.value = false;
        }
      }

      async function open(row) {
        current.value = row;
        drawer.value = true;
        itemsLoading.value = true;
        items.value = [];
        try {
          items.value = (await Api.get('/api/reports/' + row.reportId + '/items')) || [];
        } catch (e) {
          ElMessage.error(e.message);
        } finally {
          itemsLoading.value = false;
        }
      }

      onMounted(async () => {
        if (!store.companies.length) await loadCompanies();
        await load();
      });

      return { store, H, query, reports, items, current, drawer, loading, itemsLoading, load, open };
    },
  };
})();