<template>
  <div>
    <div class="admin-card">
      <admin-page-head title="分类管理" desc="维护文章分类与标签，优先级数字越小越靠前。">
        <template #meta>
          <span class="admin-pill is-muted">分类 {{ sortInfo.length }}</span>
          <span class="admin-pill is-muted">标签 {{ labels.length }}</span>
        </template>
        <template #actions>
          <el-button v-if="activeTab === 'categories' && canManageSorts"
                     type="primary" icon="Plus" @click="openSortDialog()">新增分类</el-button>
          <el-button v-if="activeTab === 'labels'"
                     type="primary" icon="Plus" @click="openLabelDialog()">新增标签</el-button>
          <el-button v-if="activeTab === 'labels'" icon="Refresh" @click="refreshLabels()">刷新</el-button>
        </template>
      </admin-page-head>

      <div class="admin-tabbar" role="tablist" aria-label="分类与标签">
        <button v-if="canManageSorts"
                type="button"
                class="admin-tab"
                :class="{ 'is-active': activeTab === 'categories' }"
                role="tab"
                :aria-selected="activeTab === 'categories'"
                @click="switchTab('categories')">
          <el-icon>
            <component :is="'Collection'"/>
          </el-icon>
          <span>分类</span>
        </button>
        <button type="button"
                class="admin-tab"
                :class="{ 'is-active': activeTab === 'labels' }"
                role="tab"
                :aria-selected="activeTab === 'labels'"
                @click="switchTab('labels')">
          <el-icon>
            <component :is="'PriceTag'"/>
          </el-icon>
          <span>标签</span>
        </button>
      </div>

      <!-- 分类 -->
      <div v-show="activeTab === 'categories'" class="tab-panel" role="tabpanel">
        <div class="table-scroll">
          <el-table :data="sortInfo" border class="table" header-cell-class-name="table-header">
            <el-table-column prop="id" label="ID" width="55" align="center"></el-table-column>
            <el-table-column prop="sortName" label="分类名称" align="center"></el-table-column>
            <el-table-column prop="slug" label="地址 slug" align="center"></el-table-column>
            <el-table-column prop="sortDescription" label="分类描述" align="center"></el-table-column>
            <el-table-column label="分类类型" align="center">
              <template #default="scope">
                <span v-if="scope.row.sortType === 0">导航栏分类</span>
                <span v-else-if="scope.row.sortType === 1">普通分类</span>
              </template>
            </el-table-column>
            <el-table-column prop="priority" label="分类优先级" align="center"></el-table-column>
            <el-table-column prop="countOfSort" label="文章总数" align="center"></el-table-column>
            <el-table-column label="操作" width="380" align="center">
              <template #default="scope">
                <el-button type="text" @click="editSort(scope.row)">
                  <el-icon><Edit /></el-icon>
                  编辑分类
                </el-button>
                <el-button type="text" @click="sayLabel(scope.row)">
                  <el-icon><Edit /></el-icon>
                  查看标签
                </el-button>
                <el-button type="text" @click="insertLabel(scope.row)">
                  <el-icon><Edit /></el-icon>
                  新增标签
                </el-button>
                <el-button type="text" style="color: var(--admin-danger)"
                           @click="deleteHandle(scope.row.id, 1)">
                  <el-icon><Delete /></el-icon>
                  删除
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </div>

      <!-- 标签 -->
      <div v-show="activeTab === 'labels'" class="tab-panel" role="tabpanel">
        <div class="handle-box">
          <el-select v-model="filterSortId"
                     placeholder="按分类筛选"
                     clearable
                     style="width: 200px">
            <el-option
              v-for="item in dialogSorts"
              :key="item.id"
              :label="item.sortName"
              :value="item.id">
            </el-option>
          </el-select>
          <span class="admin-hint" style="margin: 0">共 {{ filteredLabels.length }} 个标签</span>
        </div>
        <div class="table-scroll">
          <el-table v-loading="labelLoading"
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
            <el-table-column label="操作" width="220" align="center">
              <template #default="scope">
                <el-button type="text" @click="editLabel(scope.row)">
                  <el-icon><Edit /></el-icon>
                  编辑标签
                </el-button>
                <el-button type="text" style="color: var(--admin-danger)"
                           @click="deleteHandle(scope.row.id, 2)">
                  <el-icon><Delete /></el-icon>
                  删除
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </div>
    </div>

    <div v-if="activeTab === 'categories' && !$common.isEmpty(sort)" class="admin-card">
      <admin-page-head :title="'标签列表 · ' + sort.sortName"
                       desc="该分类下的全部标签，可直接编辑或删除。">
        <template #meta>
          <span class="admin-pill is-muted">共 {{ (sort.labels || []).length }} 个标签</span>
        </template>
      </admin-page-head>
      <div class="table-scroll">
        <el-table :data="sort.labels" border class="table"
                  header-cell-class-name="table-header">
          <el-table-column prop="id" label="ID" width="55" align="center"></el-table-column>
          <el-table-column label="分类名称" align="center">
            <span>{{sort.sortName}}</span>
          </el-table-column>
          <el-table-column prop="labelName" label="标签名称" align="center"></el-table-column>
          <el-table-column prop="slug" label="地址 slug" align="center"></el-table-column>
          <el-table-column prop="labelDescription" label="标签描述" align="center"></el-table-column>
          <el-table-column prop="countOfLabel" label="文章总数" align="center"></el-table-column>
          <el-table-column label="操作" width="320" align="center">
            <template #default="scope">
              <el-button type="text" @click="editLabel(scope.row)">
                <el-icon><Edit /></el-icon>
                编辑标签
              </el-button>
              <el-button type="text" style="color: var(--admin-danger)"
                         @click="deleteHandle(scope.row.id, 2)">
                <el-icon><Delete /></el-icon>
                删除
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </div>

    <el-dialog class="admin-dialog"
               :title="sortForHttp.id ? '编辑分类' : '新增分类'"
               v-model="sortDialog"
               width="480px"
               :before-close="handleClose"
               :append-to-body="true"
               destroy-on-close>
      <el-form label-position="top" class="my-dialog" @submit.prevent>
        <el-form-item label="分类类型">
          <el-radio-group v-model="sortForHttp.sortType">
            <el-radio-button :label="0">导航栏分类</el-radio-button>
            <el-radio-button :label="1">普通分类</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="分类名称">
          <el-input placeholder="请输入分类名称" v-model="sortForHttp.sortName"></el-input>
        </el-form-item>
        <el-form-item label="地址 slug">
          <el-input placeholder="留空按名称自动生成，例如 tech-tutorials" v-model="sortForHttp.slug"></el-input>
        </el-form-item>
        <el-form-item label="分类描述">
          <el-input placeholder="请输入分类描述" v-model="sortForHttp.sortDescription"></el-input>
        </el-form-item>
        <el-form-item label="分类优先级">
          <el-input type="number" placeholder="请输入整数，数字小的在前面"
                    v-model="sortForHttp.priority"></el-input>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="handleClose()">取消</el-button>
        <el-button type="primary" @click="saveSortEdit()">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog class="admin-dialog"
               :title="labelForHttp.id ? '编辑标签' : '新增标签'"
               v-model="labelDialog"
               width="480px"
               :before-close="handleClose"
               :append-to-body="true"
               destroy-on-close>
      <el-form label-position="top" class="my-dialog" @submit.prevent>
        <el-form-item v-if="!labelForHttp.id" label="所属分类">
          <el-select v-model="labelForHttp.sortId" placeholder="请选择分类" style="width: 100%">
            <el-option
              v-for="item in dialogSorts"
              :key="item.id"
              :label="item.sortName"
              :value="item.id">
            </el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="标签名称">
          <el-input placeholder="请输入标签名称" v-model="labelForHttp.labelName"></el-input>
        </el-form-item>
        <el-form-item label="地址 slug">
          <el-input placeholder="留空按名称自动生成，例如 deployment-ops" v-model="labelForHttp.slug"></el-input>
        </el-form-item>
        <el-form-item label="标签描述">
          <el-input placeholder="请输入标签描述" v-model="labelForHttp.labelDescription"></el-input>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="handleClose()">取消</el-button>
        <el-button type="primary" @click="saveLabelEdit()">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script>
  function defaultLabelForm() {
    return {
      id: null,
      sortId: null,
      labelName: "",
      slug: "",
      labelDescription: ""
    };
  }

  function defaultSortForm() {
    return {
      id: null,
      sortName: "",
      slug: "",
      sortDescription: "",
      sortType: null,
      priority: null
    };
  }

  export default {
    name: "SortListView",
    data() {
      return {
        activeTab: "categories",
        loaded: {
          categories: false,
          labels: false
        },
        sortDialog: false,
        labelDialog: false,
        labelLoading: false,
        sortInfo: [],
        sort: {},
        labelSorts: [],
        labels: [],
        filterSortId: null,
        sortForHttp: defaultSortForm(),
        labelForHttp: defaultLabelForm()
      }
    },

    computed: {
      // 分类维护仅主理人与 AI 站长可用；标签维护保留原标签管理页的角色范围
      roleLevel() {
        const admin = this.$store.state.currentAdmin || {};
        if (admin.isBoss) {
          return 1;
        }
        const bossId = this.$constant && Number(this.$constant.userId);
        if (Number(admin.id) === bossId && Number(admin.userType) === 1) {
          return 1;
        }
        const type = Number(admin.userType);
        if (type === 5) {
          return 5;
        }
        if (type === 1) {
          return 2;
        }
        return type >= 2 && type <= 4 ? type : 4;
      },

      canManageSorts() {
        return this.roleLevel === 1 || this.roleLevel === 5;
      },

      filteredLabels() {
        if (this.$common.isEmpty(this.filterSortId)) {
          return this.labels;
        }
        return this.labels.filter(label => label.sortId === this.filterSortId);
      },

      dialogSorts() {
        return this.sortInfo.length > 0 ? this.sortInfo : this.labelSorts;
      }
    },

    watch: {
      "$route.query.tab"(value) {
        const tab = this.normalizeTab(value);
        if (tab !== this.activeTab) {
          this.activeTab = tab;
          this.loadTab(tab);
        }
      }
    },

    created() {
      this.activeTab = this.normalizeTab(this.$route.query.tab);
      this.loadTab(this.activeTab);
    },

    methods: {
      normalizeTab(value) {
        const tab = Array.isArray(value) ? value[0] : value;
        if (tab === "labels") {
          return "labels";
        }
        if (tab === "categories" && this.canManageSorts) {
          return "categories";
        }
        return this.canManageSorts ? "categories" : "labels";
      },

      switchTab(tab) {
        if (tab === this.activeTab || (tab === "categories" && !this.canManageSorts)) {
          return;
        }
        this.activeTab = tab;
        this.loadTab(tab);
        if (this.$route.query.tab !== tab) {
          // 同页只改 query，不重新挂载页面
          this.$router.replace({ query: { ...this.$route.query, tab: tab } });
        }
      },

      loadTab(tab) {
        if (this.loaded[tab]) {
          return;
        }
        if (tab === "categories") {
          this.getSortInfo();
        } else {
          this.getLabels();
        }
      },

      // ---------------- 分类 ----------------
      openSortDialog() {
        this.sortForHttp = defaultSortForm();
        this.sortDialog = true;
      },
      getSortInfo() {
        this.$http.get("/webInfo/getSortInfo")
          .then((res) => {
            if (!this.$common.isEmpty(res.data)) {
              this.sortInfo = res.data;
              this.loaded.categories = true;
            }
          })
          .catch((error) => {
            this.$message({
              message: error.message,
              type: "error"
            });
          });
      },
      editSort(sort) {
        this.sortDialog = true;
        this.sortForHttp.id = sort.id;
        this.sortForHttp.sortName = sort.sortName;
        this.sortForHttp.slug = sort.slug || "";
        this.sortForHttp.sortDescription = sort.sortDescription;
        this.sortForHttp.sortType = sort.sortType;
        this.sortForHttp.priority = sort.priority;
      },
      saveSortEdit() {
        if (this.$common.isEmpty(this.sortForHttp.sortType) ||
          this.$common.isEmpty(this.sortForHttp.priority) ||
          this.$common.isEmpty(this.sortForHttp.sortName) ||
          this.$common.isEmpty(this.sortForHttp.sortDescription)) {
          this.$message({
            message: "请完善所有分类信息！",
            type: "error"
          });
          return;
        }

        let url;
        if (this.$common.isEmpty(this.sortForHttp.id)) {
          url = "/webInfo/saveSort";
        } else {
          url = "/webInfo/updateSort";
        }
        this.$http.post(url, this.sortForHttp, true)
          .then(() => {
            this.$message({
              message: "保存成功！",
              type: "success"
            });
            this.getSortInfo();
            this.loaded.labels = false;
            this.handleClose();
          })
          .catch((error) => {
            this.$message({
              message: error.message,
              type: "error"
            });
          });
      },
      sayLabel(sort) {
        this.sort = sort;
      },

      // ---------------- 标签 ----------------
      getLabels() {
        if (this.labelLoading) {
          return;
        }
        this.labelLoading = true;
        this.$http.get("/webInfo/listSortAndLabel")
          .then((res) => {
            if (!this.$common.isEmpty(res.data)) {
              this.labelSorts = res.data.sorts || [];
              this.labels = res.data.labels || [];
              this.loaded.labels = true;
            }
          })
          .catch((error) => {
            this.$message({
              message: error.message,
              type: "error"
            });
          })
          .finally(() => {
            this.labelLoading = false;
          });
      },
      refreshLabels() {
        this.getLabels();
      },
      sortName(sortId) {
        const all = this.sortInfo.concat(this.labelSorts);
        const sort = all.find(item => item.id === sortId);
        return sort ? sort.sortName : "未分类";
      },
      openLabelDialog() {
        this.labelForHttp = defaultLabelForm();
        this.labelForHttp.sortId = this.$common.isEmpty(this.filterSortId) ? null : this.filterSortId;
        this.labelDialog = true;
      },
      insertLabel(sort) {
        this.labelForHttp = defaultLabelForm();
        this.labelForHttp.sortId = sort.id;
        this.labelDialog = true;
      },
      editLabel(label) {
        this.labelDialog = true;
        this.labelForHttp.id = label.id;
        this.labelForHttp.sortId = label.sortId;
        this.labelForHttp.labelName = label.labelName;
        this.labelForHttp.slug = label.slug || "";
        this.labelForHttp.labelDescription = label.labelDescription;
      },
      saveLabelEdit() {
        if (this.$common.isEmpty(this.labelForHttp.sortId)) {
          this.$message({
            message: "请选择分类！",
            type: "error"
          });
          return;
        }
        if (this.$common.isEmpty(this.labelForHttp.labelName)) {
          this.$message({
            message: "请输入标签名称！",
            type: "error"
          });
          return;
        }

        let url;
        if (this.$common.isEmpty(this.labelForHttp.id)) {
          url = "/webInfo/saveLabel";
        } else {
          url = "/webInfo/updateLabel";
        }
        this.$http.post(url, this.labelForHttp, true)
          .then(() => {
            this.$message({
              message: "保存成功！",
              type: "success"
            });
            this.loaded.labels = false;
            this.loaded.categories = false;
            this.handleClose();
            this.sort = {};
            if (this.activeTab === "labels") {
              this.getLabels();
            } else {
              this.getSortInfo();
            }
          })
          .catch((error) => {
            this.$message({
              message: error.message,
              type: "error"
            });
          });
      },

      // ---------------- 删除 ----------------
      deleteHandle(id, flag) {
        let url;
        if (flag === 1) {
          url = "/webInfo/deleteSort";
        } else if (flag === 2) {
          url = "/webInfo/deleteLabel";
        } else {
          return;
        }
        this.$confirm('确认删除？', '提示', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'success',
          center: true
        }).then(() => {
          this.$http.post(url, {id: id}, true, false)
            .then(() => {
              this.$message({
                message: "删除成功！",
                type: "success"
              });
              this.loaded.labels = false;
              this.loaded.categories = false;
              this.sort = {};
              if (this.activeTab === "labels") {
                this.getLabels();
              } else {
                this.getSortInfo();
              }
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

      handleClose() {
        this.labelForHttp = defaultLabelForm();
        this.sortForHttp = defaultSortForm();
        this.sortDialog = false;
        this.labelDialog = false;
      }
    }
  }
</script>

<style scoped>

  .my-dialog > div {
    margin: 12px;
  }

  .my-dialog :deep(input::-webkit-inner-spin-button) {
    appearance: none;
  }
</style>
