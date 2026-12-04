/**
 * 页面模块：报表导入
 * 职责：选择公司与年度范围、多文件上传（三大报表一次导入）、展示导入结果
 */
(function () {
  const { ref, reactive, onMounted } = Vue;
  const { Api, H, store, loadCompanies, loadStats, ElMessage } = window.App;

  window.PageImport = {
    template: `
      <div>
        <div class="page-title">报表导入</div>
        <div class="card">
          <el-form :model="form" label-width="100px" style="max-width:680px">
            <el-form-item label="公司" required>
              <el-select v-model="form.companyId" placeholder="选择已登记公司" style="width:100%">
                <el-option v-for="c in store.companies" :key="c.companyId" :label="c.companyName + ' (' + c.stockCode + ')'" :value="c.companyId" />
              </el-select>
              <div v-if="!store.companies.length" class="hint">还没有公司，请先到「公司档案」新增公司</div>
            </el-form-item>
            <el-form-item label="年度范围">
              <el-select v-model="form.yearStart" style="width:150px">
                <el-option v-for="y in H.yearRange" :key="y" :label="y + ' 年'" :value="y" />
              </el-select>
              <span style="margin:0 8px">至</span>
              <el-select v-model="form.yearEnd" style="width:150px">
                <el-option v-for="y in H.yearRange" :key="y" :label="y + ' 年'" :value="y" />
              </el-select>
            </el-form-item>
            <el-form-item label="报表文件" required>
              <el-upload drag multiple :auto-upload="false" :on-change="onFileChange" :on-remove="onFileRemove"
                         accept=".xls,.xlsx,.csv,.txt">
                <el-icon class="el-icon--upload"><upload-filled /></el-icon>
                <div class="el-upload__text">拖拽报表文件到此处，或 <em>点击选择</em>（可多选）</div>
                <template #tip>
                  <div class="hint">支持 .xlsx / .xls（真实 Excel）与制表符文本；单个文件含多个年度会自动拆分入库。</div>
                </template>
              </el-upload>
            </el-form-item>
            <el-button type="primary" @click="doImport" :loading="importing">开始导入</el-button>
          </el-form>
        </div>

        <div class="card" v-if="result">
          <h3>导入结果</h3>
          <el-alert :title="'批次 ' + result.batchNo + ' · 状态 ' + result.status + ' · 报告期 ' + result.totalPeriods + ' 个 · 入库科目 ' + result.successRows + ' 条'"
                    :type="result.status==='SUCCESS' ? 'success' : (result.status==='FAILED' ? 'error' : 'warning')"
                    :closable="false" show-icon style="margin-bottom:14px" />
          <el-table :data="result.files" size="small">
            <el-table-column prop="fileName" label="文件" />
            <el-table-column label="报表类型" width="110">
              <template #default="{row}">{{ H.statementName(row.statementType) }}</template>
            </el-table-column>
            <el-table-column prop="periods" label="报告期数" width="100" />
            <el-table-column prop="successRows" label="入库科目" width="100" />
            <el-table-column label="结果" width="90">
              <template #default="{row}">
                <el-tag :type="row.success?'success':'danger'" size="small">{{ row.success?'成功':'失败' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="message" label="说明" show-overflow-tooltip />
          </el-table>
        </div>
      </div>`,
    setup() {
      const form = reactive({ companyId: null, yearStart: 2019, yearEnd: 2027 });
      const files = ref([]);
      const importing = ref(false);
      const result = ref(null);

      function syncFiles(fileList) {
        files.value = fileList.map((f) => f.raw).filter(Boolean);
      }
      function onFileChange(file, fileList) { syncFiles(fileList); }
      function onFileRemove(file, fileList) { syncFiles(fileList); }

      async function doImport() {
        if (!form.companyId) return ElMessage.warning('请选择公司');
        if (!files.value.length) return ElMessage.warning('请选择至少一个报表文件');
        if (form.yearStart && form.yearEnd && form.yearStart > form.yearEnd) {
          return ElMessage.warning('起始年度不能大于结束年度');
        }
        importing.value = true;
        result.value = null;
        try {
          const fd = new FormData();
          fd.append('companyId', form.companyId);
          if (form.yearStart) fd.append('yearStart', form.yearStart);
          if (form.yearEnd) fd.append('yearEnd', form.yearEnd);
          files.value.forEach((f) => fd.append('files', f));
          const data = await Api.upload('/api/import/batches', fd);
          result.value = data;
          if (data.status === 'FAILED') {
            ElMessage.error('导入失败，请查看下方说明');
          } else {
            ElMessage.success('导入完成，共入库 ' + data.successRows + ' 条科目数据');
          }
          await loadStats();
        } catch (e) {
          ElMessage.error(e.message);
        } finally {
          importing.value = false;
        }
      }

      onMounted(async () => {
        if (!store.companies.length) await loadCompanies();
        if (!form.companyId && store.companies.length) form.companyId = store.companies[0].companyId;
      });

      return { store, H, form, files, importing, result, onFileChange, onFileRemove, doImport };
    },
  };
})();