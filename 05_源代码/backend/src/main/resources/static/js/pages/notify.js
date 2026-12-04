/**
 * 页面模块：消息通知（一期占位）
 */
(function () {
  window.PageNotify = {
    template: `
      <div>
        <div class="page-title">消息通知中心</div>
        <div class="card">
          <el-empty description="暂无消息（一期消息通知功能待二期实现）" :image-size="120" />
        </div>
      </div>`,
    setup() {
      return {};
    },
  };
})();