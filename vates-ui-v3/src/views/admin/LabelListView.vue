<template>
  <div class="admin-card">
    <div class="admin-page-head">
      <h2>标签管理</h2>
      <p>查看各分类下的标签，并可为已有分类新增标签。</p>
    </div>
    <div class="handle-box">
      <el-select v-model="filterSortId"
                 placeholder="按分类筛选"
                 clearable
                 style="width: 160px"
                 class="mrb10">
        <el-option
          v-for="item in sorts"
          :key="item.id"
          :label="item.sortName"
          :value="item.id">
        </el-option>
      </el-select>
      <el-button type="primary" @click="openDialog()">新增标签</el-button>
      <el-button @click="loadData()">刷新</el-button>
    </div>
    <el-table v-loading="loading"
              :data="filteredLabels"
              border
              class="table"
              header-cell-class-name="table-header">
      <el-table-column prop="id" label="ID" width="70" align="center"></el-table-column>
      <el-table-column label="所属分类" align="center">
        <template #default="scope">{{ sortName(scope.row.sortId) }}</template>
      </el-table-column>
      <el-table-column prop="labelName" label="标签名称" align="center"></el-table-column>
      <el-table-column prop="slug" label="地址 slug" align="center"></el-table-column>
      <el-table-column label="标签描述" align="center">
        <template #default="scope">{{ scope.row.labelDescription || '—' }}</template>
      </el-table-column>
      <el-table-column prop="countOfLabel" label="文章总数" align="center"></el-table-column>
    </el-table>

    <el-dialog class="admin-dialog"
               title="新增标签"
               v-model="dialog"
               width="30%"
               :append-to-body="true"
               destroy-on-close
               center>
      <div class="my-dialog">
        <div>
          <el-select v-model="form.sortId" placeholder="请选择分类" style="width: 100%">
            <el-option
              v-for="item in sorts"
              :key="item.id"
              :label="item.sortName"
              :value="item.id">
            </el-option>
          </el-select>
        </div>
        <el-input maxlength="20"
                  show-word-limit
                  placeholder="请输入标签名称"
                  v-model="form.labelName">
          <template #prepend>标签名称</template>
        </el-input>
        <el-input maxlength="120"
                  placeholder="留空按名称自动生成，例如 deployment-ops"
                  v-model="form.slug">
          <template #prepend>地址 slug</template>
        </el-input>
        <el-input maxlength="60"
                  placeholder="请输入标签描述（可留空）"
                  v-model="form.labelDescription">
          <template #prepend>标签描述</template>
        </el-input>
      </div>

      <template #footer>
        <span class="dialog-footer">
          <el-button @click="dialog = false">取 消</el-button>
          <el-button type="primary" :loading="saving" @click="saveLabel()">确 定</el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script>
  export default {
    name: "LabelListView",
    data() {
      return {
        loading: false,
        saving: false,
        dialog: false,
        filterSortId: null,
        sorts: [],
        labels: [],
        form: {
          sortId: null,
          labelName: "",
          slug: "",
          labelDescription: ""
        }
      }
    },

    computed: {
      filteredLabels() {
        if (this.$common.isEmpty(this.filterSortId)) {
          return this.labels;
        }
        return this.labels.filter(label => label.sortId === this.filterSortId);
      }
    },

    created() {
      this.loadData();
    },

    methods: {
      loadData() {
        this.loading = true;
        this.$http.get(this.$constant.baseURL + "/webInfo/listSortAndLabel")
          .then((res) => {
            if (!this.$common.isEmpty(res.data)) {
              this.sorts = res.data.sorts || [];
              this.labels = res.data.labels || [];
            }
          })
          .catch((error) => {
            this.$message({
              message: error.message,
              type: "error"
            });
          })
          .finally(() => {
            this.loading = false;
          });
      },
      sortName(sortId) {
        const sort = this.sorts.find(item => item.id === sortId);
        return sort ? sort.sortName : "未分类";
      },
      openDialog() {
        this.form = {
          sortId: this.$common.isEmpty(this.filterSortId) ? null : this.filterSortId,
          labelName: "",
          slug: "",
          labelDescription: ""
        };
        this.dialog = true;
      },
      saveLabel() {
        if (this.$common.isEmpty(this.form.sortId)) {
          this.$message({
            message: "请选择分类！",
            type: "error"
          });
          return;
        }
        if (this.$common.isEmpty(this.form.labelName) ||
          String(this.form.labelName).trim().length === 0) {
          this.$message({
            message: "请输入标签名称！",
            type: "error"
          });
          return;
        }
        this.saving = true;
        this.$http.post(this.$constant.baseURL + "/webInfo/saveLabel", {
          sortId: this.form.sortId,
          labelName: String(this.form.labelName).trim(),
          slug: String(this.form.slug || "").trim(),
          labelDescription: this.form.labelDescription || ""
        }, true)
          .then(() => {
            this.$message({
              message: "标签创建成功！",
              type: "success"
            });
            this.dialog = false;
            this.loadData();
          })
          .catch((error) => {
            this.$message({
              message: error.message,
              type: "error"
            });
          })
          .finally(() => {
            this.saving = false;
          });
      }
    }
  }
</script>

<style scoped>
  .my-dialog > div {
    margin: 12px;
  }
</style>
