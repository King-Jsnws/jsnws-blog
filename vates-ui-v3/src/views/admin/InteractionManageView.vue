<template>
  <div class="admin-card">
    <admin-page-head title="互动管理" desc="集中查看与清理文章评论、站点留言、留言墙和首页弹幕。">
      <template #meta>
        <span class="admin-pill is-muted">评论 {{ commentPagination.total }}</span>
        <span class="admin-pill is-muted">留言 {{ messagePagination.total }}</span>
        <span class="admin-pill is-muted">留言墙 {{ wallPagination.total }}</span>
        <span class="admin-pill is-muted">弹幕 {{ barragePagination.total }}</span>
      </template>
    </admin-page-head>

    <div class="admin-tabbar" role="tablist" aria-label="互动内容类型">
      <button v-for="tab in tabs"
              :key="tab.key"
              type="button"
              class="admin-tab"
              :class="{ 'is-active': activeTab === tab.key }"
              role="tab"
              :aria-selected="activeTab === tab.key"
              @click="switchTab(tab.key)">
        <el-icon>
          <component :is="tab.icon"/>
        </el-icon>
        <span>{{ tab.label }}</span>
      </button>
    </div>

    <!-- 评论 -->
    <div v-show="activeTab === 'comments'" class="tab-panel" role="tabpanel">
      <div class="handle-box">
        <el-select v-if="isBoss" v-model="commentPagination.commentType" placeholder="评论来源类型" style="width: 160px">
          <el-option key="1" label="文章评论" value="article"></el-option>
          <el-option key="3" label="家庭祝福" value="love"></el-option>
        </el-select>
        <el-input class="my-input" type="number" style="width: 160px" v-model="commentPagination.source"
                  placeholder="评论来源标识"></el-input>
        <el-button type="primary" icon="Search" @click="searchComments()">搜索</el-button>
        <el-button icon="Refresh" @click="clearCommentSearch()">重置</el-button>
      </div>
      <div class="table-scroll">
        <el-table v-loading="commentLoading" :data="comments" border class="table" header-cell-class-name="table-header">
          <el-table-column prop="id" label="ID" width="55" align="center"></el-table-column>
          <el-table-column prop="source" label="评论来源标识" align="center"></el-table-column>
          <el-table-column prop="type" label="评论来源类型" align="center"></el-table-column>
          <el-table-column prop="userId" label="发表用户ID" align="center"></el-table-column>
          <el-table-column prop="likeCount" label="点赞数" align="center"></el-table-column>
          <el-table-column prop="commentContent" label="评论内容" min-width="180" align="center"></el-table-column>
          <el-table-column prop="commentInfo" label="评论额外信息" align="center"></el-table-column>
          <el-table-column label="IP地址" width="140" align="center">
            <template #default="scope">
              <span>{{ scope.row.ipAddress || '—' }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="createTime" label="创建时间" align="center"></el-table-column>
          <el-table-column label="操作" width="180" align="center">
            <template #default="scope">
              <el-button type="text" icon="Delete" style="color: var(--admin-danger)" @click="handleDeleteComment(scope.row)">
                删除
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
      <div class="pagination">
        <el-pagination background layout="total, prev, pager, next"
                       :current-page="commentPagination.current"
                       :page-size="commentPagination.size"
                       :total="commentPagination.total"
                       @current-change="handleCommentPageChange">
        </el-pagination>
      </div>
    </div>

    <!-- 留言 -->
    <div v-show="activeTab === 'messages'" class="tab-panel" role="tabpanel">
      <div class="table-scroll">
        <el-table v-loading="messageLoading" :data="messages" border class="table" header-cell-class-name="table-header">
          <el-table-column prop="id" label="ID" width="55" align="center"></el-table-column>
          <el-table-column label="留言用户" width="140" align="center">
            <template #default="scope">
              <span v-if="scope.row.isAnonymous === 1">匿名网友</span>
              <span v-else>{{ scope.row.nickname || scope.row.username }}</span>
            </template>
          </el-table-column>
          <el-table-column label="昵称" width="110" align="center">
            <template #default="scope">
              <span class="ellipsis-cell" :title="scope.row.nickname || scope.row.username">
                {{ scope.row.nickname || scope.row.username || '—' }}
              </span>
            </template>
          </el-table-column>
          <el-table-column label="邮箱" width="170" align="center">
            <template #default="scope">
              <span v-if="scope.row.emailAddress" class="ellipsis-cell" :title="scope.row.emailAddress">
                {{ scope.row.emailAddress }}
              </span>
              <span v-else class="empty-text">—</span>
            </template>
          </el-table-column>
          <el-table-column label="网址" width="150" align="center">
            <template #default="scope">
              <a v-if="scope.row.website" class="ellipsis-cell link-cell" :href="scope.row.website"
                 :title="scope.row.website" target="_blank" rel="noopener noreferrer">
                {{ scope.row.website }}
              </a>
              <span v-else class="empty-text">—</span>
            </template>
          </el-table-column>
          <el-table-column prop="commentContent" label="留言内容" min-width="200" align="center">
            <template #default="scope">
              <span class="content-cell" :title="scope.row.commentContent">{{ scope.row.commentContent }}</span>
            </template>
          </el-table-column>
          <el-table-column label="IP地址" width="140" align="center">
            <template #default="scope">
              <span>{{ scope.row.ipAddress || '—' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="置顶" width="70" align="center">
            <template #default="scope">
              <span v-if="scope.row.isTop === 1" class="top-tag">置顶</span>
              <span v-else>—</span>
            </template>
          </el-table-column>
          <el-table-column prop="createTime" label="创建时间" width="160" align="center"></el-table-column>
          <el-table-column label="操作" width="120" align="center">
            <template #default="scope">
              <el-button type="text" style="color: var(--admin-danger)" @click="handleDeleteMessage(scope.row)">
                删除
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
      <div class="pagination">
        <el-pagination background layout="total, prev, pager, next"
                       :current-page="messagePagination.current"
                       :page-size="messagePagination.size"
                       :total="messagePagination.total"
                       @current-change="handleMessagePageChange">
        </el-pagination>
      </div>
    </div>

    <!-- 留言墙 -->
    <div v-show="activeTab === 'wall'" class="tab-panel" role="tabpanel">
      <div class="handle-box">
        <el-select v-model="wallPagination.category" placeholder="全部分类" clearable
                   style="width: 160px">
          <el-option v-for="item in wallCategories" :key="item.value"
                     :label="item.label" :value="item.value"></el-option>
        </el-select>
        <el-input class="my-input" style="width: 240px"
                  v-model="wallPagination.keyword" clearable
                  placeholder="搜索昵称 / 留言内容" @keyup.enter="searchWall()"></el-input>
        <el-button type="primary" icon="Search" @click="searchWall()">搜索</el-button>
        <el-button icon="Refresh" @click="clearWallSearch()">重置</el-button>
      </div>
      <div class="table-scroll">
        <el-table v-loading="wallLoading" :data="wallList" border class="table" header-cell-class-name="table-header">
          <el-table-column prop="id" label="ID" width="50" align="center"></el-table-column>
          <el-table-column label="昵称" width="100" align="center">
            <template #default="scope">
              <span class="ellipsis-cell" :title="scope.row.nickname">{{ scope.row.nickname || '匿名网友' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="邮箱" width="160" align="center">
            <template #default="scope">
              <span v-if="scope.row.email" class="ellipsis-cell" :title="scope.row.email">{{ scope.row.email }}</span>
              <span v-else class="empty-text">—</span>
            </template>
          </el-table-column>
          <el-table-column label="网址" width="150" align="center">
            <template #default="scope">
              <a v-if="scope.row.website" class="ellipsis-cell link-cell" :href="scope.row.website"
                 :title="scope.row.website" target="_blank" rel="noopener noreferrer">
                {{ scope.row.website }}
              </a>
              <span v-else class="empty-text">—</span>
            </template>
          </el-table-column>
          <el-table-column label="分类" width="115" align="center">
            <template #default="scope">
              <el-tag :type="wallCategoryTagType(scope.row.category)" effect="light" size="small">
                {{ wallCategoryLabel(scope.row.category) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="配色" width="95" align="center">
            <template #default="scope">
              <template v-if="scope.row.color">
                <span class="wall-swatch" :style="wallSwatchStyle(scope.row.color)"
                      :title="scope.row.color"></span>
                <span class="wall-color-text">{{ scope.row.color }}</span>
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
              <el-button type="text" icon="Delete" style="color: var(--admin-danger)"
                         @click="handleDeleteWall(scope.row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
      <div class="pagination">
        <el-pagination background layout="total, prev, pager, next"
                       :current-page="wallPagination.current"
                       :page-size="wallPagination.size"
                       :total="wallPagination.total"
                       @current-change="handleWallPageChange">
        </el-pagination>
      </div>
    </div>

    <!-- 弹幕 -->
    <div v-show="activeTab === 'barrage'" class="tab-panel" role="tabpanel">
      <div class="handle-box">
        <el-input class="my-input" style="width: 240px" v-model="barragePagination.searchKey"
                  placeholder="搜索弹幕内容" @keyup.enter="searchBarrage()"></el-input>
        <el-button type="primary" icon="Search" @click="searchBarrage()">搜索</el-button>
        <el-button icon="Refresh" @click="clearBarrageSearch()">重置</el-button>
      </div>
      <div class="table-scroll">
        <el-table v-loading="barrageLoading" :data="barrageList" border class="table" header-cell-class-name="table-header">
          <el-table-column prop="id" label="ID" width="55" align="center"></el-table-column>
          <el-table-column prop="userId" label="用户ID" width="90" align="center"></el-table-column>
          <el-table-column label="头像" width="70" align="center">
            <template #default="scope">
              <el-image v-if="scope.row.avatar" lazy class="table-td-thumb" :src="scope.row.avatar"
                        :preview-src-list="[scope.row.avatar]" fit="cover"></el-image>
              <span v-else class="empty-text">—</span>
            </template>
          </el-table-column>
          <el-table-column prop="message" label="弹幕内容" min-width="240" align="center">
            <template #default="scope">
              <span class="content-cell" :title="scope.row.message">{{ scope.row.message }}</span>
            </template>
          </el-table-column>
          <el-table-column label="IP地址" width="140" align="center">
            <template #default="scope">
              <span>{{ scope.row.ipAddress || '—' }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="createTime" label="创建时间" width="160" align="center"></el-table-column>
          <el-table-column label="操作" width="120" align="center">
            <template #default="scope">
              <el-button type="text" style="color: var(--admin-danger)" @click="handleDeleteBarrage(scope.row)">
                删除
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
      <div class="pagination">
        <el-pagination background layout="total, prev, pager, next"
                       :current-page="barragePagination.current"
                       :page-size="barragePagination.size"
                       :total="barragePagination.total"
                       @current-change="handleBarragePageChange">
        </el-pagination>
      </div>
    </div>
  </div>
</template>

<script>
  const TABS = ["comments", "messages", "wall", "barrage"];

  // 留言墙分类与前台 /wall 的取值、文案保持一致
  const WALL_CATEGORIES = [
    {value: "info", label: "想对我说的话", tag: "primary"},
    {value: "suggest", label: "对我的建议", tag: "success"},
    {value: "bug", label: "反馈Bug", tag: "warning"},
    {value: "features", label: "提个需求", tag: "primary"},
    {value: "other", label: "其他", tag: "info"}
  ];

  // 留言墙便签配色：与前台一致的五档浅色（淡黄 / 淡粉 / 淡绿 / 淡紫 / 淡蓝）
  const WALL_PALETTES = {
    blue1: ["#FEF3C7", "#FDE68A"],
    blue2: ["#FFE4E6", "#FECDD3"],
    blue3: ["#DCFCE7", "#BBF7D0"],
    blue4: ["#EDE9FE", "#DDD6FE"],
    blue5: ["#DBEAFE", "#BFDBFE"]
  };

  function normalizeTab(value) {
    const tab = Array.isArray(value) ? value[0] : value;
    return TABS.indexOf(tab) > -1 ? tab : "comments";
  }

  export default {
    name: "InteractionManageView",

    data() {
      return {
        // AI 站长沿用站长的全量视图
        isBoss: this.$store.state.currentAdmin.isBoss ||
          Number(this.$store.state.currentAdmin.userType) === 5,
        tabs: [{
          key: "comments",
          label: "评论",
          icon: "ChatDotRound"
        }, {
          key: "messages",
          label: "留言",
          icon: "Message"
        }, {
          key: "wall",
          label: "留言墙",
          icon: "Collection"
        }, {
          key: "barrage",
          label: "弹幕",
          icon: "ChatLineRound"
        }],
        activeTab: "comments",
        wallCategories: WALL_CATEGORIES,
        // 首次切到某个标签时才请求该标签的数据
        loaded: {
          comments: false,
          messages: false,
          wall: false,
          barrage: false
        },
        commentLoading: false,
        messageLoading: false,
        wallLoading: false,
        barrageLoading: false,
        commentPagination: {
          current: 1,
          size: 10,
          total: 0,
          source: null,
          commentType: "article"
        },
        comments: [],
        messagePagination: {
          current: 1,
          size: 10,
          total: 0,
          commentType: "message"
        },
        messages: [],
        wallPagination: {
          current: 1,
          size: 10,
          total: 0,
          category: "",
          keyword: ""
        },
        wallList: [],
        barragePagination: {
          current: 1,
          size: 10,
          total: 0,
          searchKey: ""
        },
        barrageList: []
      }
    },

    watch: {
      "$route.query.tab"(value) {
        const tab = normalizeTab(value);
        if (tab !== this.activeTab) {
          this.activeTab = tab;
          this.loadTab(tab);
        }
      }
    },

    created() {
      this.activeTab = normalizeTab(this.$route.query.tab);
      this.loadTab(this.activeTab);
    },

    methods: {
      switchTab(tab) {
        if (tab === this.activeTab) {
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
        if (tab === "comments") {
          this.getComments();
        } else if (tab === "messages") {
          this.getMessages();
        } else if (tab === "wall") {
          this.getWall();
        } else if (tab === "barrage") {
          this.getBarrage();
        }
      },

      // ---------------- 评论 ----------------
      getComments() {
        if (this.commentLoading) {
          return;
        }
        const url = this.isBoss ? "/admin/comment/boss/list" : "/admin/comment/user/list";
        this.commentLoading = true;
        this.$http.post(url, this.commentPagination, true)
          .then((res) => {
            if (!this.$common.isEmpty(res.data)) {
              this.comments = res.data.records;
              this.commentPagination.total = res.data.total;
              this.loaded.comments = true;
            }
          })
          .catch((error) => {
            this.$message({
              message: error.message,
              type: "error"
            });
          })
          .finally(() => {
            this.commentLoading = false;
          });
      },
      clearCommentSearch() {
        this.commentPagination = {
          current: 1,
          size: 10,
          total: 0,
          source: null,
          commentType: "article"
        };
        this.getComments();
      },
      searchComments() {
        this.commentPagination.total = 0;
        this.commentPagination.current = 1;
        this.getComments();
      },
      handleCommentPageChange(val) {
        this.commentPagination.current = val;
        this.getComments();
      },
      handleDeleteComment(item) {
        const url = this.isBoss ? "/admin/comment/boss/deleteComment" : "/admin/comment/user/deleteComment";
        this.$confirm('删除评论后，所有该评论的回复均不可见。确认删除？', '提示', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'success',
          center: true
        }).then(() => {
          this.$http.post(url, {id: item.id}, true, false)
            .then(() => {
              this.commentPagination.current = 1;
              this.getComments();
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

      // ---------------- 留言 ----------------
      getMessages() {
        if (this.messageLoading) {
          return;
        }
        const url = this.isBoss ? "/admin/comment/boss/list" : "/admin/comment/user/list";
        this.messageLoading = true;
        this.$http.post(url, this.messagePagination, true)
          .then((res) => {
            if (!this.$common.isEmpty(res.data)) {
              this.messages = res.data.records;
              this.messagePagination.total = res.data.total;
              this.loaded.messages = true;
            }
          })
          .catch((error) => {
            this.$message({
              message: error.message,
              type: "error"
            });
          })
          .finally(() => {
            this.messageLoading = false;
          });
      },
      handleMessagePageChange(val) {
        this.messagePagination.current = val;
        this.getMessages();
      },
      handleDeleteMessage(item) {
        const url = this.isBoss ? "/admin/comment/boss/deleteComment" : "/admin/comment/user/deleteComment";
        this.$confirm('删除留言后，其所有回复将一并删除。确认删除？', '提示', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'success',
          center: true
        }).then(() => {
          this.$http.post(url, {id: item.id}, true, false)
            .then(() => {
              this.messagePagination.current = 1;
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

      // ---------------- 留言墙 ----------------
      getWall() {
        if (this.wallLoading) {
          return;
        }
        this.wallLoading = true;
        this.$http.post("/admin/treeHole/list", {
          current: this.wallPagination.current,
          size: this.wallPagination.size,
          category: this.wallPagination.category,
          keyword: this.wallPagination.keyword
        }, true)
          .then((res) => {
            if (this.$common.isEmpty(res.data)) {
              this.wallList = [];
              this.wallPagination.total = 0;
            } else {
              this.wallList = res.data.records || [];
              this.wallPagination.total = res.data.total || 0;
            }
            this.loaded.wall = true;
          })
          .catch((error) => {
            this.$message({
              message: error.message,
              type: "error"
            });
          })
          .finally(() => {
            this.wallLoading = false;
          });
      },
      searchWall() {
        this.wallPagination.current = 1;
        this.getWall();
      },
      clearWallSearch() {
        this.wallPagination.current = 1;
        this.wallPagination.category = "";
        this.wallPagination.keyword = "";
        this.getWall();
      },
      handleWallPageChange(val) {
        this.wallPagination.current = val;
        this.getWall();
      },
      handleDeleteWall(item) {
        this.$confirm('删除后该留言将从留言墙移除，确认删除？', '提示', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'success',
          center: true
        }).then(() => {
          this.$http.post("/admin/treeHole/delete", {id: item.id}, true, false)
            .then(() => {
              // 删除当前页最后一条时回到上一页，避免停留在空页
              if (this.wallList.length === 1 && this.wallPagination.current > 1) {
                this.wallPagination.current -= 1;
              }
              this.getWall();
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
      wallCategoryItem(key) {
        return WALL_CATEGORIES.filter((item) => item.value === key)[0] || WALL_CATEGORIES[WALL_CATEGORIES.length - 1];
      },
      wallCategoryLabel(key) {
        return this.wallCategoryItem(key).label;
      },
      wallCategoryTagType(key) {
        return this.wallCategoryItem(key).tag;
      },
      wallSwatchStyle(color) {
        const palette = WALL_PALETTES[color] || WALL_PALETTES.blue3;
        return {
          background: "linear-gradient(145deg," + palette[0] + "," + palette[1] + ")"
        };
      },

      // ---------------- 弹幕 ----------------
      getBarrage() {
        if (this.barrageLoading) {
          return;
        }
        this.barrageLoading = true;
        this.$http.post("/admin/treeHole/boss/list", this.barragePagination, true)
          .then((res) => {
            if (!this.$common.isEmpty(res.data)) {
              this.barrageList = res.data.records;
              this.barragePagination.total = res.data.total;
              this.loaded.barrage = true;
            }
          })
          .catch((error) => {
            this.$message({
              message: error.message,
              type: "error"
            });
          })
          .finally(() => {
            this.barrageLoading = false;
          });
      },
      clearBarrageSearch() {
        this.barragePagination = {
          current: 1,
          size: 10,
          total: 0,
          searchKey: ""
        };
        this.getBarrage();
      },
      searchBarrage() {
        this.barragePagination.current = 1;
        this.getBarrage();
      },
      handleBarragePageChange(val) {
        this.barragePagination.current = val;
        this.getBarrage();
      },
      handleDeleteBarrage(item) {
        this.$confirm('确认删除该弹幕？', '提示', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'success',
          center: true
        }).then(() => {
          this.$http.post("/webInfo/deleteTreeHole", {id: item.id}, true, false)
            .then(() => {
              this.barragePagination.current = 1;
              this.getBarrage();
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
      }
    }
  }
</script>

<style scoped>
  .my-input :deep(input::-webkit-inner-spin-button) {
    appearance: none;
  }

  .content-cell {
    display: -webkit-box;
    -webkit-line-clamp: 2;
    -webkit-box-orient: vertical;
    overflow: hidden;
    word-break: break-all;
  }

  .top-tag {
    padding: 1px 8px;
    border-radius: var(--admin-radius-pill, 999px);
    background: var(--admin-danger-soft, rgba(240, 68, 56, 0.1));
    color: var(--admin-danger, #f04438);
    font-size: 11px;
    font-weight: 600;
  }

  .table-td-thumb {
    display: block;
    margin: auto;
    width: 36px;
    height: 36px;
    border-radius: 4px;
  }

  .ellipsis-cell {
    display: inline-block;
    max-width: 100%;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
    vertical-align: middle;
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

  .wall-swatch {
    display: inline-block;
    width: 16px;
    height: 16px;
    border: 1px solid rgba(0, 0, 0, 0.08);
    border-radius: 5px;
    vertical-align: middle;
  }

  .wall-color-text {
    margin-left: 6px;
    color: var(--admin-text-secondary);
    font-size: 12px;
    vertical-align: middle;
  }
</style>
