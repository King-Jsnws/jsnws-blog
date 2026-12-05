<template>
  <div class="admin-card">
    <div class="admin-page-head">
      <h2>赞助记录</h2>
      <p>登记收到的赞助，前台赞助页按时间倒序展示。</p>
    </div>

    <!-- 收款码设置并入本页：仅站长可见，沿用原「网站设置 - 打赏」的角色权限 -->
    <div class="sponsor-tabs" v-if="isSiteOwner">
      <button type="button"
              class="sponsor-tab"
              :class="{ active: activeTab === 'records' }"
              @click="activeTab = 'records'">打赏记录</button>
      <button type="button"
              class="sponsor-tab"
              :class="{ active: activeTab === 'config' }"
              @click="activeTab = 'config'">收款码设置</button>
    </div>

    <div v-show="activeTab === 'records'">
    <div class="handle-box">
      <el-input v-model="searchKey" placeholder="赞助人/备注" class="handle-input mrb10" clearable
                @keyup.enter="searchRecords()"></el-input>
      <el-button type="primary" icon="Search" @click="searchRecords()">搜索</el-button>
      <el-button type="primary" @click="openAdd()">新增记录</el-button>
    </div>

    <el-table :data="recordList" border class="table" header-cell-class-name="table-header">
      <el-table-column prop="id" label="ID" width="55" align="center"></el-table-column>
      <el-table-column label="赞助人" min-width="150" align="center">
        <template #default="scope">
          <div class="sponsor-user">
            <el-avatar :size="30" :src="scope.row.avatar">
              {{ scope.row.name ? scope.row.name.charAt(0) : "赏" }}
            </el-avatar>
            <span>{{ scope.row.name }}</span>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="金额" width="110" align="center">
        <template #default="scope">
          <span class="amount-text">￥{{ scope.row.amount }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="remark" label="备注" min-width="220" align="center">
        <template #default="scope">
          <span v-if="scope.row.remark" class="remark-text" :title="scope.row.remark">
            {{ scope.row.remark }}
          </span>
          <span v-else class="empty-text">—</span>
        </template>
      </el-table-column>
      <el-table-column label="赞助时间" width="165" align="center">
        <template #default="scope">
          <span class="time-text">{{ formatTime(scope.row.createTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="150" align="center">
        <template #default="scope">
          <el-button type="text" icon="Edit" @click="openEdit(scope.row)">编辑</el-button>
          <el-button type="text" icon="Delete" style="color: var(--orangeRed)"
                     @click="removeRecord(scope.row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pagination" v-if="pagination.total > 0">
      <el-pagination background
                     layout="total, prev, pager, next"
                     :current-page="pagination.current"
                     :page-size="pagination.size"
                     :total="pagination.total"
                     @current-change="pageRecords"></el-pagination>
    </div>
    </div>

    <!-- 收款码设置：字段与保存逻辑与原「网站设置 - 打赏」一致 -->
    <div v-if="isSiteOwner" v-show="activeTab === 'config'" class="reward-config">
      <div class="reward-config-head">
        <h3>收款码设置</h3>
        <p>站点打赏入口使用的收款码，支持微信与支付宝。</p>
      </div>

      <el-form label-position="top" class="sponsor-form">
        <div class="form-grid">
          <el-form-item label="微信收款码">
            <div class="media-row">
              <el-input v-model="wechatReward" placeholder="微信收款码图片地址，留空则不显示"></el-input>
              <el-image v-if="wechatReward" lazy class="media-thumb"
                        :preview-src-list="[wechatReward]"
                        :src="wechatReward"
                        fit="cover"></el-image>
            </div>
          </el-form-item>

          <el-form-item label="支付宝收款码">
            <div class="media-row">
              <el-input v-model="alipay" placeholder="支付宝收款码图片地址，留空则不显示"></el-input>
              <el-image v-if="alipay" lazy class="media-thumb"
                        :preview-src-list="[alipay]"
                        :src="alipay"
                        fit="cover"></el-image>
            </div>
          </el-form-item>
        </div>
      </el-form>

      <div class="reward-actions">
        <el-button type="primary" :loading="rewardSaving" @click="saveReward()">保存打赏信息</el-button>
      </div>
    </div>

    <el-dialog class="admin-dialog"
               :title="form.id ? '编辑赞助记录' : '新增赞助记录'"
               v-model="dialogVisible"
               width="560px"
               :before-close="handleClose"
               destroy-on-close>
      <el-form :model="form" label-position="top" class="sponsor-form">
        <div class="form-grid">
          <el-form-item label="赞助人">
            <el-input maxlength="50" v-model="form.name" placeholder="昵称或称呼"></el-input>
          </el-form-item>
          <el-form-item label="金额（元）">
            <el-input-number v-model="form.amount" :min="0" :precision="2" :step="1"
                             controls-position="right" style="width: 100%"></el-input-number>
          </el-form-item>
        </div>
        <el-form-item label="头像链接">
          <div class="avatar-row">
            <el-input maxlength="500" v-model="form.avatar" placeholder="头像图片地址，可留空"></el-input>
            <el-avatar :size="38" :src="form.avatar">
              {{ form.name ? form.name.charAt(0) : "赏" }}
            </el-avatar>
          </div>
        </el-form-item>
        <el-form-item label="备注">
          <el-input maxlength="255" v-model="form.remark" type="textarea" :rows="2"
                    placeholder="例如：赞助服务器费用 / 留言，可留空"></el-input>
        </el-form-item>
        <el-form-item label="赞助时间">
          <el-date-picker v-model="form.createTime" type="datetime" placeholder="选择赞助时间"
                          value-format="YYYY-MM-DD HH:mm:ss" style="width: 100%"></el-date-picker>
        </el-form-item>
      </el-form>

      <template #footer>
        <span class="dialog-footer">
          <el-button @click="handleClose()">取 消</el-button>
          <el-button type="primary" @click="saveRecord()">确 定</el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script>
  export default {
    name: "SponsorListView",
    data() {
      return {
        recordList: [],
        searchKey: "",
        pagination: {
          current: 1,
          size: 10,
          total: 0
        },
        dialogVisible: false,
        form: this.emptyForm(),
        // 收款码设置（原「网站设置 - 打赏」）
        activeTab: "records",
        webInfoId: 1,
        wechatReward: "",
        alipay: "",
        rewardSaving: false
      }
    },
    computed: {
      // 与「网站设置」同权限：站长（isBoss）或固定 id=1 且 user_type=1
      isSiteOwner() {
        const admin = this.$store.state.currentAdmin || {};
        if (admin.isBoss === true) {
          return true;
        }
        const bossId = this.$constant && Number(this.$constant.userId);
        return Number(admin.id) === bossId && Number(admin.userType) === 1;
      }
    },
    created() {
      this.getRecords();
      if (this.isSiteOwner) {
        this.getRewardConfig();
      }
    },
    methods: {
      emptyForm() {
        return {
          id: null,
          name: "",
          avatar: "",
          amount: 0,
          remark: "",
          createTime: this.now()
        }
      },
      now() {
        let date = new Date();
        const pad = (num) => (num < 10 ? "0" + num : num);
        return date.getFullYear() + "-" + pad(date.getMonth() + 1) + "-" + pad(date.getDate()) + " " +
          pad(date.getHours()) + ":" + pad(date.getMinutes()) + ":" + pad(date.getSeconds());
      },
      formatTime(time) {
        if (!time) {
          return "—";
        }
        let date = new Date(String(time).replace(/-/g, "/"));
        if (isNaN(date.getTime())) {
          return time;
        }
        const pad = (num) => (num < 10 ? "0" + num : num);
        return date.getFullYear() + "-" + pad(date.getMonth() + 1) + "-" + pad(date.getDate()) + " " +
          pad(date.getHours()) + ":" + pad(date.getMinutes());
      },
      getRecords() {
        let params = {
          current: this.pagination.current,
          size: this.pagination.size,
          searchKey: this.searchKey
        };
        this.$http.post(this.$constant.baseURL + "/admin/sponsor/list", params, true)
          .then((res) => {
            if (this.$common.isEmpty(res.data)) {
              this.recordList = [];
              this.pagination.total = 0;
              return;
            }
            this.recordList = res.data.records || [];
            this.pagination.total = res.data.total || 0;
          })
          .catch((error) => {
            this.$message({
              message: error.message,
              type: "error"
            });
          });
      },
      searchRecords() {
        this.pagination.current = 1;
        this.getRecords();
      },
      pageRecords(current) {
        this.pagination.current = current;
        this.getRecords();
      },
      openAdd() {
        this.form = this.emptyForm();
        this.dialogVisible = true;
      },
      openEdit(record) {
        this.form = Object.assign(this.emptyForm(), record);
        this.dialogVisible = true;
      },
      saveRecord() {
        if (this.$common.isEmpty(this.form.name)) {
          this.$message({
            message: "请填写赞助人！",
            type: "warning"
          });
          return;
        }
        if (this.form.amount === null || this.form.amount === undefined || this.form.amount < 0) {
          this.$message({
            message: "请填写正确的赞助金额！",
            type: "warning"
          });
          return;
        }
        let data = Object.assign({}, this.form);
        let url = data.id ? "/admin/sponsor/update" : "/admin/sponsor/save";
        this.$http.post(this.$constant.baseURL + url, data, true)
          .then(() => {
            this.handleClose();
            this.getRecords();
            this.$message({
              message: "保存成功！",
              type: "success"
            });
          })
          .catch((error) => {
            this.$message({
              message: error.message,
              type: "error"
            });
          });
      },
      removeRecord(record) {
        this.$confirm('确认删除「' + record.name + '」的赞助记录？', '提示', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'success',
          center: true
        }).then(() => {
          this.$http.get(this.$constant.baseURL + "/admin/sponsor/delete", {id: record.id}, true)
            .then(() => {
              this.getRecords();
              this.$message({
                message: "删除成功！",
                type: "success"
              });
            })
            .catch((error) => {
              this.$message({
                message: error.message,
                type: "error"
              });
            });
        }).catch(() => {
          this.$message({
            type: 'success',
            message: '已取消删除!'
          });
        });
      },
      getRewardConfig() {
        this.$http.get(this.$constant.baseURL + "/admin/webInfo/getAdminWebInfo", {}, true)
          .then((res) => {
            if (!this.$common.isEmpty(res.data)) {
              this.webInfoId = res.data.id || 1;
              this.wechatReward = res.data.wechatReward || "";
              this.alipay = res.data.alipay || "";
            }
          })
          .catch((error) => {
            this.$message({
              message: error.message,
              type: "error"
            });
          });
      },
      saveReward() {
        this.$confirm('确认保存？', '提示', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'success',
          center: true
        }).then(() => {
          this.rewardSaving = true;
          this.$http.post(this.$constant.baseURL + "/webInfo/updateWebInfo", {
            id: this.webInfoId,
            wechatReward: this.wechatReward,
            alipay: this.alipay
          }, true)
            .then(() => {
              this.rewardSaving = false;
              this.getRewardConfig();
              this.$message({
                message: "保存成功！",
                type: "success"
              });
            })
            .catch((error) => {
              this.rewardSaving = false;
              this.$message({
                message: error.message,
                type: "error"
              });
            });
        }).catch(() => {
          this.$message({
            type: 'success',
            message: '已取消保存!'
          });
        });
      },
      handleClose() {
        this.dialogVisible = false;
        this.form = this.emptyForm();
      }
    }
  }
</script>

<style scoped>
  .sponsor-tabs {
    display: flex;
    gap: 8px;
    margin-bottom: 18px;
    padding-bottom: 14px;
    border-bottom: 1px solid var(--admin-border);
  }

  .sponsor-tab {
    padding: 7px 16px;
    border: 1px solid var(--admin-border);
    border-radius: 8px;
    background: transparent;
    color: var(--admin-text-secondary);
    font-size: 13px;
    cursor: pointer;
    transition: color 0.2s ease, border-color 0.2s ease, background-color 0.2s ease;
  }

  .sponsor-tab:hover {
    color: var(--admin-text);
    border-color: var(--admin-accent, var(--orangeRed));
  }

  .sponsor-tab.active {
    color: var(--orangeRed);
    border-color: var(--orangeRed);
    background: rgba(255, 90, 60, 0.08);
  }

  .reward-config {
    max-width: 880px;
  }

  .reward-config-head {
    margin-bottom: 18px;
  }

  .reward-config-head h3 {
    margin: 0 0 6px;
    font-size: 16px;
    font-weight: 600;
    color: var(--admin-text);
  }

  .reward-config-head p {
    margin: 0;
    font-size: 13px;
    color: var(--admin-text-secondary);
  }

  .media-row {
    display: flex;
    align-items: center;
    gap: 10px;
    width: 100%;
  }

  .media-row .el-input {
    flex: 1;
  }

  .media-thumb {
    flex-shrink: 0;
    width: 56px;
    height: 56px;
    border-radius: 10px;
    border: 1px solid var(--admin-border);
    background: var(--admin-subtle);
  }

  .reward-actions {
    display: flex;
    justify-content: flex-end;
    margin-top: 6px;
  }

  .sponsor-user {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
  }

  .amount-text {
    font-weight: 600;
    color: var(--orangeRed);
  }

  .remark-text {
    display: inline-block;
    max-width: 100%;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
    font-size: 13px;
    color: var(--admin-text-secondary);
  }

  .empty-text,
  .time-text {
    font-size: 13px;
    color: var(--admin-text-secondary);
  }

  .form-grid {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 0 18px;
  }

  .avatar-row {
    display: flex;
    align-items: center;
    gap: 10px;
    width: 100%;
  }

  .sponsor-form :deep(.el-form-item__label) {
    padding-bottom: 6px;
    font-size: 13px;
    font-weight: 500;
    color: var(--admin-text-soft);
  }

  .handle-input {
    width: 160px;
    display: inline-block;
  }

  .mrb10 {
    margin-right: 10px;
    margin-bottom: 10px;
  }

  @media (max-width: 640px) {
    .form-grid {
      grid-template-columns: 1fr;
    }
  }
</style>
