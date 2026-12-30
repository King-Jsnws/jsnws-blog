<template>
  <div class="admin-card">
    <div class="admin-page-head">
      <h2>音乐管理</h2>
      <p>维护前台侧栏播放器的歌单与曲目：歌曲按所属歌单归类，歌单内按排序值从小到大播放。</p>
    </div>

    <div class="admin-tabbar">
      <button type="button" class="admin-tab" :class="{ 'is-active': tab === 'music' }"
              @click="tab = 'music'">
        歌曲管理
      </button>
      <button type="button" class="admin-tab" :class="{ 'is-active': tab === 'playlist' }"
              @click="tab = 'playlist'">
        歌单管理
      </button>
    </div>

    <!-- ==================== 歌曲管理 ==================== -->
    <div v-show="tab === 'music'">
      <div class="handle-box toolbar">
        <el-select v-model="playlistFilter" class="toolbar-select" placeholder="全部歌单" clearable
                   @change="searchMusic()">
          <el-option v-for="item in playlists" :key="item.id" :label="item.name" :value="item.id"></el-option>
        </el-select>
        <el-input v-model="keyword" class="toolbar-search" clearable placeholder="搜索歌名 / 歌手 / 专辑"
                  @keyup.enter="searchMusic()" @clear="searchMusic()">
          <template #prefix>
            <el-icon><Search/></el-icon>
          </template>
        </el-input>
        <el-button @click="searchMusic()">搜索</el-button>
        <el-button type="primary" @click="openMusicForm()">添加歌曲</el-button>
        <el-button v-if="sortDirty" type="primary" plain :loading="sortSaving"
                   @click="saveMusicSort()">保存排序</el-button>
        <el-button v-if="sortDirty" @click="resetMusicSort()">撤销</el-button>
        <span v-if="sortDirty" class="toolbar-hint">顺序已调整，点「保存排序」后生效</span>
      </div>

      <!-- 页面内独立试听：只用本页 audio，不影响前台悬浮播放器 -->
      <div v-if="preview.id" class="preview-bar">
        <button type="button" class="preview-play" :title="previewPlaying ? '暂停试听' : '继续试听'"
                @click="togglePreviewPlay()">
          <svg v-if="previewPlaying" viewBox="0 0 16 16" width="12" height="12" fill="currentColor"
               aria-hidden="true">
            <rect x="3.5" y="2.5" width="3.2" height="11" rx="1"></rect>
            <rect x="9.3" y="2.5" width="3.2" height="11" rx="1"></rect>
          </svg>
          <svg v-else viewBox="0 0 16 16" width="12" height="12" fill="currentColor" aria-hidden="true">
            <path d="M4.4 2.5v11c0 .5.5.8.9.5l8.1-5.5a.6.6 0 0 0 0-1L5.3 2c-.4-.3-.9 0-.9.5z"></path>
          </svg>
        </button>
        <div class="preview-meta">
          <span class="preview-name">{{preview.name}}</span>
          <span class="preview-artist">{{preview.artist || '未知歌手'}}</span>
        </div>
        <div class="preview-progress">
          <div class="preview-progress-fill" :style="{ width: previewPercent + '%' }"></div>
        </div>
        <span class="preview-time">{{formatClock(previewCurrent)}} / {{formatClock(previewDuration)}}</span>
        <button type="button" class="preview-close" title="关闭试听" @click="stopPreview()">×</button>
      </div>
      <audio ref="previewAudio" preload="metadata" style="display: none"
             @timeupdate="onPreviewTimeUpdate"
             @loadedmetadata="onPreviewLoaded"
             @play="previewPlaying = true"
             @pause="previewPlaying = false"
             @ended="stopPreview()"
             @error="onPreviewError"></audio>

      <div v-if="loadError" class="inline-error">
        <span>{{loadError}}</span>
        <el-button size="small" @click="getMusic()">重新加载</el-button>
      </div>

      <div class="table-wrap">
        <el-table :data="musicList" border class="table" header-cell-class-name="table-header"
                  :row-class-name="musicRowClass"
                  @dragover="onRowDragOver" @drop="onRowDrop" @dragend="onRowDragEnd">
          <el-table-column label="封面" width="76" align="center">
            <template #default="scope">
              <el-image v-if="scope.row.cover" lazy class="table-td-thumb table-td-thumb--preview"
                        :src="scope.row.cover" fit="cover"
                        @click="previewCover(scope.row.cover)"></el-image>
              <span v-else class="empty-text">—</span>
            </template>
          </el-table-column>
          <el-table-column label="歌名" min-width="180">
            <template #default="scope">
              <div class="song-cell">
                <span class="song-name" :title="scope.row.name">{{scope.row.name}}</span>
                <span v-if="scope.row.lyrics" class="song-flag" title="包含 LRC 歌词">LRC</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="artist" label="歌手" width="130" align="center">
            <template #default="scope">
              <span v-if="scope.row.artist">{{scope.row.artist}}</span>
              <span v-else class="empty-text">—</span>
            </template>
          </el-table-column>
          <el-table-column prop="album" label="专辑" min-width="140" align="center">
            <template #default="scope">
              <span v-if="scope.row.album">{{scope.row.album}}</span>
              <span v-else class="empty-text">—</span>
            </template>
          </el-table-column>
          <el-table-column label="时长" width="90" align="center">
            <template #default="scope">
              <span class="time-text">{{formatDuration(scope.row.duration)}}</span>
            </template>
          </el-table-column>
          <el-table-column label="所属歌单" width="140" align="center">
            <template #default="scope">
              <span v-if="scope.row.playlistId" class="playlist-cell">
                {{playlistName(scope.row.playlistId)}}
              </span>
              <el-tag v-else size="small" type="info">未分组</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="排序" width="128" align="center">
            <template #default="scope">
              <div class="sort-cell">
                <span class="drag-handle" draggable="true" title="拖拽调整顺序"
                      @dragstart="onRowDragStart(scope.$index, $event)">
                  <svg viewBox="0 0 10 14" width="9" height="13" fill="currentColor" aria-hidden="true">
                    <circle cx="3" cy="3" r="1.1"></circle>
                    <circle cx="7" cy="3" r="1.1"></circle>
                    <circle cx="3" cy="7" r="1.1"></circle>
                    <circle cx="7" cy="7" r="1.1"></circle>
                    <circle cx="3" cy="11" r="1.1"></circle>
                    <circle cx="7" cy="11" r="1.1"></circle>
                  </svg>
                </span>
                <span class="sort-value">{{sortText(scope.row.sort)}}</span>
                <span class="sort-actions">
                  <button type="button" class="sort-btn" title="上移" :disabled="scope.$index === 0"
                          @click="moveMusicBy(scope.$index, -1)">
                    <svg viewBox="0 0 10 10" width="9" height="9" fill="currentColor" aria-hidden="true">
                      <path d="M5 2.2 8.4 7H1.6z"></path>
                    </svg>
                  </button>
                  <button type="button" class="sort-btn" title="下移"
                          :disabled="scope.$index === musicList.length - 1"
                          @click="moveMusicBy(scope.$index, 1)">
                    <svg viewBox="0 0 10 10" width="9" height="9" fill="currentColor" aria-hidden="true">
                      <path d="M5 7.8 1.6 3h6.8z"></path>
                    </svg>
                  </button>
                </span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="186" align="center">
            <template #default="scope">
              <el-button type="text" @click="togglePreview(scope.row)">
                {{preview.id === scope.row.id && previewPlaying ? '暂停' : '试听'}}
              </el-button>
              <el-button type="text" icon="Edit" @click="openMusicForm(scope.row)">编辑</el-button>
              <el-button type="text" icon="Delete" style="color: var(--orangeRed)"
                         @click="removeMusic(scope.row)">删除</el-button>
            </template>
          </el-table-column>
          <template #empty>
            <div class="table-empty">
              <p>{{emptyText}}</p>
              <el-button v-if="!hasQuery" size="small" type="primary" plain
                         @click="openMusicForm()">添加第一首歌曲</el-button>
            </div>
          </template>
        </el-table>
        <div v-if="loading" class="table-loading">
          <span class="loading-spinner"></span>
          <span>加载中…</span>
        </div>
      </div>

      <div class="pagination" v-if="pagination.total > 0">
        <el-pagination background
                       layout="total, sizes, prev, pager, next"
                       :current-page="pagination.current"
                       :page-size="pagination.size"
                       :page-sizes="[10, 20, 50, 100]"
                       :total="pagination.total"
                       @current-change="pageMusic"
                       @size-change="changeMusicSize"></el-pagination>
      </div>
    </div>

    <!-- ==================== 歌单管理 ==================== -->
    <div v-show="tab === 'playlist'">
      <div class="handle-box toolbar">
        <el-button type="primary" @click="openPlaylistForm()">添加歌单</el-button>
        <el-button v-if="playlistSortDirty" type="primary" plain :loading="playlistSortSaving"
                   @click="savePlaylistSort()">保存排序</el-button>
        <el-button v-if="playlistSortDirty" @click="resetPlaylistSort()">撤销</el-button>
        <span v-if="playlistSortDirty" class="toolbar-hint">顺序已调整，点「保存排序」后生效</span>
      </div>

      <div v-if="playlistError" class="inline-error">
        <span>{{playlistError}}</span>
        <el-button size="small" @click="getPlaylists()">重新加载</el-button>
      </div>

      <div class="table-wrap">
        <el-table :data="playlists" border class="table" header-cell-class-name="table-header">
          <el-table-column label="歌单名称" min-width="220">
            <template #default="scope">
              <span class="playlist-name" :title="scope.row.name">{{scope.row.name}}</span>
            </template>
          </el-table-column>
          <el-table-column label="歌曲数" width="100" align="center">
            <template #default="scope">
              <span class="time-text">{{musicCountText(scope.row)}}</span>
            </template>
          </el-table-column>
          <el-table-column label="排序" width="128" align="center">
            <template #default="scope">
              <div class="sort-cell">
                <span class="sort-value">{{sortText(scope.row.sort)}}</span>
                <span class="sort-actions">
                  <button type="button" class="sort-btn" title="上移" :disabled="scope.$index === 0"
                          @click="movePlaylistBy(scope.$index, -1)">
                    <svg viewBox="0 0 10 10" width="9" height="9" fill="currentColor" aria-hidden="true">
                      <path d="M5 2.2 8.4 7H1.6z"></path>
                    </svg>
                  </button>
                  <button type="button" class="sort-btn" title="下移"
                          :disabled="scope.$index === playlists.length - 1"
                          @click="movePlaylistBy(scope.$index, 1)">
                    <svg viewBox="0 0 10 10" width="9" height="9" fill="currentColor" aria-hidden="true">
                      <path d="M5 7.8 1.6 3h6.8z"></path>
                    </svg>
                  </button>
                </span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="160" align="center">
            <template #default="scope">
              <el-button type="text" icon="Edit" @click="openPlaylistForm(scope.row)">编辑</el-button>
              <el-button type="text" icon="Delete" style="color: var(--orangeRed)"
                         @click="removePlaylist(scope.row)">删除</el-button>
            </template>
          </el-table-column>
          <template #empty>
            <div class="table-empty">
              <p>还没有歌单，先建一个歌单把歌曲归类起来</p>
              <el-button size="small" type="primary" plain @click="openPlaylistForm()">添加歌单</el-button>
            </div>
          </template>
        </el-table>
        <div v-if="playlistLoading" class="table-loading">
          <span class="loading-spinner"></span>
          <span>加载中…</span>
        </div>
      </div>
    </div>

    <!-- ==================== 歌曲新增 / 编辑抽屉 ==================== -->
    <el-drawer class="music-drawer"
               v-model="drawerVisible"
               :title="form.id ? '编辑歌曲' : '新增歌曲'"
               size="480px"
               :close-on-click-modal="false"
               destroy-on-close
               @closed="resetForm()">
      <el-form :model="form" label-position="top" class="music-form">
        <el-form-item label="歌名" required>
          <el-input v-model="form.name" maxlength="100" placeholder="例如：晴天"></el-input>
        </el-form-item>
        <div class="form-row">
          <el-form-item label="歌手">
            <el-input v-model="form.artist" maxlength="100" placeholder="例如：周杰伦"></el-input>
          </el-form-item>
          <el-form-item label="专辑">
            <el-input v-model="form.album" maxlength="100" placeholder="例如：叶惠美"></el-input>
          </el-form-item>
        </div>
        <div class="form-row">
          <el-form-item label="所属歌单">
            <el-select v-model="form.playlistId" clearable placeholder="不归属任何歌单" style="width: 100%">
              <el-option v-for="item in playlists" :key="item.id" :label="item.name"
                         :value="item.id"></el-option>
            </el-select>
          </el-form-item>
          <el-form-item label="排序">
            <el-input-number v-model="form.sort" :min="0" :step="1" :precision="0"
                             style="width: 100%"></el-input-number>
          </el-form-item>
        </div>

        <el-form-item label="封面">
          <div class="cover-row">
            <div class="cover-box" :class="{ 'is-empty': !form.cover }" @click="pickCover()">
              <img v-if="form.cover" class="cover-img" :src="form.cover" alt="封面预览"
                   @click.stop="previewCover(form.cover)">
              <span v-else class="cover-empty">+ 上传</span>
            </div>
            <div class="cover-meta">
              <div class="upload-actions">
                <el-button size="small" :loading="coverUpload.uploading" @click="pickCover()">
                  {{form.cover ? '更换封面' : '选择图片'}}
                </el-button>
                <el-button v-if="form.cover" size="small" type="text"
                           @click="form.cover = ''">移除</el-button>
              </div>
              <p class="form-tip">支持 JPG / PNG / WebP，建议 1:1 方形图，不超过 5MB。</p>
              <div v-if="coverUpload.uploading" class="progress">
                <div class="progress-track">
                  <div class="progress-fill" :style="{ width: coverUpload.percent + '%' }"></div>
                </div>
                <span class="progress-text">{{coverUpload.percent}}%</span>
              </div>
            </div>
          </div>
          <input ref="coverInput" type="file" class="native-file" accept="image/*" @change="onCoverPicked">
        </el-form-item>

        <el-form-item label="音频文件" required>
          <div v-if="form.url" class="audio-row">
            <span class="audio-file" :title="form.url">{{audioFileName}}</span>
            <a class="link-btn" :href="form.url" target="_blank" rel="noopener">打开</a>
          </div>
          <div class="upload-actions">
            <el-button size="small" :loading="audioUpload.uploading" @click="pickAudio()">
              {{form.url ? '更换音频' : '选择音频文件'}}
            </el-button>
          </div>
          <p class="form-tip">支持 mp3 / flac / wav / m4a / aac / ogg，单个文件不超过 200MB；保存时自动读取时长。</p>
          <div v-if="audioUpload.uploading" class="progress">
            <div class="progress-track">
              <div class="progress-fill" :style="{ width: audioUpload.percent + '%' }"></div>
            </div>
            <span class="progress-text">{{audioUpload.percent}}%</span>
          </div>
          <input ref="audioInput" type="file" class="native-file" :accept="audioAccept" @change="onAudioPicked">
        </el-form-item>

        <el-form-item label="歌词（LRC）">
          <el-input v-model="form.lyrics" type="textarea" :rows="8"
                    placeholder="每行一句歌词，可带时间标签，例如：[00:12.50]故事的小黄花&#10;时间标签可省略，前台会自动降级为逐行展示"></el-input>
        </el-form-item>
      </el-form>

      <div class="drawer-footer">
        <el-button @click="closeDrawer()">取 消</el-button>
        <el-button type="primary" :loading="saving" :disabled="coverUpload.uploading || audioUpload.uploading"
                   @click="saveMusic()">保 存</el-button>
      </div>
    </el-drawer>

    <!-- ==================== 歌单新增 / 编辑弹窗 ==================== -->
    <el-dialog class="admin-dialog"
               :title="playlistForm.id ? '编辑歌单' : '新增歌单'"
               v-model="playlistDialogVisible"
               width="440px"
               :close-on-click-modal="false"
               destroy-on-close>
      <el-form :model="playlistForm" label-position="top" class="music-form">
        <el-form-item label="歌单名称" required>
          <el-input v-model="playlistForm.name" maxlength="60" placeholder="例如：深夜循环"
                    @keyup.enter="savePlaylist()"></el-input>
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="playlistForm.sort" :min="0" :step="1" :precision="0"
                           style="width: 100%"></el-input-number>
          <p class="form-tip">数字越小越靠前；也可以在歌单列表里用上移 / 下移调整。</p>
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="playlistDialogVisible = false">取 消</el-button>
          <el-button type="primary" :loading="playlistSaving" @click="savePlaylist()">保 存</el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script>
  // 音频上传限制：与后端约定保持一致（类型 / 大小）
  const AUDIO_EXTENSIONS = ["mp3", "flac", "wav", "m4a", "aac", "ogg"];
  const AUDIO_MAX_SIZE = 200 * 1024 * 1024;
  // 封面只接受常见位图，体积上限与相片管理保持一致
  const COVER_EXTENSIONS = ["jpg", "jpeg", "png", "webp", "gif"];
  const COVER_MAX_SIZE = 5 * 1024 * 1024;

  export default {
    name: "MusicListView",
    data() {
      return {
        // 当前子页：歌曲 / 歌单
        tab: "music",
        // 歌曲列表
        musicList: [],
        loading: false,
        loadError: "",
        keyword: "",
        playlistFilter: "",
        pagination: {
          current: 1,
          size: 10,
          total: 0
        },
        // 排序：本地调整后置脏，保存时才写回后端
        sortDirty: false,
        sortSaving: false,
        dragIndex: -1,
        dropIndex: -1,
        // 页面内试听
        preview: {
          id: null,
          name: "",
          artist: "",
          url: ""
        },
        previewPlaying: false,
        previewCurrent: 0,
        previewDuration: 0,
        // 歌曲表单
        drawerVisible: false,
        saving: false,
        form: this.emptyForm(),
        coverUpload: {
          uploading: false,
          percent: 0
        },
        audioUpload: {
          uploading: false,
          percent: 0
        },
        audioAccept: AUDIO_EXTENSIONS.map(ext => "." + ext).join(","),
        // 歌单
        playlists: [],
        playlistLoading: false,
        playlistError: "",
        playlistSortDirty: false,
        playlistSortSaving: false,
        playlistDialogVisible: false,
        playlistSaving: false,
        playlistForm: this.emptyPlaylistForm()
      }
    },
    computed: {
      hasQuery() {
        return String(this.keyword || "").trim() !== "" || !this.isFilterEmpty(this.playlistFilter);
      },
      emptyText() {
        const keyword = String(this.keyword || "").trim();
        if (keyword !== "") {
          return "没有匹配的歌曲，换个关键词再试试";
        }
        if (!this.isFilterEmpty(this.playlistFilter)) {
          return "这个歌单还没有歌曲";
        }
        return "曲库还没有歌曲，先添加一首吧";
      },
      previewPercent() {
        if (!this.previewDuration) {
          return 0;
        }
        return Math.min(100, this.previewCurrent / this.previewDuration * 100);
      },
      audioFileName() {
        const url = String(this.form.url || "");
        if (url === "") {
          return "";
        }
        const name = url.split("?")[0].split("/").pop();
        try {
          return decodeURIComponent(name) || url;
        } catch (e) {
          // 文件名不是合法编码时退回原始地址
          return name || url;
        }
      }
    },
    created() {
      this.getPlaylists();
      this.getMusic();
    },
    beforeUnmount() {
      this.stopPreview();
    },
    methods: {
      emptyForm() {
        return {
          id: null,
          name: "",
          artist: "",
          album: "",
          cover: "",
          url: "",
          lyrics: "",
          sort: 0,
          duration: null,
          playlistId: ""
        }
      },
      emptyPlaylistForm() {
        return {
          id: null,
          name: "",
          sort: 0
        }
      },
      isFilterEmpty(value) {
        return value === "" || value === null || value === undefined;
      },
      // ---------------- 歌曲列表 ----------------

      getMusic() {
        this.loading = true;
        this.loadError = "";
        const params = {
          pageNum: this.pagination.current,
          pageSize: this.pagination.size
        };
        const keyword = String(this.keyword || "").trim();
        if (keyword !== "") {
          params.keyword = keyword;
        }
        if (!this.isFilterEmpty(this.playlistFilter)) {
          params.playlistId = this.playlistFilter;
        }
        this.$http.get(this.$constant.baseURL + "/webInfo/admin/listMusic", params, true)
          .then((res) => {
            this.applyMusicResult(res.data);
          })
          .catch((error) => {
            this.musicList = [];
            this.pagination.total = 0;
            this.loadError = (error && error.message) || "歌曲列表加载失败，请稍后重试";
          })
          .then(() => {
            this.loading = false;
          });
      },
      applyMusicResult(data) {
        let records = [];
        let total = 0;
        if (Array.isArray(data)) {
          // 后端未做分页时直接返回数组，此时按全量展示
          records = data;
          total = data.length;
        } else if (data) {
          records = data.records || data.list || data.rows || [];
          total = Number(data.total);
          if (!isFinite(total)) {
            total = records.length;
          }
        }
        this.musicList = records;
        this.pagination.total = total;
        this.sortDirty = false;
      },
      searchMusic() {
        this.pagination.current = 1;
        this.getMusic();
      },
      pageMusic(current) {
        this.pagination.current = current;
        this.getMusic();
      },
      changeMusicSize(size) {
        this.pagination.size = size;
        this.pagination.current = 1;
        this.getMusic();
      },
      sortText(value) {
        return value === null || value === undefined || value === "" ? "—" : value;
      },
      formatDuration(value) {
        if (value === null || value === undefined || value === "") {
          return "—";
        }
        if (typeof value === "string" && /^\d{1,2}:\d{1,2}(:\d{1,2})?$/.test(value.trim())) {
          return value.trim();
        }
        const seconds = Number(value);
        if (!isFinite(seconds) || seconds <= 0) {
          return "—";
        }
        return this.formatClock(seconds);
      },
      formatClock(value) {
        const seconds = Number(value);
        if (!isFinite(seconds) || seconds <= 0) {
          return "0:00";
        }
        const total = Math.round(seconds);
        const minutes = Math.floor(total / 60);
        const rest = total % 60;
        return minutes + ":" + (rest < 10 ? "0" + rest : rest);
      },
      previewCover(url) {
        // 封面预览走站内轻量预览层，不用会铺满整页的图片查看器
        this.$common.previewImage(url);
      },

      // ---------------- 页面内试听 ----------------

      togglePreview(row) {
        if (!row.url) {
          this.$message({
            message: "这首歌还没有音频地址！",
            type: "warning"
          });
          return;
        }
        const audio = this.$refs.previewAudio;
        if (!audio) {
          return;
        }
        if (this.preview.id === row.id) {
          if (audio.paused) {
            this.playPreviewAudio();
          } else {
            audio.pause();
          }
          return;
        }
        this.preview = {
          id: row.id,
          name: row.name,
          artist: row.artist,
          url: row.url
        };
        this.previewCurrent = 0;
        this.previewDuration = 0;
        audio.src = row.url;
        audio.currentTime = 0;
        this.playPreviewAudio();
      },
      togglePreviewPlay() {
        const audio = this.$refs.previewAudio;
        if (!audio) {
          return;
        }
        if (audio.paused) {
          this.playPreviewAudio();
        } else {
          audio.pause();
        }
      },
      playPreviewAudio() {
        const audio = this.$refs.previewAudio;
        if (!audio) {
          return;
        }
        const result = audio.play();
        if (result && typeof result.catch === "function") {
          result.catch(() => {
            this.previewPlaying = false;
            this.$message({
              message: "音频无法播放，请检查文件地址是否可访问",
              type: "warning"
            });
          });
        }
      },
      stopPreview() {
        const audio = this.$refs.previewAudio;
        if (audio) {
          audio.pause();
          audio.removeAttribute("src");
          audio.load();
        }
        this.preview = {
          id: null,
          name: "",
          artist: "",
          url: ""
        };
        this.previewPlaying = false;
        this.previewCurrent = 0;
        this.previewDuration = 0;
      },
      onPreviewTimeUpdate() {
        const audio = this.$refs.previewAudio;
        if (audio) {
          this.previewCurrent = audio.currentTime || 0;
        }
      },
      onPreviewLoaded() {
        const audio = this.$refs.previewAudio;
        if (audio && isFinite(audio.duration)) {
          this.previewDuration = audio.duration;
        }
      },
      onPreviewError() {
        if (!this.preview.id) {
          return;
        }
        this.$message({
          message: "音频加载失败，请检查文件是否可访问",
          type: "error"
        });
        this.stopPreview();
      },

      // ---------------- 歌曲新增 / 编辑 ----------------

      openMusicForm(row) {
        if (row) {
          this.form = {
            id: row.id,
            name: row.name || "",
            artist: row.artist || "",
            album: row.album || "",
            cover: row.cover || "",
            url: row.url || "",
            lyrics: row.lyrics || "",
            sort: row.sort === null || row.sort === undefined ? 0 : Number(row.sort),
            duration: row.duration === null || row.duration === undefined ? null : row.duration,
            playlistId: this.isFilterEmpty(row.playlistId) ? "" : row.playlistId
          };
        } else {
          this.form = Object.assign(this.emptyForm(), {
            sort: this.nextMusicSort(),
            playlistId: this.isFilterEmpty(this.playlistFilter) ? "" : this.playlistFilter
          });
        }
        this.coverUpload = { uploading: false, percent: 0 };
        this.audioUpload = { uploading: false, percent: 0 };
        this.drawerVisible = true;
      },
      nextMusicSort() {
        let max = 0;
        this.musicList.forEach(item => {
          const value = Number(item.sort);
          if (isFinite(value) && value > max) {
            max = value;
          }
        });
        return max + 1;
      },
      closeDrawer() {
        this.drawerVisible = false;
      },
      resetForm() {
        this.form = this.emptyForm();
        this.saving = false;
        this.coverUpload = { uploading: false, percent: 0 };
        this.audioUpload = { uploading: false, percent: 0 };
      },
      pickCover() {
        if (this.coverUpload.uploading) {
          return;
        }
        const input = this.$refs.coverInput;
        if (input) {
          input.click();
        }
      },
      onCoverPicked(event) {
        const input = event.target;
        const file = input.files && input.files[0];
        // 清空 input，保证再次选择同一个文件也能触发 change
        input.value = "";
        if (!file) {
          return;
        }
        const ext = this.fileExtension(file.name);
        if (COVER_EXTENSIONS.indexOf(ext) === -1) {
          this.$message({
            message: "封面仅支持 JPG / PNG / WebP / GIF 图片！",
            type: "warning"
          });
          return;
        }
        if (file.size > COVER_MAX_SIZE) {
          this.$message({
            message: "封面图片不能超过 5MB！",
            type: "warning"
          });
          return;
        }
        this.uploadFile(file, "musicCover", this.coverUpload, (url) => {
          this.form.cover = url;
          this.$message({
            message: "封面上传成功",
            type: "success"
          });
        });
      },
      pickAudio() {
        if (this.audioUpload.uploading) {
          return;
        }
        const input = this.$refs.audioInput;
        if (input) {
          input.click();
        }
      },
      onAudioPicked(event) {
        const input = event.target;
        const file = input.files && input.files[0];
        input.value = "";
        if (!file) {
          return;
        }
        const ext = this.fileExtension(file.name);
        if (AUDIO_EXTENSIONS.indexOf(ext) === -1) {
          this.$message({
            message: "仅支持 mp3 / flac / wav / m4a / aac / ogg 格式的音频！",
            type: "warning"
          });
          return;
        }
        if (file.size > AUDIO_MAX_SIZE) {
          this.$message({
            message: "音频文件不能超过 200MB！",
            type: "warning"
          });
          return;
        }
        this.uploadFile(file, "musicUrl", this.audioUpload, (url) => {
          this.form.url = url;
          // 换了音频就清空旧时长，保存时按新文件重新读取
          this.form.duration = null;
          this.$message({
            message: "音频上传成功",
            type: "success"
          });
        });
      },
      fileExtension(name) {
        const value = String(name || "");
        const index = value.lastIndexOf(".");
        return index === -1 ? "" : value.substring(index + 1).toLowerCase();
      },
      uploadFile(file, type, state, done) {
        state.uploading = true;
        state.percent = 0;
        const formData = new FormData();
        formData.append("file", file);
        formData.append("type", type);
        this.$http.upload(this.$constant.baseURL + "/resource/upload?type=" + type, formData, true, {
          // 音频最大 200MB，关闭 axios 默认的 60s 超时（0 = 不限制）
          timeout: 0,
          onProgress: (event) => {
            const percent = Math.round(event.percent || 0);
            // 上传完成到服务端落盘之间还有等待，先用 99% 表示“即将完成”
            state.percent = percent >= 100 ? 99 : percent;
          }
        }).then((res) => {
          const url = res && res.data ? String(res.data) : "";
          if (url === "") {
            throw new Error("上传失败：接口未返回文件地址");
          }
          state.percent = 100;
          done(url);
        }).catch((error) => {
          this.$message({
            message: (error && error.message) || "上传失败，请稍后重试",
            type: "error"
          });
        }).then(() => {
          state.uploading = false;
        });
      },
      saveMusic() {
        if (String(this.form.name || "").trim() === "") {
          this.$message({
            message: "请填写歌名！",
            type: "warning"
          });
          return;
        }
        if (String(this.form.url || "").trim() === "") {
          this.$message({
            message: "请先上传音频文件！",
            type: "warning"
          });
          return;
        }
        if (this.coverUpload.uploading || this.audioUpload.uploading) {
          this.$message({
            message: "文件还在上传中，请稍候",
            type: "warning"
          });
          return;
        }
        this.saving = true;
        const durationEmpty = this.form.duration === null || this.form.duration === undefined || this.form.duration === "";
        if (!durationEmpty) {
          this.submitMusic(this.form.duration);
          return;
        }
        // 时长为空：读取音频元数据后一并提交；读不到（跨域 / 文件损坏）用空值提交，不阻断保存
        this.readAudioDuration(this.form.url).then((duration) => {
          this.submitMusic(duration);
        });
      },
      readAudioDuration(url) {
        return new Promise((resolve) => {
          if (!url) {
            resolve(null);
            return;
          }
          const audio = document.createElement("audio");
          let settled = false;
          let timer = null;
          const finish = (value) => {
            if (settled) {
              return;
            }
            settled = true;
            if (timer) {
              clearTimeout(timer);
            }
            audio.removeAttribute("src");
            resolve(value);
          };
          // 读取元数据失败或迟迟没有响应时，10 秒后放行保存
          timer = setTimeout(() => finish(null), 10000);
          audio.preload = "metadata";
          audio.addEventListener("loadedmetadata", () => {
            const seconds = Number(audio.duration);
            finish(isFinite(seconds) && seconds > 0 ? Math.round(seconds) : null);
          });
          audio.addEventListener("error", () => finish(null));
          audio.src = url;
        });
      },
      submitMusic(duration) {
        if (!this.saving) {
          // 等待读取音频时长期间抽屉被关闭，放弃这次提交
          return;
        }
        const data = {
          id: this.form.id || null,
          name: String(this.form.name || "").trim(),
          artist: String(this.form.artist || "").trim(),
          album: String(this.form.album || "").trim(),
          cover: this.form.cover || "",
          url: String(this.form.url || "").trim(),
          lyrics: this.form.lyrics || "",
          sort: this.normalizeSortValue(this.form.sort, 0),
          playlistId: this.isFilterEmpty(this.form.playlistId) ? null : this.form.playlistId,
          duration: duration === null || duration === undefined || duration === "" ? null : Number(duration)
        };
        const url = data.id ? "/webInfo/updateMusic" : "/webInfo/saveMusic";
        this.$http.post(this.$constant.baseURL + url, data, true)
          .then(() => {
            this.saving = false;
            this.closeDrawer();
            this.getMusic();
            // 歌单里的歌曲数可能变化，顺手刷新
            this.getPlaylists();
            this.$message({
              message: "保存成功！",
              type: "success"
            });
          })
          .catch((error) => {
            this.saving = false;
            this.$message({
              message: error.message,
              type: "error"
            });
          });
      },
      normalizeSortValue(value, fallback) {
        const number = Number(value);
        return isFinite(number) ? Math.trunc(number) : fallback;
      },
      removeMusic(row) {
        this.$confirm("确认删除《" + row.name + "》？删除后前台播放器将不再展示这首歌曲。", "提示", {
          confirmButtonText: "确定",
          cancelButtonText: "取消",
          type: "warning",
          center: true
        }).then(() => {
          this.$http.get(this.$constant.baseURL + "/webInfo/deleteMusic", { id: row.id }, true)
            .then(() => {
              if (this.preview.id === row.id) {
                this.stopPreview();
              }
              // 删掉当前页最后一条时回到上一页，避免停在空页
              if (this.musicList.length === 1 && this.pagination.current > 1) {
                this.pagination.current -= 1;
              }
              this.getMusic();
              this.getPlaylists();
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
          // 取消删除不做任何提示
        });
      },

      // ---------------- 歌曲排序 ----------------

      moveMusic(from, to) {
        if (from === to || from < 0 || to < 0 || from >= this.musicList.length || to >= this.musicList.length) {
          return;
        }
        const list = this.musicList.slice();
        const moved = list.splice(from, 1)[0];
        list.splice(to, 0, moved);
        this.musicList = list;
        this.sortDirty = true;
      },
      moveMusicBy(index, delta) {
        this.moveMusic(index, index + delta);
      },
      resetMusicSort() {
        this.getMusic();
      },
      onRowDragStart(index, event) {
        this.dragIndex = index;
        this.dropIndex = index;
        if (event && event.dataTransfer) {
          event.dataTransfer.effectAllowed = "move";
          try {
            event.dataTransfer.setData("text/plain", String(index));
          } catch (e) {
            // 少数浏览器不允许写入自定义数据，拖拽仍然可用
          }
        }
      },
      rowIndexFromEvent(event) {
        const target = event && event.target;
        const row = target && target.closest ? target.closest("tr.el-table__row") : null;
        if (!row || !row.parentNode) {
          return -1;
        }
        return Array.prototype.indexOf.call(row.parentNode.querySelectorAll("tr.el-table__row"), row);
      },
      onRowDragOver(event) {
        if (this.dragIndex < 0) {
          return;
        }
        const index = this.rowIndexFromEvent(event);
        if (index < 0) {
          return;
        }
        event.preventDefault();
        if (event.dataTransfer) {
          event.dataTransfer.dropEffect = "move";
        }
        this.dropIndex = index;
      },
      onRowDrop(event) {
        if (this.dragIndex < 0) {
          return;
        }
        const index = this.rowIndexFromEvent(event);
        if (index >= 0) {
          event.preventDefault();
          this.moveMusic(this.dragIndex, index);
        }
        this.onRowDragEnd();
      },
      onRowDragEnd() {
        this.dragIndex = -1;
        this.dropIndex = -1;
      },
      musicRowClass(scope) {
        const classes = [];
        if (this.dragIndex === scope.rowIndex) {
          classes.push("is-dragging");
        }
        if (this.dropIndex === scope.rowIndex && this.dragIndex !== scope.rowIndex) {
          classes.push("is-drop-target");
        }
        return classes.join(" ");
      },
      buildMusicSortPayload() {
        // 复用当前页已有的排序值，避免把其它页歌曲的排序位顶掉
        const slots = [];
        this.musicList.forEach(item => {
          const value = Number(item.sort);
          if (isFinite(value)) {
            slots.push(value);
          }
        });
        slots.sort((left, right) => left - right);
        let reuseSlots = slots.length === this.musicList.length;
        if (reuseSlots) {
          for (let i = 1; i < slots.length; i++) {
            if (slots[i] === slots[i - 1]) {
              // 排序值重复时无法复用，退回按页内顺序重新编号
              reuseSlots = false;
              break;
            }
          }
        }
        const pageStart = (this.pagination.current - 1) * this.pagination.size + 1;
        return this.musicList.map((item, index) => ({
          id: item.id,
          sort: reuseSlots ? slots[index] : pageStart + index
        }));
      },
      saveMusicSort() {
        if (this.sortSaving) {
          return;
        }
        const payload = this.buildMusicSortPayload();
        this.sortSaving = true;
        this.$http.post(this.$constant.baseURL + "/webInfo/sortMusic", payload, true)
          .then(() => {
            this.sortSaving = false;
            this.sortDirty = false;
            this.getMusic();
            this.$message({
              message: "排序已保存",
              type: "success"
            });
          })
          .catch(() => {
            // 批量排序接口不可用时回退为逐个 updateMusic
            this.fallbackMusicSort(payload);
          });
      },
      fallbackMusicSort(payload) {
        let chain = Promise.resolve();
        payload.forEach(item => {
          chain = chain.then(() => {
            const row = this.musicList.find(music => music.id === item.id);
            return this.$http.post(this.$constant.baseURL + "/webInfo/updateMusic",
              this.musicRowPayload(row, item.sort), true);
          });
        });
        chain.then(() => {
          this.sortSaving = false;
          this.sortDirty = false;
          this.getMusic();
          this.$message({
            message: "排序已保存（逐个更新）",
            type: "success"
          });
        }).catch((error) => {
          this.sortSaving = false;
          this.$message({
            message: (error && error.message) || "排序保存失败",
            type: "error"
          });
          this.getMusic();
        });
      },
      musicRowPayload(row, sort) {
        // updateMusic 会校验歌名与播放地址，回退时要带齐整行字段
        return {
          id: row.id,
          name: row.name,
          artist: row.artist,
          album: row.album,
          cover: row.cover,
          url: row.url,
          lyrics: row.lyrics,
          duration: row.duration,
          playlistId: row.playlistId,
          sort: sort
        };
      },

      // ---------------- 歌单 ----------------

      getPlaylists() {
        this.playlistLoading = true;
        this.playlistError = "";
        this.$http.get(this.$constant.baseURL + "/webInfo/listPlaylists", {}, true)
          .then((res) => {
            this.applyPlaylists(res.data);
          })
          .catch((error) => {
            this.playlists = [];
            this.playlistError = (error && error.message) || "歌单列表加载失败，请稍后重试";
          })
          .then(() => {
            this.playlistLoading = false;
          });
      },
      applyPlaylists(data) {
        let list = [];
        if (Array.isArray(data)) {
          list = data;
        } else if (data) {
          list = data.records || data.list || data.rows || [];
        }
        this.playlists = list.slice().sort((left, right) => {
          const leftSort = Number(left.sort);
          const rightSort = Number(right.sort);
          if (isFinite(leftSort) && isFinite(rightSort) && leftSort !== rightSort) {
            return leftSort - rightSort;
          }
          return Number(left.id) - Number(right.id);
        });
        this.playlistSortDirty = false;
      },
      playlistName(playlistId) {
        if (this.isFilterEmpty(playlistId)) {
          return "";
        }
        const target = this.playlists.find(item => String(item.id) === String(playlistId));
        return target ? target.name : "已删除的歌单";
      },
      musicCountText(playlist) {
        let count = playlist.musicCount;
        if (count === null || count === undefined) {
          count = playlist.songCount;
        }
        if (count === null || count === undefined) {
          count = playlist.count;
        }
        return count === null || count === undefined || count === "" ? "—" : count;
      },
      openPlaylistForm(playlist) {
        if (playlist) {
          this.playlistForm = {
            id: playlist.id,
            name: playlist.name || "",
            sort: playlist.sort === null || playlist.sort === undefined ? 0 : Number(playlist.sort)
          };
        } else {
          this.playlistForm = {
            id: null,
            name: "",
            sort: this.nextPlaylistSort()
          };
        }
        this.playlistDialogVisible = true;
      },
      nextPlaylistSort() {
        let max = 0;
        this.playlists.forEach(item => {
          const value = Number(item.sort);
          if (isFinite(value) && value > max) {
            max = value;
          }
        });
        return max + 1;
      },
      savePlaylist() {
        const name = String(this.playlistForm.name || "").trim();
        if (name === "") {
          this.$message({
            message: "请填写歌单名称！",
            type: "warning"
          });
          return;
        }
        if (this.playlistSaving) {
          return;
        }
        this.playlistSaving = true;
        const data = {
          id: this.playlistForm.id || null,
          name: name,
          sort: this.normalizeSortValue(this.playlistForm.sort, 0)
        };
        const url = data.id ? "/webInfo/updatePlaylist" : "/webInfo/savePlaylist";
        this.$http.post(this.$constant.baseURL + url, data, true)
          .then(() => {
            this.playlistSaving = false;
            this.playlistDialogVisible = false;
            this.getPlaylists();
            this.$message({
              message: "歌单已保存",
              type: "success"
            });
          })
          .catch((error) => {
            this.playlistSaving = false;
            this.$message({
              message: error.message,
              type: "error"
            });
          });
      },
      removePlaylist(playlist) {
        this.$confirm("删除歌单《" + playlist.name + "》？歌单内的歌曲不会被删除，只是移出该歌单。", "提示", {
          confirmButtonText: "确定删除",
          cancelButtonText: "取消",
          type: "warning",
          center: true
        }).then(() => {
          this.$http.get(this.$constant.baseURL + "/webInfo/deletePlaylist", { id: playlist.id }, true)
            .then(() => {
              if (String(this.playlistFilter) === String(playlist.id)) {
                this.playlistFilter = "";
                this.pagination.current = 1;
              }
              this.getPlaylists();
              this.getMusic();
              this.$message({
                message: "歌单已删除，歌曲保留在曲库中",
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
          // 取消删除不做任何提示
        });
      },
      movePlaylistBy(index, delta) {
        const target = index + delta;
        if (target < 0 || target >= this.playlists.length) {
          return;
        }
        const list = this.playlists.slice();
        const moved = list.splice(index, 1)[0];
        list.splice(target, 0, moved);
        this.playlists = list;
        this.playlistSortDirty = true;
      },
      resetPlaylistSort() {
        this.getPlaylists();
      },
      savePlaylistSort() {
        if (this.playlistSortSaving) {
          return;
        }
        const payload = this.playlists.map((item, index) => ({
          id: item.id,
          sort: index + 1
        }));
        this.playlistSortSaving = true;
        this.$http.post(this.$constant.baseURL + "/webInfo/sortPlaylist", payload, true)
          .then(() => {
            this.playlistSortSaving = false;
            this.playlistSortDirty = false;
            this.getPlaylists();
            this.$message({
              message: "歌单排序已保存",
              type: "success"
            });
          })
          .catch((error) => {
            this.playlistSortSaving = false;
            this.$message({
              message: error.message,
              type: "error"
            });
          });
      }
    }
  }
</script>

<style scoped>
  .handle-box.toolbar {
    gap: 10px;
  }

  .toolbar-select {
    width: 168px;
  }

  .toolbar-search {
    width: 240px;
  }

  .toolbar-hint {
    font-size: 12px;
    color: var(--admin-text-secondary);
  }

  /* ---------------- 列表 ---------------- */

  .table-wrap {
    position: relative;
  }

  .table-loading {
    position: absolute;
    inset: 0;
    z-index: 2;
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    border-radius: 12px;
    background: rgba(255, 255, 255, 0.72);
    font-size: 13px;
    color: var(--admin-text-secondary);
  }

  html.dark .table-loading {
    background: rgba(20, 20, 20, 0.72);
  }

  .loading-spinner {
    width: 14px;
    height: 14px;
    border: 2px solid var(--admin-border);
    border-top-color: var(--admin-primary);
    border-radius: 50%;
    animation: table-spin 0.8s linear infinite;
  }

  @keyframes table-spin {
    to {
      transform: rotate(360deg);
    }
  }

  .inline-error {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    margin-bottom: 12px;
    padding: 10px 14px;
    border: 1px solid #f5c2c0;
    border-radius: 10px;
    background: var(--admin-danger-bg, #fef2f2);
    font-size: 13px;
    color: #b42318;
  }

  html.dark .inline-error {
    border-color: #5a2a2a;
    color: #fca5a5;
  }

  .table-empty {
    padding: 26px 0;
    text-align: center;
  }

  .table-empty p {
    margin: 0 0 12px;
    font-size: 13px;
    color: var(--admin-text-secondary);
  }

  .table-td-thumb {
    display: block;
    margin: auto;
    width: 44px;
    height: 44px;
    border-radius: 8px;
  }

  .table-td-thumb--preview {
    cursor: zoom-in;
  }

  .empty-text {
    color: var(--admin-text-secondary);
  }

  .song-cell {
    display: flex;
    align-items: center;
    gap: 6px;
    min-width: 0;
  }

  .song-name {
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
    font-weight: 500;
    color: var(--admin-text);
  }

  .song-flag {
    flex-shrink: 0;
    padding: 0 5px;
    border-radius: 4px;
    background: rgba(76, 111, 255, 0.1);
    font-size: 10px;
    line-height: 16px;
    color: #4c6fff;
  }

  html.dark .song-flag {
    background: rgba(76, 111, 255, 0.18);
    color: #9db0ff;
  }

  .playlist-cell,
  .playlist-name {
    color: var(--admin-text-soft);
  }

  .playlist-name {
    font-weight: 500;
    color: var(--admin-text);
  }

  .time-text {
    font-size: 13px;
    font-variant-numeric: tabular-nums;
    color: var(--admin-text-secondary);
  }

  /* ---------------- 排序 ---------------- */

  .sort-cell {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 6px;
  }

  .drag-handle {
    display: inline-flex;
    align-items: center;
    color: var(--admin-text-secondary);
    opacity: 0.5;
    cursor: grab;
    transition: opacity 0.18s ease, color 0.18s ease;
  }

  .drag-handle:hover {
    opacity: 1;
    color: var(--admin-primary);
  }

  .sort-value {
    min-width: 18px;
    font-variant-numeric: tabular-nums;
    color: var(--admin-text-soft);
  }

  .sort-actions {
    display: inline-flex;
    flex-direction: column;
    gap: 2px;
  }

  .sort-btn {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 18px;
    height: 14px;
    padding: 0;
    border: none;
    border-radius: 4px;
    background: transparent;
    color: var(--admin-text-secondary);
    cursor: pointer;
    transition: background-color 0.18s ease, color 0.18s ease;
  }

  .sort-btn:hover:not(:disabled) {
    background: var(--admin-hover);
    color: var(--admin-primary);
  }

  .sort-btn:disabled {
    opacity: 0.3;
    cursor: not-allowed;
  }

  :deep(.el-table__row.is-dragging) {
    opacity: 0.55;
  }

  :deep(.el-table__row.is-drop-target > td.el-table__cell) {
    background: var(--admin-table-row-hover, #f7f9ff);
  }

  /* ---------------- 试听条 ---------------- */

  .preview-bar {
    display: flex;
    align-items: center;
    gap: 10px;
    margin: 0 0 12px;
    padding: 8px 12px;
    border: 1px solid var(--admin-border);
    border-radius: 10px;
    background: var(--admin-subtle);
  }

  .preview-play {
    display: flex;
    flex-shrink: 0;
    align-items: center;
    justify-content: center;
    width: 26px;
    height: 26px;
    padding: 0;
    border: none;
    border-radius: 50%;
    background: var(--admin-primary, #4c6fff);
    color: #fff;
    cursor: pointer;
  }

  .preview-meta {
    display: flex;
    align-items: baseline;
    gap: 8px;
    flex: 0 1 auto;
    min-width: 0;
  }

  .preview-name {
    max-width: 180px;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
    font-size: 13px;
    font-weight: 500;
    color: var(--admin-text);
  }

  .preview-artist {
    font-size: 12px;
    color: var(--admin-text-secondary);
  }

  .preview-progress {
    flex: 1;
    height: 4px;
    overflow: hidden;
    border-radius: 999px;
    background: var(--admin-border);
  }

  .preview-progress-fill {
    height: 100%;
    background: var(--admin-primary, #4c6fff);
    transition: width 0.15s linear;
  }

  .preview-time {
    font-size: 12px;
    font-variant-numeric: tabular-nums;
    color: var(--admin-text-secondary);
  }

  .preview-close {
    border: none;
    background: transparent;
    font-size: 16px;
    line-height: 1;
    color: var(--admin-text-secondary);
    cursor: pointer;
  }

  .preview-close:hover {
    color: var(--admin-primary);
  }

  /* ---------------- 表单 / 上传 ---------------- */

  .music-form :deep(.el-form-item__label) {
    padding-bottom: 6px;
    font-size: 13px;
    font-weight: 500;
    color: var(--admin-text-soft);
  }

  .form-row {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 0 14px;
  }

  .form-tip {
    margin: 6px 0 0;
    font-size: 12px;
    line-height: 1.6;
    color: var(--admin-text-secondary);
  }

  .cover-row {
    display: flex;
    gap: 14px;
    width: 100%;
  }

  .cover-box {
    display: flex;
    flex-shrink: 0;
    align-items: center;
    justify-content: center;
    width: 88px;
    height: 88px;
    overflow: hidden;
    border: 1px dashed var(--admin-border-strong, var(--admin-border));
    border-radius: 10px;
    background: var(--admin-subtle);
    cursor: pointer;
    transition: border-color 0.18s ease;
  }

  .cover-box:hover {
    border-color: var(--admin-primary, #4c6fff);
  }

  .cover-img {
    width: 100%;
    height: 100%;
    object-fit: cover;
    cursor: zoom-in;
  }

  .cover-empty {
    font-size: 12px;
    color: var(--admin-text-secondary);
  }

  .cover-meta {
    flex: 1;
    min-width: 0;
  }

  .upload-actions {
    display: flex;
    align-items: center;
    gap: 8px;
  }

  .progress {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-top: 8px;
  }

  .progress-track {
    flex: 1;
    height: 5px;
    overflow: hidden;
    border-radius: 999px;
    background: var(--admin-border);
  }

  .progress-fill {
    height: 100%;
    background: var(--admin-primary, #4c6fff);
    transition: width 0.2s ease;
  }

  .progress-text {
    font-size: 11px;
    font-variant-numeric: tabular-nums;
    color: var(--admin-text-secondary);
  }

  .audio-row {
    display: flex;
    align-items: center;
    gap: 10px;
    width: 100%;
    margin-bottom: 8px;
  }

  .audio-file {
    flex: 1;
    min-width: 0;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
    font-size: 13px;
    color: var(--admin-text);
  }

  .link-btn {
    font-size: 13px;
    color: var(--admin-primary, #4c6fff);
    text-decoration: none;
  }

  .native-file {
    display: none;
  }

  .drawer-footer {
    display: flex;
    justify-content: flex-end;
    gap: 10px;
    margin-top: 8px;
    padding-top: 16px;
    border-top: 1px solid var(--admin-border);
  }
</style>

<style>
  /* 抽屉 teleport 到 body，窄屏宽度只能在这里覆盖 */
  @media (max-width: 640px) {
    .music-drawer {
      width: 100% !important;
    }
  }
</style>
