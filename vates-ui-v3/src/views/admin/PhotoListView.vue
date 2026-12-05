<template>
  <div class="admin-card">
    <div class="admin-page-head">
      <h2>相片管理</h2>
      <p>维护前台照片墙的相片，按相册分类展示。</p>
    </div>

    <div class="handle-box">
      <el-select v-model="classifyFilter" placeholder="全部相册" clearable size="default"
                 style="width: 180px; margin-right: 12px" @change="searchPhotos()">
        <el-option v-for="item in classifyList" :key="item.classify" :label="item.classify + '（' + item.count + '）'"
                   :value="item.classify"></el-option>
      </el-select>
      <el-button type="primary" @click="openAdd()">新增相片</el-button>
      <el-button @click="openAlbumDialog()">相册简介</el-button>
    </div>

    <el-table :data="photoList" border class="table" header-cell-class-name="table-header">
      <el-table-column prop="id" label="ID" width="55" align="center"></el-table-column>
      <el-table-column label="图片" width="90" align="center">
        <template #default="scope">
          <el-image v-if="scope.row.cover" lazy class="table-td-thumb" :src="scope.row.cover"
                    :preview-src-list="[scope.row.cover]" fit="cover"></el-image>
          <span v-else class="empty-text">—</span>
        </template>
      </el-table-column>
      <el-table-column prop="title" label="标题" min-width="160" align="center"></el-table-column>
      <el-table-column prop="classify" label="相册" width="140" align="center">
        <template #default="scope">
          <span v-if="scope.row.classify">{{ scope.row.classify }}</span>
          <span v-else class="empty-text">未分类</span>
        </template>
      </el-table-column>
      <el-table-column prop="introduction" label="简介" min-width="200" align="center">
        <template #default="scope">
          <span v-if="scope.row.introduction" class="intro-text" :title="scope.row.introduction">
            {{ scope.row.introduction }}
          </span>
          <span v-else class="empty-text">—</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="90" align="center">
        <template #default="scope">
          <el-tag :type="scope.row.status ? 'success' : 'info'" size="small">
            {{ scope.row.status ? '显示' : '隐藏' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="创建时间" width="165" align="center">
        <template #default="scope">
          <span class="time-text">{{ formatTime(scope.row.createTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="150" align="center">
        <template #default="scope">
          <el-button type="text" icon="Edit" @click="openEdit(scope.row)">编辑</el-button>
          <el-button type="text" icon="Delete" style="color: var(--orangeRed)"
                     @click="removePhoto(scope.row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pagination" v-if="pagination.total > 0">
      <el-pagination background
                     layout="total, prev, pager, next"
                     :current-page="pagination.current"
                     :page-size="pagination.size"
                     :total="pagination.total"
                     @current-change="pagePhotos"></el-pagination>
    </div>

    <el-dialog class="admin-dialog"
               :title="form.id ? '编辑相片' : '新增相片'"
               v-model="dialogVisible"
               width="620px"
               :before-close="handleClose"
               destroy-on-close>
      <el-form :model="form" label-position="top" class="photo-form">
        <div class="form-grid">
          <el-form-item label="标题">
            <el-input maxlength="60" v-model="form.title" placeholder="例如：海边日落"></el-input>
          </el-form-item>
          <el-form-item label="相册">
            <el-input maxlength="30" v-model="form.classify" placeholder="例如：旅行 / 日常"
                      list="classify-options"></el-input>
            <datalist id="classify-options">
              <option v-for="item in classifyList" :key="item.classify" :value="item.classify"></option>
            </datalist>
          </el-form-item>
        </div>
        <el-form-item label="简介">
          <el-input maxlength="1000" v-model="form.introduction" type="textarea" :rows="2"
                    placeholder="这张相片的说明，可留空"></el-input>
        </el-form-item>
        <el-form-item label="图片">
          <div class="media-row">
            <el-input v-model="form.cover" placeholder="图片地址，留空则不显示"></el-input>
            <el-image v-if="form.cover" class="media-thumb" :preview-src-list="[form.cover]"
                      :src="form.cover" fit="cover"></el-image>
          </div>
          <UploadPicture :isAdmin="true" :prefix="'lovePhoto'" style="margin-top: 10px"
                         @addPicture="addCover" :maxSize="5" :maxNumber="1"></UploadPicture>
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.status" active-text="显示" inactive-text="隐藏"></el-switch>
        </el-form-item>
      </el-form>

      <template #footer>
        <span class="dialog-footer">
          <el-button @click="handleClose()">取 消</el-button>
          <el-button type="primary" @click="savePhoto()">确 定</el-button>
        </span>
      </template>
    </el-dialog>

    <el-dialog class="admin-dialog"
               title="相册简介"
               v-model="albumDialogVisible"
               width="560px"
               destroy-on-close>
      <p class="album-intro-tip">简介显示在前台相册卡片名称下方，留空则不显示这一行。</p>
      <div class="album-intro-list">
        <div class="album-intro-item" v-for="album in albumDrafts" :key="'intro-' + album.classify">
          <div class="album-intro-name">{{ album.classify || '未分类' }}</div>
          <el-input v-model="album.slug"
                    maxlength="60"
                    placeholder="访问别名，如 fengjing（留空自动生成）"
                    style="margin-bottom: 8px"></el-input>
          <el-input v-model="album.title"
                    maxlength="100"
                    placeholder="详情页标题，留空沿用相册名"
                    style="margin-bottom: 8px"></el-input>
          <div class="album-meta-row">
            <el-input v-model="album.shootDate" maxlength="20" placeholder="拍摄日期，如 2026-10-24"></el-input>
            <el-input v-model="album.location" maxlength="100" placeholder="地点 / 来源，如 gpt2.5"></el-input>
          </div>
          <el-input v-model="album.tags"
                    maxlength="200"
                    placeholder="标签，逗号分隔，如：大肥鱼,GPT生图,三视图"
                    style="margin-bottom: 8px"></el-input>
          <el-input v-model="album.introduction"
                    type="textarea"
                    :rows="2"
                    maxlength="100"
                    show-word-limit
                    placeholder="这个相册的一句话简介，可留空"></el-input>
          <div class="album-private-row">
            <el-switch v-model="album.isPrivate" active-text="私密相册" inactive-text="公开"></el-switch>
            <el-input v-if="album.isPrivate"
                      v-model="album.password"
                      type="password"
                      show-password
                      maxlength="50"
                      placeholder="访问密码"
                      style="width: 200px"></el-input>
          </div>
        </div>
      </div>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="albumDialogVisible = false">取 消</el-button>
          <el-button type="primary" :loading="savingAlbum" @click="saveAlbums()">保 存</el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script>
  import UploadPicture from "../../components/common/UploadPicture.vue";

  export default {
    name: "PhotoListView",
    components: {
      UploadPicture
    },
    data() {
      return {
        photoList: [],
        classifyList: [],
        classifyFilter: "",
        pagination: {
          current: 1,
          size: 10,
          total: 0
        },
        dialogVisible: false,
        albumDialogVisible: false,
        savingAlbum: false,
        albumDrafts: [],
        form: this.emptyForm()
      }
    },
    created() {
      this.getPhotos();
      this.getClassifyList();
    },
    methods: {
      emptyForm() {
        return {
          id: null,
          title: "",
          classify: "",
          introduction: "",
          cover: "",
          status: true
        }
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
      getClassifyList() {
        this.$http.get(this.$constant.baseURL + "/webInfo/listAdminLovePhoto", {}, true)
          .then((res) => {
            this.classifyList = this.$common.isEmpty(res.data) ? [] : res.data;
          })
          .catch(() => {
          });
      },
      getPhotos() {
        let params = {
          current: this.pagination.current,
          size: this.pagination.size,
          resourceType: "lovePhoto"
        };
        if (this.classifyFilter !== "") {
          params.classify = this.classifyFilter;
        }
        this.$http.post(this.$constant.baseURL + "/webInfo/listAdminResourcePath", params, true)
          .then((res) => {
            if (this.$common.isEmpty(res.data)) {
              this.photoList = [];
              this.pagination.total = 0;
              return;
            }
            this.photoList = res.data.records || [];
            this.pagination.total = res.data.total || 0;
          })
          .catch((error) => {
            this.$message({
              message: error.message,
              type: "error"
            });
          });
      },
      searchPhotos() {
        this.pagination.current = 1;
        this.getPhotos();
      },
      pagePhotos(current) {
        this.pagination.current = current;
        this.getPhotos();
      },
      openAdd() {
        this.form = this.emptyForm();
        if (this.classifyFilter !== "") {
          this.form.classify = this.classifyFilter;
        }
        this.dialogVisible = true;
      },
      openEdit(photo) {
        this.form = Object.assign(this.emptyForm(), photo, {
          status: photo.status === undefined || photo.status === null ? true : !!photo.status
        });
        this.dialogVisible = true;
      },
      addCover(picture) {
        this.form.cover = picture;
      },
      savePhoto() {
        if (this.$common.isEmpty(this.form.title)) {
          this.$message({
            message: "请填写相片标题！",
            type: "warning"
          });
          return;
        }
        if (this.$common.isEmpty(this.form.classify)) {
          this.$message({
            message: "请填写相册分类！",
            type: "warning"
          });
          return;
        }
        if (this.$common.isEmpty(this.form.cover)) {
          this.$message({
            message: "请上传相片图片！",
            type: "warning"
          });
          return;
        }
        let data = Object.assign({}, this.form, {type: "lovePhoto"});
        let url = data.id ? "/webInfo/updateResourcePath" : "/webInfo/saveResourcePath";
        this.$http.post(this.$constant.baseURL + url, data, true)
          .then(() => {
            this.handleClose();
            this.getPhotos();
            this.getClassifyList();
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
      removePhoto(photo) {
        this.$confirm('确认删除「' + photo.title + '」？', '提示', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'success',
          center: true
        }).then(() => {
          this.$http.get(this.$constant.baseURL + "/webInfo/deleteResourcePath", {id: photo.id}, true)
            .then(() => {
              this.getPhotos();
              this.getClassifyList();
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
      handleClose() {
        this.dialogVisible = false;
        this.form = this.emptyForm();
      },
      openAlbumDialog() {
        this.$http.get(this.$constant.baseURL + "/webInfo/listLoveAlbumMeta", {}, true)
          .then((res) => {
            const metas = this.$common.isEmpty(res.data) ? [] : res.data;
            const metaMap = {};
            metas.forEach((item) => {
              metaMap[item.classify] = item;
            });
            this.albumDrafts = this.classifyList.map((item) => {
              const meta = metaMap[item.classify] || {};
              return {
                classify: item.classify,
                slug: meta.slug || item.slug || "",
                title: meta.title || "",
                shootDate: meta.shootDate || "",
                location: meta.location || "",
                tags: meta.tags || "",
                introduction: meta.introduction || item.introduction || "",
                isPrivate: Number(meta.isPrivate) === 1,
                password: meta.password || ""
              };
            });
            this.albumDialogVisible = true;
          })
          .catch((error) => {
            this.$message({
              message: error.message,
              type: "error"
            });
          });
      },
      saveAlbums() {
        if (this.albumDrafts.length === 0) {
          this.albumDialogVisible = false;
          return;
        }
        const invalid = this.albumDrafts.find((album) => album.isPrivate && this.$common.isEmpty(album.password));
        if (invalid) {
          this.$message({
            message: "私密相册「" + invalid.classify + "」需要填写访问密码！",
            type: "warning"
          });
          return;
        }
        this.savingAlbum = true;
        Promise.all(this.albumDrafts.map((album) =>
          this.$http.post(this.$constant.baseURL + "/webInfo/saveLoveAlbum", {
            classify: album.classify,
            slug: album.slug,
            title: album.title,
            shootDate: album.shootDate,
            location: album.location,
            tags: album.tags,
            introduction: album.introduction,
            isPrivate: album.isPrivate ? 1 : 0,
            password: album.password
          }, true)
        )).then(() => {
          this.albumDialogVisible = false;
          this.getClassifyList();
          this.$message({
            message: "相册设置已保存！",
            type: "success"
          });
        }).catch((error) => {
          this.$message({
            message: error.message,
            type: "error"
          });
        }).finally(() => {
          this.savingAlbum = false;
        });
      }
    }
  }
</script>

<style scoped>
  .table-td-thumb {
    display: block;
    margin: auto;
    width: 56px;
    height: 42px;
    border-radius: 8px;
  }

  .empty-text {
    color: var(--admin-text-secondary);
  }

  .intro-text {
    display: inline-block;
    max-width: 100%;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
    font-size: 13px;
    color: var(--admin-text-secondary);
  }

  .album-intro-tip {
    margin: 0 0 14px;
    font-size: 13px;
    line-height: 1.6;
    color: var(--admin-text-secondary);
  }

  .album-intro-list {
    display: flex;
    flex-direction: column;
    gap: 16px;
    max-height: 52vh;
    overflow-y: auto;
  }

  .album-intro-name {
    margin-bottom: 6px;
    font-size: 13px;
    font-weight: 600;
    color: var(--admin-text-soft);
  }

  .album-meta-row {
    display: flex;
    gap: 8px;
    margin-bottom: 8px;
  }

  .album-private-row {
    display: flex;
    align-items: center;
    gap: 14px;
    margin-top: 10px;
  }

  .time-text {
    font-size: 13px;
    color: var(--admin-text-secondary);
  }

  .form-grid {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 0 18px;
  }

  .photo-form :deep(.el-form-item__label) {
    padding-bottom: 6px;
    font-size: 13px;
    font-weight: 500;
    color: var(--admin-text-soft);
  }

  .media-row {
    display: flex;
    align-items: center;
    gap: 10px;
    width: 100%;
  }

  .media-thumb {
    flex-shrink: 0;
    width: 56px;
    height: 42px;
    border-radius: 8px;
  }
</style>
