<template>
  <div>
    <div class="admin-card">
      <admin-page-head title="关于页" desc="配置关于页「正在关注」卡片里的简介与标签；标签留空时自动汇总站内的分类与标签。">
        <template #actions>
          <el-button icon="Refresh" @click="getWebInfo(); getProjectsConfig()">重新读取</el-button>
          <el-button type="primary" @click="saveInterest()">保存关于页</el-button>
        </template>
      </admin-page-head>

      <el-form :model="webInfo" label-position="top">
        <div class="admin-form-grid">
          <el-form-item label="关注简介">
            <el-input v-model="webInfo.interestDesc" type="textarea" :rows="3" maxlength="255" show-word-limit
                      placeholder="显示在关于页「正在关注」卡片里的一句话介绍，留空则不显示"></el-input>
          </el-form-item>

          <el-form-item label="关注标签">
            <el-input v-model="webInfo.interestTags" maxlength="500" show-word-limit
                      placeholder="多个标签用逗号或顿号分隔，例如：效率工具、AI 工程化、开源"></el-input>
            <div class="form-tip">标签按填写顺序展示；留空则回退为站内分类与文章的自动汇总。</div>
          </el-form-item>
        </div>
      </el-form>

      <h3 class="form-subtitle">个人主页卡片</h3>
      <el-form :model="webInfo" label-position="top">
        <div class="admin-form-grid">
          <el-form-item label="身份行">
            <el-input v-model="webInfo.profileHandle" maxlength="120" show-word-limit
                      placeholder="显示在名字下方，如：King · 主理人；留空自动用「站长名 · 主理人」"></el-input>
          </el-form-item>

          <el-form-item label="一句话简介">
            <el-input v-model="webInfo.profileLead" maxlength="255" show-word-limit
                      placeholder="显示在身份行下方的一句话；留空用站长签名或站点描述"></el-input>
          </el-form-item>

          <el-form-item label="状态文案">
            <el-input v-model="webInfo.profileStatus" maxlength="255" show-word-limit
                      placeholder="绿点后面的状态文字；留空显示最近活跃时间"></el-input>
          </el-form-item>
        </div>
      </el-form>

      <h3 class="form-subtitle">README.md 卡片</h3>
      <el-form :model="webInfo" label-position="top">
        <div class="admin-form-grid">
          <el-form-item label="引言">
            <el-input v-model="webInfo.readmeQuote" maxlength="255" show-word-limit
                      placeholder="显示在 README 标题下方的一句引言，留空则不显示"></el-input>
          </el-form-item>

          <el-form-item label="关于我">
            <el-input v-model="webInfo.readmeAboutMe" type="textarea" :rows="3" maxlength="500" show-word-limit
                      placeholder="留空则显示站长资料里的个人简介"></el-input>
          </el-form-item>

          <el-form-item label="关于本站">
            <el-input v-model="webInfo.readmeAboutSite" type="textarea" :rows="3" maxlength="500" show-word-limit
                      placeholder="留空则显示站点描述"></el-input>
          </el-form-item>

          <el-form-item label="这个站点的技术栈">
            <el-input v-model="webInfo.readmeTech" type="textarea" :rows="2" maxlength="500" show-word-limit
                      placeholder="留空则显示默认的技术栈说明"></el-input>
          </el-form-item>

          <el-form-item label="标题右侧文案">
            <el-input v-model="webInfo.readmeMeta" maxlength="100" show-word-limit
                      placeholder="显示在 README.md 右侧，例如：公开 · 持续更新；留空则显示默认文案"></el-input>
          </el-form-item>
        </div>

        <el-form-item label="README 正文（Markdown）">
          <el-input v-model="webInfo.readmeMarkdown" type="textarea" :rows="12"
                    placeholder="支持 Markdown 与内联 HTML。留空则用上面「关于我 / 关于本站 / 技术栈」自动拼装。"></el-input>
          <div class="form-tip">
            可用标记：人名 &lt;span class="profile-author-trigger" tabindex="0"&gt;名字&lt;span class="profile-author-tooltip"&gt;…&lt;/span&gt;&lt;/span&gt;；
            高亮词 &lt;span class="profile-about-accent profile-about-accent--blue"&gt;词&lt;/span&gt;（blue/violet/mint）；
            技术栈 &lt;span class="profile-tech-pill profile-tech-pill--astro"&gt;Astro&lt;/span&gt;（astro/svelte/typescript/tailwind/waline/umami）。
          </div>
        </el-form-item>

        <div class="admin-form-grid">
          <el-form-item label="作者头像地址">
            <el-input v-model="webInfo.readmeAuthorAvatar" maxlength="500"
                      placeholder="悬浮卡头像图片地址，留空则用站点头像"></el-input>
          </el-form-item>

          <el-form-item label="作者名">
            <el-input v-model="webInfo.readmeAuthorName" maxlength="100"
                      placeholder="留空则用站长名"></el-input>
          </el-form-item>

          <el-form-item label="作者角色">
            <el-input v-model="webInfo.readmeAuthorRole" maxlength="100"
                      placeholder="例如：独立开发者 · 博客作者"></el-input>
          </el-form-item>

          <el-form-item label="作者简介">
            <el-input v-model="webInfo.readmeAuthorBio" maxlength="255" show-word-limit
                      placeholder="悬浮卡里的一句话简介"></el-input>
          </el-form-item>
        </div>
      </el-form>

      <h3 class="form-subtitle">技术轨迹</h3>
      <el-form :model="webInfo" label-position="top">
        <div class="admin-form-grid">
          <el-form-item label="技术标签">
            <el-input v-model="webInfo.techStack" maxlength="500" show-word-limit
                      placeholder="多个标签用逗号或顿号分隔，例如：Vue 3、Element Plus、Spring Boot、MySQL"></el-input>
          </el-form-item>

          <el-form-item label="底部备注">
            <el-input v-model="webInfo.techNote" maxlength="255" show-word-limit
                      placeholder="显示在标签下方的一句备注，留空则不显示"></el-input>
          </el-form-item>
        </div>
      </el-form>

      <h3 class="form-subtitle">本人项目</h3>
      <el-form label-position="top">
        <el-form-item label="项目列表">
          <el-input v-model="projectsText" type="textarea" :rows="6"
                    placeholder="每行一个项目，格式：名称|说明|标签1/标签2|链接|状态（后四项可留空）"></el-input>
          <div class="form-tip">示例：Ai 全自动上架|面向跨境电商的批量发布中枢|AI/自动化/跨境电商|https://example.com|开发中</div>
        </el-form-item>
      </el-form>

      <div class="about-actions">
        <el-button type="primary" plain @click="saveProjects()">保存本人项目</el-button>
        <el-button type="primary" @click="saveInterest()">保存关于页</el-button>
      </div>
    </div>
  </div>
