<template>
  <div class="admin-card">
    <admin-page-head title="导航管理" desc="控制前台导航项的显示与顺序，登录按钮与后台入口按权限规则固定展示，不在此处管理。">
      <template #meta>
        <span class="admin-pill is-muted">导航项 {{ navList.length }}</span>
      </template>
      <template #actions>
        <el-button type="primary" :loading="saving" @click="save()">保存导航配置</el-button>
      </template>
    </admin-page-head>

    <div class="admin-card__head">
      <div>
        <p class="admin-card__title">导航项顺序</p>
        <p class="admin-card__desc">
          排序靠前的导航项优先显示；关闭显示后对应入口不再出现在导航中，站内页面仍可通过链接访问。
        </p>
      </div>
    </div>

    <ul v-if="navList.length" class="nav-list">
      <li v-for="(item, index) in navList"
          :key="item.key"
          class="nav-row"
          :class="{ 'is-hidden': !item.visible }">
        <div class="nav-info">
          <p class="admin-card__title">{{item.title}}</p>
          <p class="admin-card__desc">{{item.desc}}</p>
        </div>
        <div class="nav-ops">
          <span class="nav-order">第 {{index + 1}} 位</span>
          <el-switch v-model="item.visible"
                     active-text="显示"
                     inactive-text="隐藏"></el-switch>
          <el-button size="small" :disabled="index === 0" @click="move(index, -1)">上移</el-button>
          <el-button size="small" :disabled="index === navList.length - 1" @click="move(index, 1)">下移</el-button>
        </div>
      </li>
    </ul>
    <admin-empty v-else title="暂无导航项" desc="当前没有可管理的导航配置，可稍后刷新页面重试。" icon="Menu"/>
  </div>
</template>

<script>
  // 前台导航项元数据：key 与 HomeLayout 中的渲染分支一一对应
  const NAV_META = [
    {key: "home", title: "主页", desc: "点击进入首页 /"},
    {key: "article", title: "文章", desc: "下拉：文章列表 / 图谱 / 归档"},
    {key: "social", title: "社交", desc: "下拉：友链 / 朋友圈 / 留言"},
    {key: "music", title: "音乐", desc: "点击进入站内音乐页 /music"},
    {key: "chat", title: "茶室", desc: "独立页面 /chat/（整页跳转）"},
    {key: "dynamic", title: "我的", desc: "下拉：随笔 / 相册 / 哔哩哔哩 / 我的设备"},
    {key: "about", title: "关于", desc: "下拉：关于我 / 打赏 / 站点统计"}
  ]

  export default {
    name: "NavManageView",
    data() {
      return {
        navList: NAV_META.map((item) => {
          return {
            key: item.key,
            title: item.title,
            desc: item.desc,
            visible: true
          }
        }),
        configId: null,
        saving: false
      }
    },
    created() {
      this.getNavConfig();
    },
    methods: {
      getNavConfig() {
        this.$http.get("/sysConfig/listConfig", {}, true)
          .then((res) => {
            const list = this.$common.isEmpty(res.data) ? [] : res.data;
            const target = list.find((item) => item.configKey === "navConfig");
            let saved = [];
            if (target && target.configValue) {
              this.configId = target.id;
              try {
                const parsed = JSON.parse(target.configValue);
                saved = Array.isArray(parsed) ? parsed : [];
              } catch (e) {
                saved = [];
              }
            }
            const map = {};
            saved.forEach((item, index) => {
              if (item && item.key) {
                map[item.key] = {visible: item.visible !== false, order: index};
              }
            });
            this.navList = NAV_META.map((item, index) => {
              const config = map[item.key];
              return {
                key: item.key,
                title: item.title,
                desc: item.desc,
                visible: config ? config.visible : true,
                order: config ? config.order : NAV_META.length + index
              }
            }).sort((a, b) => a.order - b.order);
          })
          .catch((error) => {
            this.$message({
              message: error.message,
              type: "error"
            });
          });
      },
      move(index, step) {
        const target = index + step;
        if (target < 0 || target >= this.navList.length) {
          return;
        }
        const list = this.navList.slice();
        const temp = list[index];
        list[index] = list[target];
        list[target] = temp;
        this.navList = list;
      },
      save() {
        const value = this.navList.map((item) => {
          return {
            key: item.key,
            visible: item.visible
          }
        });
        this.saving = true;
        this.$http.post("/sysConfig/saveOrUpdateConfig", {
          id: this.configId,
          configName: "前台导航配置",
          configKey: "navConfig",
          configValue: JSON.stringify(value),
          // 2 = 公开配置，前台通过 /sysConfig/listSysConfig 读取
          configType: "2"
        }, true).then(() => {
          this.saving = false;
          this.getNavConfig();
          this.refreshStoreSysConfig();
          this.$message({
            message: "保存成功！",
            type: "success"
          });
        }).catch((error) => {
          this.saving = false;
          this.$message({
            message: error.message,
            type: "error"
          });
        });
      },
      refreshStoreSysConfig() {
        this.$http.get("/sysConfig/listSysConfig")
          .then((res) => {
            this.$store.commit("loadSysConfig", this.$common.isEmpty(res.data) ? {} : res.data);
          })
          .catch(() => {
          });
      }
    }
  }
</script>

<style scoped>
  .nav-list {
    margin: 0;
    padding: 0;
    list-style: none;
  }

  .nav-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: var(--admin-space-4);
    padding: var(--admin-space-3) var(--admin-space-4);
    margin-bottom: var(--admin-space-2);
    border: 1px solid var(--admin-border);
    border-radius: var(--admin-radius-md);
    transition: border-color var(--admin-duration) var(--admin-ease),
      opacity var(--admin-duration) var(--admin-ease);
  }

  .nav-row.is-hidden {
    opacity: 0.6;
  }

  .nav-info {
    display: flex;
    flex-direction: column;
    gap: var(--admin-space-1);
    min-width: 0;
  }

  .nav-ops {
    display: flex;
    align-items: center;
    gap: var(--admin-space-2);
    flex-shrink: 0;
  }

  .nav-order {
    font-size: var(--admin-fs-xs);
    color: var(--admin-text-secondary);
  }
</style>
