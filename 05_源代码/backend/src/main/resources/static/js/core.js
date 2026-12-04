/**
 * 前端核心：全局状态、请求封装、通用工具
 * 所有页面模块通过 window.App 访问，不要直接操作 localStorage / fetch。
 */
(function () {
  const { reactive } = Vue;
  const { ElMessage, ElMessageBox } = ElementPlus;

  /** 全局共享状态 */
  const store = reactive({
    token: localStorage.getItem('token') || '',
    me: {},
    page: 'dashboard',
    companies: [],
    sessions: [],
    stats: { companyCount: 0, reportCount: 0, sessionCount: 0, alertCount: 0 },
    /** 跨页面跳转时传递的会话（工作台 -> 智能问答） */
    pendingSession: null,
  });

  function request(path, opts = {}) {
    const headers = { 'Content-Type': 'application/json' };
    if (store.token) headers['Authorization'] = 'Bearer ' + store.token;
    return fetch(path, { headers, ...opts }).then(async (r) => {
      const data = await r.json().catch(() => ({}));
      if (data.code !== 0) throw new Error(data.message || '请求失败');
      return data.data;
    });
  }

  const Api = {
    get: (path) => request(path),
    post: (path, body) => request(path, { method: 'POST', body: JSON.stringify(body || {}) }),
    put: (path, body) => request(path, { method: 'PUT', body: JSON.stringify(body || {}) }),
    /** multipart 上传：不要手动设置 Content-Type */
    upload: async (path, formData) => {
      const r = await fetch(path, {
        method: 'POST',
        headers: { 'Authorization': 'Bearer ' + store.token },
        body: formData,
      });
      const d = await r.json().catch(() => ({}));
      if (d.code !== 0) throw new Error(d.message || '上传失败');
      return d.data;
    },
  };

  /** 通用工具 */
  const H = {
    statementName(type) {
      return { BS: '资产负债表', IS: '利润表', CF: '现金流量表' }[type] || (type || '-');
    },
    formatAmount(v) {
      if (v === null || v === undefined || v === '') return '-';
      const n = Number(v);
      if (Number.isNaN(n)) return String(v);
      return n.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
    },
    renderMarkdown(text) {
      if (!text) return '';
      try {
        return DOMPurify.sanitize(marked.parse(String(text), { gfm: true, breaks: true }));
      } catch (e) {
        const escaped = String(text)
          .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
        return escaped.split(String.fromCharCode(10)).join('<br/>');
      }
    },
    roleMap: { admin: '系统管理员', analyst: '财务分析师', data: '数据管理员', user: '普通用户' },
    roleTagType(c) {
      return { admin: 'danger', analyst: 'warning', data: 'success', user: 'info' }[c] || 'info';
    },
    industries: [
      { code: 'STEEL', name: '钢铁' },
      { code: 'MANUFACTURE', name: '制造业' },
      { code: 'ENERGY', name: '能源' },
      { code: 'BANK', name: '银行' },
      { code: 'REAL_ESTATE', name: '房地产' },
      { code: 'TECH', name: '信息技术' },
      { code: 'CONSUMER', name: '消费' },
      { code: 'MEDICAL', name: '医药' },
      { code: 'TRANSPORT', name: '交通运输' },
      { code: 'OTHER', name: '其他' },
    ],
    yearRange: Array.from({ length: 2027 - 2005 + 1 }, (_, i) => 2005 + i),
  };

  /** 加载公司列表（多个页面共用） */
  async function loadCompanies() {
    try {
      const d = await Api.get('/api/companies?page=1&size=100');
      store.companies = d.list || [];
      store.stats.companyCount = d.total || 0;
    } catch (e) {
      store.companies = [];
    }
    return store.companies;
  }

  async function loadSessions() {
    try {
      store.sessions = (await Api.get('/api/chat/sessions?isSaved=1')) || [];
      store.stats.sessionCount = store.sessions.length;
    } catch (e) {
      store.sessions = [];
    }
    return store.sessions;
  }

  async function loadStats() {
    try {
      const s = await Api.get('/api/dashboard/stats');
      Object.assign(store.stats, s);
    } catch (e) { /* 忽略 */ }
  }

  window.App = { store, Api, H, loadCompanies, loadSessions, loadStats, ElMessage, ElMessageBox };
})();