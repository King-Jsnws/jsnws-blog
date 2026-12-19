<template>
  <div class="admin-card">
    <div class="admin-page-head">
      <h2>留言墙管理</h2>
      <p>查看前台 /wall 留言墙的留言，可按分类筛选、按昵称或内容搜索并删除单条留言。</p>
    </div>

    <div class="handle-box">
      <el-select v-model="filters.category" placeholder="全部分类" clearable
                 style="width: 160px; margin-right: 10px; margin-bottom: 10px">
        <el-option v-for="item in categoryOptions" :key="item.value"
                   :label="item.label" :value="item.value"></el-option>
      </el-select>
      <el-input v-model="filters.keyword" class="handle-input mrb10" clearable
                placeholder="搜索昵称 / 留言内容" @keyup.enter="searchMessages()"></el-input>
      <el-button type="primary" icon="Search" @click="searchMessages()">搜索</el-button>
      <el-button type="danger" @click="clearFilters()">清除参数</el-button>
    </div>

    <el-table v-loading="loading" :data="messages" border class="table" header-cell-class-name="table-header">
      <el-table-column prop="id" label="ID" width="50" align="center"></el-table-column>
      <el-table-column label="昵称" width="100" align="center">
        <template #default="scope">
          <span class="name-cell" :title="scope.row.nickname">{{ scope.row.nickname || '匿名网友' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="邮箱" width="160" align="center">
        <template #default="scope">
          <span v-if="scope.row.email" class="email-cell" :title="scope.row.email">{{ scope.row.email }}</span>
          <span v-else class="empty-text">—</span>
        </template>
      </el-table-column>
      <el-table-column label="网址" width="150" align="center">
        <template #default="scope">
          <a v-if="scope.row.website" class="email-cell link-cell" :href="scope.row.website"
             :title="scope.row.website" target="_blank" rel="noopener noreferrer">
            {{ scope.row.website }}
          </a>
          <span v-else class="empty-text">—</span>
        </template>
      </el-table-column>
      <el-table-column label="分类" width="115" align="center">
        <template #default="scope">
          <el-tag :type="categoryTagType(scope.row.category)" effect="light" size="small">
            {{ categoryLabel(scope.row.category) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="配色" width="95" align="center">
        <template #default="scope">
          <template v-if="scope.row.color">
            <span class="color-swatch" :style="swatchStyle(scope.row.color)"
                  :title="scope.row.color"></span>
            <span class="color-text">{{ scope.row.color }}</span>
          </template>
          <span v-else class="empty-text">—</span>
        </template>
      </el-table-column>
      <el-table-column prop="message" label="留言内容" min-width="180" align="center">
        <template #default="scope">
          <span class="content-cell" :title="scope.row.message">{{ scope.row.message }}</span>
        </template>
      </el-table-column>
      <el-table-column label="IP地址" width="120" align="center">
        <template #default="scope">
          <span>{{ scope.row.ipAddress || '—' }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="创建时间" width="145" align="center"></el-table-column>
      <el-table-column label="操作" width="85" align="center">
        <template #default="scope">
          <el-button type="text" icon="Delete" style="color: var(--orangeRed)"
                     @click="handleDelete(scope.row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pagination">
      <el-pagination background layout="total, prev, pager, next"
                     :current-page="pagination.current"
                     :page-size="pagination.size"
                     :total="pagination.total"
                     @current-change="handlePageChange">
      </el-pagination>
    </div>
  </div>
</template>

<script>
  // 分类与前台留言墙 /wall 的取值、文案保持一致
  const CATEGORIES = [
    {value: "info", label: "想对我说的话", tag: "primary"},
    {value: "suggest", label: "对我的建议", tag: "success"},
    {value: "bug", label: "反馈Bug", tag: "warning"},
    {value: "features", label: "提个需求", tag: "primary"},
    {value: "other", label: "其他", tag: "info"}
  ];

  // 便签配色与前台一致：五档浅色（淡黄 / 淡粉 / 淡绿 / 淡紫 / 淡蓝）
  const PALETTES = {
    blue1: ["#FEF3C7", "#FDE68A"],
    blue2: ["#FFE4E6", "#FECDD3"],
    blue3: ["#DCFCE7", "#BBF7D0"],
    blue4: ["#EDE9FE", "#DDD6FE"],
    blue5: ["#DBEAFE", "#BFDBFE"]
  };

  export default {
    name: "WallManageView",

    data() {
      return {
        categoryOptions: CATEGORIES,
        filters: {
          category: "",
          keyword: ""
        },
        loading: false,
        messages: [],
        pagination: {
          current: 1,
          size: 10,
          total: 0
        }
      }
    },

    created() {
      this.getMessages();
    },

    methods: {
      getMessages() {
        if (this.loading) {
          return;
        }
        this.loading = true;
        this.$http.post(this.$constant.baseURL + "/admin/treeHole/list", {
          current: this.pagination.current,
          size: this.pagination.size,
          category: this.filters.category,
          keyword: this.filters.keyword
        }, true)
          .then((res) => {
            if (this.$common.isEmpty(res.data)) {
              this.messages = [];
              this.pagination.total = 0;
              return;
            }
            this.messages = res.data.records || [];
            this.pagination.total = res.data.total || 0;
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
      searchMessages() {
        this.pagination.current = 1;
        this.getMessages();
      },
      clearFilters() {
        this.filters = {
          category: "",
          keyword: ""
        };
        this.pagination.current = 1;
        this.getMessages();
      },
      handlePageChange(val) {
        this.pagination.current = val;
        this.getMessages();
      },
      handleDelete(item) {
        this.$confirm('删除后该留言将从留言墙移除，确认删除？', '提示', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'success',
          center: true
        }).then(() => {
          this.$http.get(this.$constant.baseURL + "/admin/treeHole/delete", {id: item.id}, true)
            .then(() => {
              // 删除当前页最后一条时回到上一页，避免停留在空页
              if (this.messages.length === 1 && this.pagination.current > 1) {
                this.pagination.current -= 1;
              }
              this.getMessages();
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
      categoryItem(key) {
        return CATEGORIES.filter((item) => item.value === key)[0] || CATEGORIES[CATEGORIES.length - 1];
      },
      categoryLabel(key) {
        return this.categoryItem(key).label;
      },
      categoryTagType(key) {
        return this.categoryItem(key).tag;
      },
      swatchStyle(color) {
        const palette = PALETTES[color] || PALETTES.blue3;
        return {
          background: "linear-gradient(145deg," + palette[0] + "," + palette[1] + ")"
        };
      }
    }
  }
</script>

<style scoped>
  .handle-input {
    width: 240px;
    display: inline-block;
  }

  .mrb10 {
    margin-right: 10px;
    margin-bottom: 10px;
  }

  .content-cell {
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
    word-break: break-all;
  }

  .name-cell,
  .email-cell {
    display: inline-block;
    max-width: 100%;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
    vertical-align: middle;
  }

  .email-cell {
    color: var(--admin-text-secondary);
  }

  .link-cell {
    color: var(--admin-primary, #3b82f6);
    text-decoration: none;
  }

  .link-cell:hover {
    text-decoration: underline;
  }

  .empty-text {
    color: var(--admin-text-secondary);
  }

  .color-swatch {
    display: inline-block;
    width: 16px;
    height: 16px;
    border: 1px solid rgba(0, 0, 0, 0.08);
    border-radius: 5px;
    vertical-align: middle;
  }

  .color-text {
    margin-left: 6px;
    color: var(--admin-text-secondary);
    font-size: 12px;
    vertical-align: middle;
  }
</style>
