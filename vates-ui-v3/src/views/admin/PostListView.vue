<template>
  <div class="admin-card">
    <admin-page-head title="文章列表" desc="管理博客文章，支持按分类、标签与推荐状态筛选。">
      <template #meta>
        <span class="admin-pill is-muted">共 {{ pagination.total }} 篇</span>
        <span v-if="!isBoss" class="admin-pill">仅显示本人文章</span>
      </template>
      <template #actions>
        <el-button type="primary" icon="Plus" @click="$router.push({path: '/postEdit'})">新增文章</el-button>
      </template>
    </admin-page-head>
    <div class="handle-box">
      <el-select v-model="pagination.recommendStatus" placeholder="是否推荐" style="width: 120px">
        <el-option key="1" label="是" :value="true"></el-option>
        <el-option key="2" label="否" :value="false"></el-option>
      </el-select>
      <el-select style="width: 140px" v-model="pagination.sortId" placeholder="请选择分类">
        <el-option
          v-for="item in sorts"
          :key="item.id"
          :label="item.sortName"
          :value="item.id">
        </el-option>
      </el-select>
      <el-select style="width: 140px" v-model="pagination.labelId" placeholder="请选择标签">
        <el-option
          v-for="item in labelsTemp"
          :key="item.id"
          :label="item.labelName"
          :value="item.id">
        </el-option>
      </el-select>
      <el-input v-model="pagination.searchKey" placeholder="搜索文章标题" class="handle-input"></el-input>
      <el-button type="primary" icon="Search" @click="searchArticles()">搜索</el-button>
      <el-button icon="Refresh" @click="clearSearch()">重置</el-button>
    </div>
    <div class="table-scroll">
      <el-table v-loading="loading" :data="articles" border class="table" header-cell-class-name="table-header">
        <el-table-column prop="id" label="ID" width="55" align="center"></el-table-column>
        <el-table-column prop="username" label="作者" align="center"></el-table-column>
        <el-table-column prop="articleTitle" label="文章标题" align="center" min-width="180"></el-table-column>
        <el-table-column prop="sort.sortName" label="分类" align="center"></el-table-column>
        <el-table-column prop="label.labelName" label="标签" align="center"></el-table-column>
        <el-table-column prop="viewCount" label="浏览量" align="center"></el-table-column>
        <el-table-column prop="likeCount" label="点赞数" align="center"></el-table-column>
        <el-table-column label="是否可见" align="center">
          <template #default="scope">
            <el-tag :type="scope.row.viewStatus === false ? 'danger' : 'success'"
                    disable-transitions>
              {{scope.row.viewStatus === false ? '不可见' : '可见'}}
            </el-tag>
            <el-switch v-if="isBoss" @click="changeStatus(scope.row, 1)" v-model="scope.row.viewStatus"></el-switch>
          </template>
        </el-table-column>
        <el-table-column label="封面" align="center">
          <template #default="scope">
            <el-image lazy class="table-td-thumb" :src="scope.row.articleCover" fit="cover"></el-image>
          </template>
        </el-table-column>
        <el-table-column label="是否启用评论" align="center">
          <template #default="scope">
            <el-tag :type="scope.row.commentStatus === false ? 'danger' : 'success'"
                    disable-transitions>
              {{scope.row.commentStatus === false ? '否' : '是'}}
            </el-tag>
            <el-switch v-if="isBoss" @click="changeStatus(scope.row, 2)" v-model="scope.row.commentStatus"></el-switch>
          </template>
        </el-table-column>
        <el-table-column label="是否推荐" align="center">
          <template #default="scope">
            <el-tag :type="scope.row.recommendStatus === false ? 'danger' : 'success'"
                    disable-transitions>
              {{scope.row.recommendStatus === false ? '否' : '是'}}
            </el-tag>
            <el-switch v-if="isBoss" @click="changeStatus(scope.row, 3)" v-model="scope.row.recommendStatus"></el-switch>
          </template>
        </el-table-column>
        <el-table-column label="是否置顶" align="center">
          <template #default="scope">
            <el-tag :type="scope.row.isTop === true ? 'success' : 'danger'"
                    disable-transitions>
              {{scope.row.isTop === true ? '是' : '否'}}
            </el-tag>
            <el-switch v-if="isBoss" @click="changeStatus(scope.row, 4)" v-model="scope.row.isTop"></el-switch>
          </template>
        </el-table-column>
        <el-table-column prop="commentCount" label="评论数" align="center"></el-table-column>
        <el-table-column prop="createTime" label="创建时间" align="center"></el-table-column>
        <el-table-column prop="updateTime" label="最终修改时间" align="center"></el-table-column>
        <el-table-column label="操作" width="180" align="center">
          <template #default="scope">
            <el-button type="text" icon="Edit" @click="handleEdit(scope.row)">编辑</el-button>
            <el-button v-if="isBoss" type="text" icon="Delete" style="color: var(--admin-danger)" @click="handleDelete(scope.row)">
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>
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

  export default {
    data() {
      return {
        // AI 站长沿用站长的全量视图，否则 user/list 只看自己的文章会一篇文章都看不到
        isBoss: this.$store.state.currentAdmin.isBoss ||
          Number(this.$store.state.currentAdmin.userType) === 5,
        pagination: {
          current: 1,
          size: 10,
          total: 0,
          searchKey: "",
          recommendStatus: null,
          sortId: null,
          labelId: null
        },
        articles: [],
        sorts: [],
        labels: [],
        labelsTemp: [],
        loading: false
      }
    },

    computed: {},

    watch: {
      'pagination.sortId'(newVal) {
        this.pagination.labelId = null;
        if (!this.$common.isEmpty(newVal) && !this.$common.isEmpty(this.labels)) {
          this.labelsTemp = this.labels.filter(l => l.sortId === newVal);
        }
      }
    },

    created() {
      this.getArticles();
      this.getSortAndLabel();
    },

    mounted() {
    },

    methods: {
      getSortAndLabel() {
        this.$http.get("/webInfo/listSortAndLabel")
          .then((res) => {
            if (!this.$common.isEmpty(res.data)) {
              this.sorts = res.data.sorts;
              this.labels = res.data.labels;
            }
          })
          .catch((error) => {
            this.$message({
              message: error.message,
              type: "error"
            });
          });
      },
      clearSearch() {
        this.pagination = {
          current: 1,
          size: 10,
          total: 0,
          searchKey: "",
          recommendStatus: null,
          sortId: null,
          labelId: null
        }
        this.getArticles();
      },
      getArticles() {
        let url = "";
        if (this.isBoss) {
          url = "/admin/article/boss/list";
        } else {
          url = "/admin/article/user/list";
        }
        this.loading = true;
        this.$http.post(url, this.pagination, true)
          .then((res) => {
            if (!this.$common.isEmpty(res.data)) {
              this.articles = res.data.records;
              this.pagination.total = res.data.total;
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

      handlePageChange(val) {
        this.pagination.current = val;
        this.getArticles();
      },
      searchArticles() {
        this.pagination.total = 0;
        this.pagination.current = 1;
        this.getArticles();
      },
      changeStatus(article, flag) {
        let param;
        if (flag === 1) {
          param = {
            articleId: article.id,
            viewStatus: article.viewStatus
          }
        } else if (flag === 2) {
          param = {
            articleId: article.id,
            commentStatus: article.commentStatus
          }
        } else if (flag === 3) {
          param = {
            articleId: article.id,
            recommendStatus: article.recommendStatus
          }
        } else if (flag === 4) {
          param = {
            articleId: article.id,
            isTop: article.isTop
          }
        }
        this.$http.post("/admin/article/changeArticleStatus", param, true, false)
          .then((res) => {
            if (flag === 1) {
              this.$message({
                duration: 0,
                showClose: true,
                message: "修改成功！注意，文章不可见时必须设置密码才能访问！",
                type: "warning"
              });
            } else {
              this.$message({
                message: "修改成功！",
                type: "success"
              });
            }
          })
          .catch((error) => {
            this.$message({
              message: error.message,
              type: "error"
            });
          });
      },
      handleDelete(item) {
        this.$confirm('确认删除？', '提示', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'success',
          center: true
        }).then(() => {
          this.$http.post("/article/deleteArticle", {id: item.id}, true, false)
            .then((res) => {
              this.pagination.current = 1;
              this.getArticles();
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
      handleEdit(item) {
        this.$router.push({path: '/postEdit', query: {id: item.id}});
      }
    }
  }
</script>

<style scoped>

  .handle-input {
    width: 160px;
    display: inline-block;
  }

  .mrb10 {
    margin-right: 10px;
    margin-bottom: 10px;
  }

  .table-td-thumb {
    display: block;
    margin: auto;
    width: 40px;
    height: 40px;
  }

  .pagination {
    margin: 18px 0 0;
    text-align: right;
  }

  .el-switch {
    margin: 5px;
  }
</style>