</template>

<script>
  export default {
    name: "AboutPageEditView",

    data() {
      return {
        webInfo: {
          id: null,
          interestDesc: "",
          interestTags: "",
          readmeQuote: "",
          readmeAboutMe: "",
          readmeAboutSite: "",
          readmeTech: "",
          readmeMeta: "",
          readmeMarkdown: "",
          readmeAuthorAvatar: "",
          readmeAuthorName: "",
          readmeAuthorRole: "",
          readmeAuthorBio: "",
          techStack: "",
          techNote: "",
          profileHandle: "",
          profileLead: "",
          profileStatus: ""
        },
        projectsText: "",
        projectsConfigId: null
      }
    },

    created() {
      this.getWebInfo();
      this.getProjectsConfig();
    },

    methods: {
      getWebInfo() {
        this.$http.get("/admin/webInfo/getAdminWebInfo", {}, true)
          .then((res) => {
            if (!this.$common.isEmpty(res.data)) {
              this.webInfo.id = res.data.id;
              this.webInfo.interestDesc = res.data.interestDesc || "";
              this.webInfo.interestTags = res.data.interestTags || "";
              this.webInfo.readmeQuote = res.data.readmeQuote || "";
              this.webInfo.readmeAboutMe = res.data.readmeAboutMe || "";
              this.webInfo.readmeAboutSite = res.data.readmeAboutSite || "";
              this.webInfo.readmeTech = res.data.readmeTech || "";
              this.webInfo.readmeMeta = res.data.readmeMeta || "";
              this.webInfo.readmeMarkdown = res.data.readmeMarkdown || "";
              this.webInfo.readmeAuthorAvatar = res.data.readmeAuthorAvatar || "";
              this.webInfo.readmeAuthorName = res.data.readmeAuthorName || "";
              this.webInfo.readmeAuthorRole = res.data.readmeAuthorRole || "";
              this.webInfo.readmeAuthorBio = res.data.readmeAuthorBio || "";
              this.webInfo.techStack = res.data.techStack || "";
              this.webInfo.techNote = res.data.techNote || "";
              this.webInfo.profileHandle = res.data.profileHandle || "";
              this.webInfo.profileLead = res.data.profileLead || "";
              this.webInfo.profileStatus = res.data.profileStatus || "";
            }
          })
          .catch((error) => {
            this.$message({
              message: error.message,
              type: "error"
            });
          });
      },
      getProjectsConfig() {
        this.$http.get("/sysConfig/listConfig", {}, true)
          .then((res) => {
            const list = this.$common.isEmpty(res.data) ? [] : res.data;
            const projects = list.find((item) => item.configKey === "aboutProjects");
            this.projectsConfigId = projects ? projects.id : null;
            this.projectsText = projects ? (projects.configValue || "") : "";
          })
          .catch((error) => {
            this.$message({
              message: error.message,
              type: "error"
            });
          });
      },
      saveProjects() {
        this.$confirm('确认保存本人项目？', '提示', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'success',
          center: true
        }).then(() => {
          this.$http.post("/sysConfig/saveOrUpdateConfig", {
            id: this.projectsConfigId,
            configName: "本人项目",
            configKey: "aboutProjects",
            configValue: this.projectsText,
            configType: "2"
          }, true)
            .then(() => {
              this.getProjectsConfig();
              this.$http.get("/sysConfig/listSysConfig")
                .then((res) => {
                  this.$store.commit("loadSysConfig", this.$common.isEmpty(res.data) ? {} : res.data);
                });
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
        }).catch(() => {
          this.$message({
            type: 'success',
            message: '已取消保存!'
          });
        });
      },
      saveInterest() {
        this.$confirm('确认保存关于页配置？', '提示', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'success',
          center: true
        }).then(() => {
          this.$http.post("/webInfo/updateWebInfo", {
            id: this.webInfo.id,
            interestDesc: this.webInfo.interestDesc,
            interestTags: this.webInfo.interestTags,
            readmeQuote: this.webInfo.readmeQuote,
            readmeAboutMe: this.webInfo.readmeAboutMe,
            readmeAboutSite: this.webInfo.readmeAboutSite,
            readmeTech: this.webInfo.readmeTech,
            readmeMeta: this.webInfo.readmeMeta,
            readmeMarkdown: this.webInfo.readmeMarkdown,
            readmeAuthorAvatar: this.webInfo.readmeAuthorAvatar,
            readmeAuthorName: this.webInfo.readmeAuthorName,
            readmeAuthorRole: this.webInfo.readmeAuthorRole,
            readmeAuthorBio: this.webInfo.readmeAuthorBio,
            techStack: this.webInfo.techStack,
            techNote: this.webInfo.techNote,
            profileHandle: this.webInfo.profileHandle,
            profileLead: this.webInfo.profileLead,
            profileStatus: this.webInfo.profileStatus
          }, true)
            .then(() => {
              this.getWebInfo();
              // 同步刷新前台缓存的站点信息，保存后打开关于页即刻生效
              this.$http.get("/webInfo/getWebInfo")
                .then((res) => {
                  if (!this.$common.isEmpty(res.data)) {
                    this.$store.commit("loadWebInfo", res.data);
                  }
                })
                .catch(() => {});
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
        }).catch(() => {
          this.$message({
            type: 'success',
            message: '已取消保存!'
          });
        });
      }
    }
  }
</script>

<style scoped>
  /* 分组小标题：与后台其他页面区块标题保持同一套视觉（左侧色条 + 上分隔） */
  .form-subtitle {
    display: flex;
    align-items: center;
    gap: 8px;
    margin: var(--admin-space-6) 0 var(--admin-space-4);
    padding-top: var(--admin-space-5);
    border-top: 1px dashed var(--admin-border);
    font-size: var(--admin-fs-sm);
    font-weight: 600;
    color: var(--admin-text);
  }

  .form-subtitle::before {
    content: "";
    width: 3px;
    height: 13px;
    border-radius: var(--admin-radius-pill);
    background: var(--admin-primary);
  }

  .form-tip {
    margin-top: 6px;
    font-size: var(--admin-fs-xs);
    line-height: 1.7;
    color: var(--admin-text-secondary);
  }

  .about-actions {
    display: flex;
    justify-content: flex-end;
    gap: var(--admin-space-2);
    margin-top: var(--admin-space-1);
    padding-top: var(--admin-space-4);
    border-top: 1px dashed var(--admin-border);
  }
</style>
