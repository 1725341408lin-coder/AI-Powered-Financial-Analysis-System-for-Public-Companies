/**
 * 页面模块：公司档案
 * 职责：公司列表查询、新增/编辑（证券代码保存后不可改）、关注
 */
(function () {
  const { ref, reactive, onMounted } = Vue;
  const { Api, H, store, loadCompanies, ElMessage } = window.App;

  window.PageCompany = {
    template: `
      <div>
        <div class="page-title">公司档案</div>
        <div class="card">
          <div style="display:flex; gap:12px; margin-bottom:14px; flex-wrap:wrap">
            <el-input v-model="query.stockCode" placeholder="证券代码" style="width:140px" clearable />
            <el-input v-model="query.industryCode" placeholder="行业编码" style="width:140px" clearable />
            <el-button type="primary" @click="load">查询</el-button>
            <el-button type="success" icon="Plus" @click="showAdd">新增公司</el-button>
          </div>
          <el-table :data="store.companies" size="small" v-loading="loading">
            <el-table-column prop="stockCode" label="证券代码" width="100" />
            <el-table-column prop="companyName" label="公司名称" />
            <el-table-column prop="industryName" label="行业" width="140" />
            <el-table-column label="状态" width="80">
              <template #default="{row}">
                <el-tag :type="row.status===1?'success':'info'" size="small">{{ row.status===1?'正常':'停用' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="160">
              <template #default="{row}">
                <el-button link type="primary" @click="showEdit(row)">编辑</el-button>
                <el-button link type="warning" @click="follow(row)">关注</el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>

        <el-dialog v-model="dialog" :title="form.companyId ? '编辑公司档案' : '新增公司档案'" width="560px">
          <el-form :model="form" label-width="100px">
            <el-form-item label="证券代码" required>
              <el-input v-model="form.stockCode" :disabled="!!form.companyId" placeholder="如 000898（保存后不可修改）" />
            </el-form-item>
            <el-form-item label="公司名称" required>
              <el-input v-model="form.companyName" placeholder="如 鞍钢股份有限公司" />
            </el-form-item>
            <el-form-item label="所属行业" required>
              <el-select v-model="form.industryCode" placeholder="请选择行业" style="width:100%" @change="onIndustryChange">
                <el-option v-for="i in H.industries" :key="i.code" :label="i.name" :value="i.code" />
              </el-select>
            </el-form-item>
            <el-form-item label="注册地">
              <el-input v-model="form.registeredAddress" placeholder="如 辽宁省鞍山市" />
            </el-form-item>
            <el-form-item label="主营业务">
              <el-input v-model="form.mainBusiness" type="textarea" :rows="3" maxlength="500" show-word-limit placeholder="限 500 字" />
            </el-form-item>
          </el-form>
          <template #footer>
            <el-button @click="dialog=false">取消</el-button>
            <el-button type="primary" :loading="saving" @click="save">保存</el-button>
          </template>
        </el-dialog>
      </div>`,
    setup() {
      const loading = ref(false);
      const saving = ref(false);
      const dialog = ref(false);
      const query = reactive({ stockCode: '', industryCode: '' });
      const form = reactive({ companyId: null, stockCode: '', companyName: '', industryCode: '', industryName: '', registeredAddress: '', mainBusiness: '' });

      async function load() {
        loading.value = true;
        try {
          let url = '/api/companies?page=1&size=100';
          if (query.stockCode) url += '&stockCode=' + encodeURIComponent(query.stockCode);
          if (query.industryCode) url += '&industryCode=' + encodeURIComponent(query.industryCode);
          const d = await Api.get(url);
          store.companies = d.list || [];
          store.stats.companyCount = d.total || 0;
        } catch (e) {
          ElMessage.error(e.message);
        } finally {
          loading.value = false;
        }
      }

      function resetForm() {
        Object.assign(form, { companyId: null, stockCode: '', companyName: '', industryCode: '', industryName: '', registeredAddress: '', mainBusiness: '' });
      }
      function showAdd() {
        resetForm();
        dialog.value = true;
      }
      function showEdit(row) {
        Object.assign(form, {
          companyId: row.companyId,
          stockCode: row.stockCode,
          companyName: row.companyName,
          industryCode: row.industryCode,
          industryName: row.industryName,
          registeredAddress: row.registeredAddress || '',
          mainBusiness: row.mainBusiness || '',
        });
        dialog.value = true;
      }
      function onIndustryChange(code) {
        const ind = H.industries.find((i) => i.code === code);
        form.industryName = ind ? ind.name : '';
      }
      async function save() {
        if (!form.companyName.trim()) return ElMessage.warning('请填写公司名称');
        if (!form.stockCode.trim()) return ElMessage.warning('请填写证券代码');
        if (!form.industryCode) return ElMessage.warning('请选择所属行业');
        saving.value = true;
        try {
          const payload = { ...form };
          if (payload.companyId) {
            await Api.put('/api/companies/' + payload.companyId, payload);
          } else {
            delete payload.companyId;
            await Api.post('/api/companies', payload);
          }
          ElMessage.success('保存成功');
          dialog.value = false;
          await load();
        } catch (e) {
          ElMessage.error(e.message);
        } finally {
          saving.value = false;
        }
      }
      async function follow(row) {
        try {
          await Api.post('/api/companies/' + row.companyId + '/follow', {});
          ElMessage.success('已关注');
        } catch (e) {
          ElMessage.error(e.message);
        }
      }

      onMounted(async () => {
        if (!store.companies.length) await loadCompanies();
      });

      return { store, H, loading, saving, dialog, query, form, load, showAdd, showEdit, onIndustryChange, save, follow };
    },
  };
})();