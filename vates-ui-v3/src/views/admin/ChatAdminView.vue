<template>
  <div class="admin-card">
    <div class="admin-page-head">
      <h2>聊天室管理</h2>
      <p>维护聊天室房间与消息，并对房间成员做禁言、封禁、踢出处理。</p>
    </div>

    <!-- 概览：房间数 / 消息数 / 今日消息 / 在线人数 -->
    <div class="stat-grid">
      <div v-for="item in statCards" :key="item.key" class="stat-card">
        <span class="stat-label">{{item.label}}</span>
        <strong class="stat-value">{{statValue(item.key)}}</strong>
        <span class="stat-hint">{{item.hint}}</span>
      </div>
    </div>
    <div v-if="statsError" class="inline-error">
      <span>{{statsError}}</span>
      <el-button size="small" @click="getStats()">重新加载</el-button>
    </div>

    <div class="admin-tabbar">
      <button type="button" class="admin-tab" :class="{ 'is-active': tab === 'room' }"
              @click="tab = 'room'">
        房间
      </button>
      <button type="button" class="admin-tab" :class="{ 'is-active': tab === 'message' }"
              @click="switchTab('message')">
        消息
      </button>
      <button type="button" class="admin-tab" :class="{ 'is-active': tab === 'member' }"
              @click="switchTab('member')">
        成员
      </button>
    </div>

    <!-- ==================== 房间 ==================== -->
    <div v-show="tab === 'room'">
      <div class="handle-box toolbar">
        <el-input v-model="roomKeyword" class="toolbar-search" clearable placeholder="搜索房间名称"
                  @keyup.enter="searchRooms()" @clear="searchRooms()">
          <template #prefix>
            <el-icon><Search/></el-icon>
          </template>
        </el-input>
        <el-button @click="searchRooms()">搜索</el-button>
        <el-button type="primary" @click="openRoomForm()">新增房间</el-button>
      </div>

      <div v-if="roomError" class="inline-error">
        <span>{{roomError}}</span>
        <el-button size="small" @click="getRooms()">重新加载</el-button>
      </div>

      <div class="table-wrap">
        <el-table :data="rooms" border class="table" header-cell-class-name="table-header">
          <el-table-column label="房间名称" min-width="180">
            <template #default="scope">
              <span class="room-name" :title="scope.row.name">{{scope.row.name || '未命名房间'}}</span>
            </template>
          </el-table-column>
          <el-table-column label="简介" min-width="220">
            <template #default="scope">
              <span v-if="scope.row.description" class="desc-text" :title="scope.row.description">
                {{scope.row.description}}
              </span>
              <span v-else class="empty-text">—</span>
            </template>
          </el-table-column>
          <el-table-column label="成员数" width="90" align="center">
            <template #default="scope">
              <span class="num-text">{{numberText(scope.row.memberCount)}}</span>
            </template>
          </el-table-column>
          <el-table-column label="消息数" width="90" align="center">
            <template #default="scope">
              <span class="num-text">{{numberText(scope.row.messageCount)}}</span>
            </template>
          </el-table-column>
          <el-table-column label="创建时间" width="165" align="center">
            <template #default="scope">
              <span class="time-text">{{formatTime(scope.row.createTime)}}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="150" align="center">
            <template #default="scope">
              <el-button type="text" icon="Edit" @click="openRoomForm(scope.row)">编辑</el-button>
              <el-button type="text" icon="Delete" style="color: var(--orangeRed)"
                         @click="removeRoom(scope.row)">删除</el-button>
            </template>
          </el-table-column>
          <template #empty>
            <div class="table-empty">
              <p>{{roomKeyword ? '没有匹配的房间，换个关键词再试试' : '还没有聊天房间，先建一个吧'}}</p>
              <el-button v-if="!roomKeyword" size="small" type="primary" plain
                         @click="openRoomForm()">新增房间</el-button>
            </div>
          </template>
        </el-table>
        <div v-if="roomLoading" class="table-loading">
          <span class="loading-spinner"></span>
          <span>加载中…</span>
        </div>
      </div>

      <div class="pagination" v-if="roomPager.total > 0">
        <el-pagination background
                       layout="total, sizes, prev, pager, next"
                       :current-page="roomPager.current"
                       :page-size="roomPager.size"
                       :page-sizes="[10, 20, 50]"
                       :total="roomPager.total"
                       @current-change="pageRooms"
                       @size-change="changeRoomSize"></el-pagination>
      </div>
    </div>

    <!-- ==================== 消息 ==================== -->
    <div v-show="tab === 'message'">
      <div class="handle-box toolbar">
        <el-select v-model="messageRoomId" class="toolbar-select" placeholder="全部房间" clearable
                   @change="searchMessages()">
          <el-option v-for="item in roomOptions" :key="item.id" :label="item.name" :value="item.id"></el-option>
        </el-select>
        <el-input v-model="messageKeyword" class="toolbar-search" clearable placeholder="搜索消息内容 / 发送者"
                  @keyup.enter="searchMessages()" @clear="searchMessages()">
          <template #prefix>
            <el-icon><Search/></el-icon>
          </template>
        </el-input>
        <el-button @click="searchMessages()">搜索</el-button>
      </div>

      <div v-if="messageError" class="inline-error">
        <span>{{messageError}}</span>
        <el-button size="small" @click="getMessages()">重新加载</el-button>
      </div>

      <div class="table-wrap">
        <el-table :data="messages" border class="table" header-cell-class-name="table-header">
          <el-table-column label="房间" width="130" align="center">
            <template #default="scope">
              <span v-if="scope.row.roomName">{{scope.row.roomName}}</span>
              <span v-else class="empty-text">{{roomName(scope.row.roomId)}}</span>
            </template>
          </el-table-column>
          <el-table-column label="发送者" width="140" align="center">
            <template #default="scope">
              <span v-if="scope.row.userName">{{scope.row.userName}}</span>
              <span v-else-if="scope.row.userId" class="empty-text">#{{scope.row.userId}}</span>
              <span v-else class="empty-text">—</span>
            </template>
          </el-table-column>
          <el-table-column label="内容" min-width="260">
            <template #default="scope">
              <span class="message-text" :title="scope.row.content">{{scope.row.content}}</span>
            </template>
          </el-table-column>
          <el-table-column label="发送时间" width="165" align="center">
            <template #default="scope">
              <span class="time-text">{{formatTime(scope.row.createTime)}}</span>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="90" align="center">
            <template #default="scope">
              <el-tag v-if="scope.row.deleted" size="small" type="info">已删除</el-tag>
              <el-tag v-else size="small" type="success">正常</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="110" align="center">
            <template #default="scope">
              <el-button type="text" icon="Delete" style="color: var(--orangeRed)"
                         :disabled="scope.row.deleted" @click="removeMessage(scope.row)">删除</el-button>
            </template>
          </el-table-column>
          <template #empty>
            <div class="table-empty">
              <p>{{messageEmptyText}}</p>
            </div>
          </template>
        </el-table>
        <div v-if="messageLoading" class="table-loading">
          <span class="loading-spinner"></span>
          <span>加载中…</span>
        </div>
      </div>

      <div class="pagination" v-if="messagePager.total > 0">
        <el-pagination background
                       layout="total, sizes, prev, pager, next"
                       :current-page="messagePager.current"
                       :page-size="messagePager.size"
                       :page-sizes="[10, 20, 50]"
                       :total="messagePager.total"
                       @current-change="pageMessages"
                       @size-change="changeMessageSize"></el-pagination>
      </div>
    </div>

    <!-- ==================== 成员 ==================== -->
    <div v-show="tab === 'member'">
      <div class="handle-box toolbar">
        <el-select v-model="memberRoomId" class="toolbar-select" placeholder="选择房间" clearable
                   @change="getMembers()">
          <el-option v-for="item in roomOptions" :key="item.id" :label="item.name" :value="item.id"></el-option>
        </el-select>
        <el-select v-model="muteMinutes" class="toolbar-mute" placeholder="禁言时长">
          <el-option v-for="item in muteOptions" :key="item.value" :label="item.label"
                     :value="item.value"></el-option>
        </el-select>
        <el-button :disabled="!memberRoomId" @click="getMembers()">刷新</el-button>
        <span class="toolbar-hint">禁言时长用于「禁言」按钮，解除与封禁不受影响。</span>
      </div>

      <div v-if="memberError" class="inline-error">
        <span>{{memberError}}</span>
        <el-button size="small" :disabled="!memberRoomId" @click="getMembers()">重新加载</el-button>
      </div>

      <div class="table-wrap">
        <el-table :data="members" border class="table" header-cell-class-name="table-header">
          <el-table-column label="成员" min-width="170">
            <template #default="scope">
              <div class="member-cell">
                <span class="member-name">{{memberName(scope.row)}}</span>
                <span v-if="scope.row.userId" class="member-id">#{{scope.row.userId}}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="角色" width="100" align="center">
            <template #default="scope">
              <el-tag size="small" :type="roleType(scope.row)">{{roleText(scope.row)}}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="状态" width="150" align="center">
            <template #default="scope">
              <el-tag v-if="isBanned(scope.row)" size="small" type="danger">已封禁</el-tag>
              <el-tag v-else-if="isMuted(scope.row)" size="small" type="warning">已禁言</el-tag>
              <el-tag v-else size="small" type="success">正常</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="加入时间" width="165" align="center">
            <template #default="scope">
              <span class="time-text">{{formatTime(scope.row.createTime || scope.row.joinTime)}}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="270" align="center">
            <template #default="scope">
              <el-button v-if="isMuted(scope.row)" type="text" :loading="isActing(scope.row, 'unmute')"
                         @click="memberAction('unmute', scope.row)">解除禁言</el-button>
              <el-button v-else type="text" :loading="isActing(scope.row, 'mute')"
                         @click="muteMember(scope.row)">禁言</el-button>
              <el-button v-if="isBanned(scope.row)" type="text" :loading="isActing(scope.row, 'unban')"
                         @click="memberAction('unban', scope.row)">解封</el-button>
              <el-button v-else type="text" style="color: var(--orangeRed)"
                         :loading="isActing(scope.row, 'ban')" @click="banMember(scope.row)">封禁</el-button>
              <el-button type="text" style="color: var(--orangeRed)"
                         :loading="isActing(scope.row, 'kick')" @click="kickMember(scope.row)">踢出</el-button>
            </template>
          </el-table-column>
          <template #empty>
            <div class="table-empty">
              <p>{{memberEmptyText}}</p>
            </div>
          </template>
        </el-table>
        <div v-if="memberLoading" class="table-loading">
          <span class="loading-spinner"></span>
          <span>加载中…</span>
        </div>
      </div>
    </div>

    <!-- ==================== 房间新增 / 编辑 ==================== -->
    <el-dialog class="admin-dialog"
               :title="roomForm.id ? '编辑房间' : '新增房间'"
               v-model="roomDialogVisible"
               width="480px"
               :close-on-click-modal="false"
               destroy-on-close>
      <el-form :model="roomForm" label-position="top" class="chat-form">
        <el-form-item label="房间名称" required>
          <el-input v-model="roomForm.name" maxlength="60" placeholder="例如：闲聊大厅"
                    @keyup.enter="saveRoom()"></el-input>
        </el-form-item>
        <el-form-item label="房间简介">
          <el-input v-model="roomForm.description" type="textarea" :rows="3" maxlength="300"
                    show-word-limit placeholder="一句话说明这个房间聊什么，可留空"></el-input>
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="roomDialogVisible = false">取 消</el-button>
          <el-button type="primary" :loading="roomSaving" @click="saveRoom()">保 存</el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script>
  // 禁言时长（分钟）：与后端约定 member/mute 的 minutes 字段
  const MUTE_OPTIONS = [
    { label: "10 分钟", value: 10 },
    { label: "1 小时", value: 60 },
    { label: "1 天", value: 1440 },
    { label: "7 天", value: 10080 }
  ];

  export default {
    name: "ChatAdminView",
    data() {
      return {
        tab: "room",
        // 概览
        stats: {},
        statsLoading: false,
        statsError: "",
        statCards: [
          { key: "roomCount", label: "房间数", hint: "当前聊天房间总数" },
          { key: "messageCount", label: "消息数", hint: "累计消息总数" },
          { key: "todayMessageCount", label: "今日消息", hint: "今天新增的消息" },
          { key: "onlineCount", label: "在线人数", hint: "当前在线成员" }
        ],
        // 房间
        rooms: [],
        roomLoading: false,
        roomError: "",
        roomKeyword: "",
        roomPager: { current: 1, size: 10, total: 0 },
        roomDialogVisible: false,
        roomSaving: false,
        roomForm: this.emptyRoomForm(),
        // 房间下拉（消息筛选 / 成员）
        roomOptions: [],
        // 消息
        messages: [],
        messageLoading: false,
        messageError: "",
        messageKeyword: "",
        messageRoomId: "",
        messagePager: { current: 1, size: 10, total: 0 },
        // 成员
        members: [],
        memberLoading: false,
        memberError: "",
        memberRoomId: "",
        muteMinutes: 60,
        muteOptions: MUTE_OPTIONS,
        // 正在执行操作的成员，形如 "12-mute"，避免整表按钮一起转圈
        actingKey: ""
      }
    },
    computed: {
      messageEmptyText() {
        const hasRoom = this.messageRoomId !== "" && this.messageRoomId !== null && this.messageRoomId !== undefined;
        if (this.messageKeyword && hasRoom) {
          return "当前房间没有匹配的消息，换个关键词或房间再试试";
        }
        if (this.messageKeyword) {
          return "没有匹配的消息，换个关键词再试试";
        }
        if (hasRoom) {
          return "这个房间还没有消息";
        }
        return "还没有聊天消息";
      },
      memberEmptyText() {
        if (!this.memberRoomId) {
          return "先在上方选择一个房间，再查看房间成员";
        }
        return "这个房间还没有成员";
      }
    },
    created() {
      this.getStats();
      this.getRooms();
      this.getRoomOptions();
    },
    methods: {
      emptyRoomForm() {
        return {
          id: null,
          name: "",
          description: ""
        }
      },
      // 统一的聊天室接口前缀
      chatUrl(path) {
        return this.$constant.baseURL + "/webInfo/chatAdmin" + path;
      },
      // ---------------- 概览 ----------------

      getStats() {
        this.statsLoading = true;
        this.statsError = "";
        this.$http.get(this.chatUrl("/stats"), {}, true)
          .then((res) => {
            this.stats = res.data || {};
          })
          .catch((error) => {
            this.stats = {};
            this.statsError = (error && error.message) || "聊天室概览加载失败，请稍后重试";
          })
          .then(() => {
            this.statsLoading = false;
          });
      },
      statValue(key) {
        if (this.statsLoading) {
          return "—";
        }
        const value = this.stats[key];
        return value === null || value === undefined || value === "" ? "—" : value;
      },

      // ---------------- 房间 ----------------

      getRooms() {
        this.roomLoading = true;
        this.roomError = "";
        const params = {
          pageNum: this.roomPager.current,
          pageSize: this.roomPager.size
        };
        const keyword = String(this.roomKeyword || "").trim();
        if (keyword !== "") {
          params.keyword = keyword;
        }
        this.$http.get(this.chatUrl("/rooms"), params, true)
          .then((res) => {
            const result = this.readPage(res.data);
            this.rooms = result.records.map(row => this.normalizeRoom(row));
            this.roomPager.total = result.total;
          })
          .catch((error) => {
            this.rooms = [];
            this.roomPager.total = 0;
            this.roomError = (error && error.message) || "房间列表加载失败，请稍后重试";
          })
          .then(() => {
            this.roomLoading = false;
          });
      },
      // 房间下拉与列表共用同一份数据源，单独取一页较大的结果
      getRoomOptions() {
        this.$http.get(this.chatUrl("/rooms"), { pageNum: 1, pageSize: 200 }, true)
          .then((res) => {
            const result = this.readPage(res.data);
            this.roomOptions = result.records.map(row => this.normalizeRoom(row));
            // 成员分区默认选中第一个房间，省去手动选择
            if (this.memberRoomId === "" && this.roomOptions.length > 0) {
              this.memberRoomId = this.roomOptions[0].id;
            }
          })
          .catch(() => {
            // 下拉失败不单独提示，房间列表本身会给出错误提示
          });
      },
      normalizeRoom(row) {
        return {
          id: row.id,
          name: row.name || row.title || "",
          description: row.description || row.introduction || row.desc || "",
          memberCount: row.memberCount !== undefined ? row.memberCount : row.memberNum,
          messageCount: row.messageCount !== undefined ? row.messageCount : row.messageNum,
          createTime: row.createTime
        };
      },
      readPage(data) {
        if (Array.isArray(data)) {
          return { records: data, total: data.length };
        }
        if (!data) {
          return { records: [], total: 0 };
        }
        const records = data.records || data.list || data.rows || [];
        let total = Number(data.total);
        if (!isFinite(total)) {
          total = records.length;
        }
        return { records: records, total: total };
      },
      searchRooms() {
        this.roomPager.current = 1;
        this.getRooms();
      },
      pageRooms(current) {
        this.roomPager.current = current;
        this.getRooms();
      },
      changeRoomSize(size) {
        this.roomPager.size = size;
        this.roomPager.current = 1;
        this.getRooms();
      },
      openRoomForm(row) {
        this.roomForm = row ? {
          id: row.id,
          name: row.name || "",
          description: row.description || ""
        } : this.emptyRoomForm();
        this.roomDialogVisible = true;
      },
      saveRoom() {
        const name = String(this.roomForm.name || "").trim();
        if (name === "") {
          this.$message({
            message: "请填写房间名称！",
            type: "warning"
          });
          return;
        }
        if (this.roomSaving) {
          return;
        }
        this.roomSaving = true;
        const data = {
          id: this.roomForm.id || null,
          name: name,
          description: String(this.roomForm.description || "").trim()
        };
        const url = data.id ? "/room/update" : "/room/save";
        this.$http.post(this.chatUrl(url), data, true)
          .then(() => {
            this.roomSaving = false;
            this.roomDialogVisible = false;
            this.getRooms();
            this.getRoomOptions();
            this.getStats();
            this.$message({
              message: "房间已保存",
              type: "success"
            });
          })
          .catch((error) => {
            this.roomSaving = false;
            this.$message({
              message: error.message,
              type: "error"
            });
          });
      },
      removeRoom(row) {
        this.$confirm("确认删除房间《" + (row.name || "未命名房间") + "》？删除后该房间的聊天消息将不再展示。",
          "提示", {
            confirmButtonText: "确定删除",
            cancelButtonText: "取消",
            type: "warning",
            center: true
          }).then(() => {
            this.$http.get(this.chatUrl("/room/delete"), { id: row.id }, true)
              .then(() => {
                if (String(this.messageRoomId) === String(row.id)) {
                  this.messageRoomId = "";
                  this.messagePager.current = 1;
                }
                if (String(this.memberRoomId) === String(row.id)) {
                  this.memberRoomId = "";
                  this.members = [];
                }
                if (this.rooms.length === 1 && this.roomPager.current > 1) {
                  this.roomPager.current -= 1;
                }
                this.getRooms();
                this.getRoomOptions();
                this.getStats();
                this.$message({
                  message: "房间已删除",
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
            // 取消删除不做提示
          });
      },

      // ---------------- 消息 ----------------

      getMessages() {
        this.messageLoading = true;
        this.messageError = "";
        const params = {
          pageNum: this.messagePager.current,
          pageSize: this.messagePager.size
        };
        const keyword = String(this.messageKeyword || "").trim();
        if (keyword !== "") {
          params.keyword = keyword;
        }
        if (this.messageRoomId !== "" && this.messageRoomId !== null && this.messageRoomId !== undefined) {
          params.roomId = this.messageRoomId;
        }
        this.$http.get(this.chatUrl("/messages"), params, true)
          .then((res) => {
            const result = this.readPage(res.data);
            this.messages = result.records.map(row => this.normalizeMessage(row));
            this.messagePager.total = result.total;
          })
          .catch((error) => {
            this.messages = [];
            this.messagePager.total = 0;
            this.messageError = (error && error.message) || "消息列表加载失败，请稍后重试";
          })
          .then(() => {
            this.messageLoading = false;
          });
      },
      normalizeMessage(row) {
        return {
          id: row.id,
          roomId: row.roomId,
          roomName: row.roomName || "",
          userId: row.userId,
          userName: row.userName || row.nickname || row.username || "",
          content: row.content !== undefined ? row.content : (row.message || row.text || ""),
          createTime: row.createTime,
          deleted: row.deleted === true || row.isDeleted === true
        };
      },
      searchMessages() {
        this.messagePager.current = 1;
        this.getMessages();
      },
      pageMessages(current) {
        this.messagePager.current = current;
        this.getMessages();
      },
      changeMessageSize(size) {
        this.messagePager.size = size;
        this.messagePager.current = 1;
        this.getMessages();
      },
      removeMessage(row) {
        this.$confirm("确认删除这条消息？删除后前台聊天室不再显示。", "提示", {
          confirmButtonText: "确定删除",
          cancelButtonText: "取消",
          type: "warning",
          center: true
        }).then(() => {
          this.$http.post(this.chatUrl("/message/delete"), {
            id: row.id,
            roomId: row.roomId
          }, true)
            .then(() => {
              this.getMessages();
              this.getStats();
              this.$message({
                message: "消息已删除",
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
          // 取消删除不做提示
        });
      },

      // ---------------- 成员 ----------------

      switchTab(tab) {
        this.tab = tab;
        if (tab === "message" && this.messages.length === 0) {
          this.getMessages();
        }
        if (tab === "member") {
          if (!this.memberRoomId && this.roomOptions.length > 0) {
            this.memberRoomId = this.roomOptions[0].id;
          }
          if (this.memberRoomId && this.members.length === 0) {
            this.getMembers();
          }
        }
      },
      getMembers() {
        if (!this.memberRoomId) {
          this.members = [];
          this.memberError = "";
          return;
        }
        this.memberLoading = true;
        this.memberError = "";
        this.$http.get(this.chatUrl("/members"), { roomId: this.memberRoomId }, true)
          .then((res) => {
            const result = this.readPage(res.data);
            this.members = result.records.map(row => this.normalizeMember(row));
          })
          .catch((error) => {
            this.members = [];
            this.memberError = (error && error.message) || "成员列表加载失败，请稍后重试";
          })
          .then(() => {
            this.memberLoading = false;
          });
      },
      normalizeMember(row) {
        return {
          id: row.id,
          roomId: row.roomId !== undefined ? row.roomId : this.memberRoomId,
          userId: row.userId,
          nickname: row.nickname || row.userName || row.username || "",
          role: row.role,
          muted: row.muted,
          isMuted: row.isMuted,
          muteUntil: row.muteUntil,
          banned: row.banned,
          isBanned: row.isBanned,
          banUntil: row.banUntil,
          status: row.status,
          createTime: row.createTime,
          joinTime: row.joinTime
        };
      },
      memberName(row) {
        return row.nickname || (row.userId ? "#" + row.userId : "匿名成员");
      },
      roleText(row) {
        const role = Number(row.role);
        if (role === 1) {
          return "房主";
        }
        if (role === 2) {
          return "管理员";
        }
        return "成员";
      },
      roleType(row) {
        const role = Number(row.role);
        if (role === 1) {
          return "danger";
        }
        if (role === 2) {
          return "warning";
        }
        return "info";
      },
      isMuted(row) {
        if (row.muted === true || row.isMuted === true) {
          return true;
        }
        const until = this.toTimestamp(row.muteUntil);
        return until !== null && until > Date.now();
      },
      isBanned(row) {
        if (row.banned === true || row.isBanned === true) {
          return true;
        }
        const until = this.toTimestamp(row.banUntil);
        return until !== null && until > Date.now();
      },
      toTimestamp(value) {
        if (!value) {
          return null;
        }
        const time = typeof value === "number" ? value : Date.parse(String(value).replace(/-/g, "/"));
        return isFinite(time) ? time : null;
      },
      isActing(row, action) {
        return this.actingKey === this.actionKey(row, action);
      },
      actionKey(row, action) {
        return (row.id || row.userId) + "-" + action;
      },
      memberAction(action, row) {
        const key = this.actionKey(row, action);
        if (this.actingKey !== "") {
          // 已有一个成员操作在途，忽略重复点击
          return Promise.resolve();
        }
        this.actingKey = key;
        const data = {
          id: row.id,
          roomId: row.roomId || this.memberRoomId,
          userId: row.userId
        };
        if (action === "mute") {
          data.minutes = this.muteMinutes;
        }
        return this.$http.post(this.chatUrl("/member/" + action), data, true)
          .then(() => {
            this.actingKey = "";
            this.getMembers();
            this.getStats();
            this.$message({
              message: this.actionMessage(action),
              type: "success"
            });
          })
          .catch((error) => {
            this.actingKey = "";
            this.$message({
              message: error.message,
              type: "error"
            });
          });
      },
      actionMessage(action) {
        const map = {
          mute: "已禁言该成员",
          unmute: "已解除禁言",
          ban: "已封禁该成员",
          unban: "已解除封禁",
          kick: "已将该成员移出房间"
        };
        return map[action] || "操作已完成";
      },
      muteMember(row) {
        this.memberAction("mute", row);
      },
      banMember(row) {
        this.$confirm("确认封禁「" + this.memberName(row) + "」？封禁后该成员将无法在聊天室发言。", "提示", {
          confirmButtonText: "确定封禁",
          cancelButtonText: "取消",
          type: "warning",
          center: true
        }).then(() => {
          this.memberAction("ban", row);
        }).catch(() => {
          // 取消不做提示
        });
      },
      kickMember(row) {
        this.$confirm("确认将「" + this.memberName(row) + "」踢出当前房间？", "提示", {
          confirmButtonText: "确定踢出",
          cancelButtonText: "取消",
          type: "warning",
          center: true
        }).then(() => {
          this.memberAction("kick", row);
        }).catch(() => {
          // 取消不做提示
        });
      },

      // ---------------- 公共 ----------------

      roomName(roomId) {
        if (roomId === null || roomId === undefined || roomId === "") {
          return "—";
        }
        const target = this.roomOptions.find(item => String(item.id) === String(roomId));
        return target ? target.name : "已删除的房间";
      },
      numberText(value) {
        return value === null || value === undefined || value === "" ? "—" : value;
      },
      formatTime(value) {
        if (!value) {
          return "—";
        }
        const date = new Date(typeof value === "number" ? value : String(value).replace(/-/g, "/"));
        if (isNaN(date.getTime())) {
          return String(value);
        }
        const pad = (num) => (num < 10 ? "0" + num : num);
        return date.getFullYear() + "-" + pad(date.getMonth() + 1) + "-" + pad(date.getDate()) + " " +
          pad(date.getHours()) + ":" + pad(date.getMinutes());
      }
    }
  }
</script>

<style scoped>
  /* ---------------- 概览卡片 ---------------- */

  .stat-grid {
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    gap: 12px;
    margin-bottom: 16px;
  }

  .stat-card {
    display: flex;
    flex-direction: column;
    gap: 4px;
    padding: 14px 16px;
    border: 1px solid var(--admin-border);
    border-radius: 12px;
    background: var(--admin-subtle);
  }

  .stat-label {
    font-size: 12px;
    color: var(--admin-text-secondary);
  }

  .stat-value {
    font-size: 22px;
    font-weight: 600;
    line-height: 1.2;
    font-variant-numeric: tabular-nums;
    color: var(--admin-text);
  }

  .stat-hint {
    font-size: 11px;
    color: var(--admin-text-secondary);
  }

  @media (max-width: 991px) {
    .stat-grid {
      grid-template-columns: repeat(2, minmax(0, 1fr));
    }
  }

  /* ---------------- 工具条 ---------------- */

  .handle-box.toolbar {
    gap: 10px;
  }

  .toolbar-select {
    width: 168px;
  }

  .toolbar-mute {
    width: 132px;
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

  .empty-text {
    color: var(--admin-text-secondary);
  }

  .room-name {
    font-weight: 500;
    color: var(--admin-text);
  }

  .desc-text,
  .message-text {
    display: inline-block;
    max-width: 100%;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
    vertical-align: bottom;
    color: var(--admin-text-soft);
  }

  .message-text {
    text-align: left;
  }

  .num-text,
  .time-text {
    font-size: 13px;
    font-variant-numeric: tabular-nums;
    color: var(--admin-text-secondary);
  }

  .member-cell {
    display: flex;
    align-items: baseline;
    gap: 6px;
    min-width: 0;
  }

  .member-name {
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
    font-weight: 500;
    color: var(--admin-text);
  }

  .member-id {
    flex-shrink: 0;
    font-size: 11px;
    color: var(--admin-text-secondary);
  }

  .chat-form :deep(.el-form-item__label) {
    padding-bottom: 6px;
    font-size: 13px;
    font-weight: 500;
    color: var(--admin-text-soft);
  }
</style>
