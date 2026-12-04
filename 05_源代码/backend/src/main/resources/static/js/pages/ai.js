/**
 * 页面模块：AI 设置
 * 职责：配置大模型接口（地址 / Key / 模型名），支持连通性测试
 * 依赖后端：
 *   GET  /api/ai/config
 *   PUT  /api/ai/config
 *   POST /api/ai/test
 */
(function () {
  const { reactive, ref, onMounted } = Vue;
  const { Api, ElMessage } = window.App;

  window.PageAi = {
    template: `
      <div>
        <div class="page-title">AI 设置</div>
        <div class="card">
          <h3>大模型接口配置（OpenCodeGo / DeepSeek / OpenAI 兼容）</h3>
          <p class="hint" style="margin-bottom:16px">
            填入 API 地址、Key 与模型名称后点「保存」。保存后到「智能问答」页即可使用，配置会写入数据库、重启不丢失。
            <br/>地址可只填到域名或 <code>/v1</code> 为止，系统会自动补全为 <code>https://…/v1/chat/completions</code>。
          </p>
          <el-form label-width="110px" style="max-width:620px">
            <el-form-item label="API 地址">
              <el-input v-model="cfg.url" placeholder="https://api.deepseek.com/v1" />
            </el-form-item>
            <el-form-item label="API Key">
              <el-input v-model="cfg.key" type="password" show-password placeholder="sk-..." />
            </el-form-item>
            <el-form-item label="模型名称">
              <el-input v-model="cfg.model" placeholder="如 deepseek-chat / gpt-4o-mini" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="save">保存 AI 设置</el-button>
              <el-button :loading="testing" @click="test">测试连接</el-button>
            </el-form-item>
          </el-form>
          <el-alert v-if="testResult" :title="testResult" :type="testOk ? 'success' : 'error'" :closable="false" show-icon />
        </div>
      </div>`,
    setup() {
      const cfg = reactive({ url: '', key: '', model: '' });
      const testing = ref(false);
      const testResult = ref('');
      const testOk = ref(false);

      async function loadConfig() {
        try {
          Object.assign(cfg, await Api.get('/api/ai/config'));
        } catch (e) { /* 忽略 */ }
      }
      async function save() {
        try {
          await Api.put('/api/ai/config', cfg);
          ElMessage.success('已保存');
        } catch (e) {
          ElMessage.error(e.message);
        }
      }
      async function test() {
        testing.value = true;
        testResult.value = '';
        try {
          const reply = await Api.post('/api/ai/test', {});
          testOk.value = true;
          testResult.value = '连接成功，模型回复：' + reply;
        } catch (e) {
          testOk.value = false;
          testResult.value = '连接失败：' + e.message;
        } finally {
          testing.value = false;
        }
      }

      onMounted(loadConfig);
      return { cfg, testing, testResult, testOk, save, test };
    },
  };
})();