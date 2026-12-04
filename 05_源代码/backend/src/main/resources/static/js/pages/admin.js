/**
 * 页面模块：系统管理（管理员）
 * 职责：展示所有注册用户的角色信息（一期只读，二期开放编辑）
 */
(function () {
  const { ref, onMounted } = Vue;
  const { Api, H, ElMessage } = window.App;

  window.PageAdmin = {
    template: `
      <div>
        <div class="page-title">系统管理</div>
        <div class="card">
          <h3>用户角色列表（一期仅展示，不可编辑）</h3>
          <el-table :data="users" size="small" v-loading="loading">
            <el-table-column prop="username" label="账号" width="160" />
            <el-table-column prop="realName" label="姓名" width="140" />
            <el-table-column label="角色" width="140">
              <template #default="{row}">
                <el-tag size="small" :type="H.roleTagType(row.roleCode)">{{ H.roleMap[row.roleCode] || row.roleCode }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="100">
              <template #default="{row}">
                <el-tag :type="row.status===1?'success':'info'" size="small">{{ row.status===1?'正常':'停用' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="createdAt" label="创建时间" />
          </el-table>
        </div>
      </div>`,
    setup() {
      const users = ref([]);
      const loading = ref(false);

      onMounted(async () => {
        loading.value = true;
        try {
          users.value = (await Api.get('/api/users')) || [];
        } catch (e) {
          ElMessage.error(e.message);
        } finally {
          loading.value = false;
        }
      });

      return { H, users, loading };
    },
  };
})();