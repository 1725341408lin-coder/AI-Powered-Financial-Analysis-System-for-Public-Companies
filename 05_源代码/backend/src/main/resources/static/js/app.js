/**
 * 应用入口：登录态、主布局、左侧菜单
 * 各页面模块在 js/pages/ 下独立维护，通过 window.PageXxx 注册。
 */
(function () {
  const { ref, reactive, computed, onMounted } = Vue;
  const { store, Api, H, loadCompanies, loadSessions, loadStats, ElMessage } = window.App;
  const { createApp } = Vue;

  const Root = {
    template: '#tpl-root',
    setup() {
      const authMode = ref('login');
      const authLoading = ref(false);
      const loginForm = reactive({ username: '', password: '' });
      const regForm = reactive({ username: '', realName: '', password: '' });

      const roleName = computed(() => H.roleMap[store.me.roleCode] || store.me.roleCode || '');
      const avatarChar = computed(() => (store.me.realName || store.me.username || '?').slice(0, 1));
      const isAdmin = computed(() => store.me.roleCode === 'admin');

      const menus = computed(() => {
        const m = [
          { key: 'dashboard', label: '工作台', ic: '🏠' },
          { key: 'company', label: '公司档案', ic: '🏢' },
          { key: 'import', label: '报表导入', ic: '📥' },
          { key: 'reports', label: '报表数据', ic: '📄' },
          { key: 'board', label: '财务看板', ic: '📊' },
          { key: 'chat', label: '智能问答', ic: '🤖' },
          { key: 'notify', label: '消息通知', ic: '🔔' },
          { key: 'ai', label: 'AI 设置', ic: '🔑' },
        ];
        if (isAdmin.value) m.push({ key: 'admin', label: '系统管理', ic: '⚙️' });
        return m;
      });

      async function bootstrap() {
        try {
          Object.assign(store.me, await Api.get('/api/user/profile'));
          await Promise.all([loadCompanies(), loadSessions(), loadStats()]);
        } catch (e) { /* 登录态失效时由拦截器返回 401 */ }
      }

      async function doLogin() {
        authLoading.value = true;
        try {
          const d = await Api.post('/api/auth/login', { username: loginForm.username, password: loginForm.password });
          store.token = d.token;
          localStorage.setItem('token', d.token);
          Object.assign(store.me, d.user || {});
          store.page = 'dashboard';
          await bootstrap();
        } catch (e) {
          ElMessage.error(e.message);
        } finally {
          authLoading.value = false;
        }
      }

      async function doRegister() {
        authLoading.value = true;
        try {
          await Api.post('/api/auth/register', {
            username: regForm.username, password: regForm.password, realName: regForm.realName,
          });
          ElMessage.success('注册成功，请登录');
          authMode.value = 'login';
          loginForm.username = regForm.username;
        } catch (e) {
          ElMessage.error(e.message);
        } finally {
          authLoading.value = false;
        }
      }

      function logout() {
        store.token = '';
        localStorage.removeItem('token');
        store.page = 'dashboard';
        Object.keys(store.me).forEach((k) => delete store.me[k]);
      }

      function switchPage(p) {
        store.page = p;
      }

      onMounted(async () => {
        if (store.token) await bootstrap();
      });

      return { store, authMode, authLoading, loginForm, regForm, roleName, avatarChar,
               menus, doLogin, doRegister, logout, switchPage };
    },
  };

  const app = createApp(Root);
  app.component('page-dashboard', window.PageDashboard);
  app.component('page-company', window.PageCompany);
  app.component('page-import', window.PageImport);
  app.component('page-reports', window.PageReports);
  app.component('page-board', window.PageBoard);
  app.component('page-chat', window.PageChat);
  app.component('page-notify', window.PageNotify);
  app.component('page-ai', window.PageAi);
  app.component('page-admin', window.PageAdmin);

  app.use(ElementPlus);
  for (const [name, comp] of Object.entries(window.ElementPlusIconsVue || {})) {
    app.component(name, comp);
  }
  app.mount('#app');
})();