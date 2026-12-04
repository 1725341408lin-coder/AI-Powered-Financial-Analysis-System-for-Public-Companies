/**
 * 页面模块：工作台
 * 职责：统计卡片 + 快捷入口 + 最近分析会话
 */
(function () {
  const { ref, onMounted } = Vue;
  const { Api, store, loadStats, loadSessions, ElMessage } = window.App;

  window.PageDashboard = {
    template: `
      <div>
        <div class="page-title">工作台</div>
        <div class="stat-grid">
          <div class="stat"><div class="num">{{ store.stats.companyCount }}</div><div class="lbl">已登记公司</div></div>
          <div class="stat"><div class="num">{{ store.stats.reportCount }}</div><div class="lbl">已归档报表</div></div>
          <div class="stat"><div class="num">{{ store.stats.sessionCount }}</div><div class="lbl">历史会话</div></div>
          <div class="stat"><div class="num">{{ store.stats.alertCount }}</div><div class="lbl">待处理预警</div></div>
        </div>
        <div class="card">
          <h3>快捷操作</h3>
          <el-button class="quick-btn" type="primary" icon="Upload" @click="go('import')">导入年报</el-button>
          <el-button class="quick-btn" type="success" icon="ChatDotRound" @click="go('chat')">智能问答</el-button>
          <el-button class="quick-btn" icon="DataAnalysis" @click="go('company')">公司档案</el-button>
        </div>
        <div class="card">
          <h3>最近分析</h3>
          <el-empty v-if="!store.sessions.length" description="暂无历史会话" :image-size="80" />
          <el-table v-else :data="store.sessions" size="small">
            <el-table-column prop="title" label="会话名称" />
            <el-table-column prop="lastMessageAt" label="时间" width="200" />
            <el-table-column label="操作" width="120">
              <template #default="{row}">
                <el-button link type="primary" @click="openSession(row)">进入</el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </div>`,
    setup() {
      function go(page) {
        store.page = page;
      }
      function openSession(row) {
        store.pendingSession = row;
        store.page = 'chat';
      }
      onMounted(async () => {
        await Promise.all([loadStats(), loadSessions()]);
      });
      return { store, go, openSession };
    },
  };
})();