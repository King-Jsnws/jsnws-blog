<template>
  <div class="admin-card">
    <div class="admin-page-head">
      <h2>聊天室管理</h2>
      <p>维护聊天室房间与展示顺序，处理成员禁言/踢出，检索并删除消息，所有管理动作都会写入操作日志。</p>
    </div>

    <!-- 非站长/管理员：不渲染任何管理入口，避免误操作与 403 白屏 -->
    <div v-if="!canManage" class="inline-error">
      <span>仅站长与管理员可以管理聊天室，当前账号没有权限。</span>
    </div>

    <template v-else>
      <div class="admin-tabbar">
        <button type="button" class="admin-tab" :class="{ 'is-active': tab === 'room' }"
                @click="switchTab('room')">
          房间
        </button>
        <button type="button" class="admin-tab" :class="{ 'is-active': tab === 'member' }"
                @click="switchTab('member')">
          成员
        </button>
        <button type="button" class="admin-tab" :class="{ 'is-active': tab === 'message' }"
                @click="switchTab('message')">
          消息
        </button>
        <button type="button" class="admin-tab" :class="{ 'is-active': tab === 'audit' }"
                @click="switchTab('audit')">
          操作日志
        </button>
      </div>

      <!-- ==================== 房间 ==================== -->
      <div v-show="tab === 'room'">
        <div class="handle-box toolbar">
          <el-input v-model="roomKeyword" class="toolbar-search" clearable placeholder="搜索房间名称 / 话题"
                    @keyup.enter="searchRooms()" @clear="searchRooms()">
            <template #prefix>
              <el-icon><Search/></el-icon>
            </template>
          </el-input>
          <el-button @click="searchRooms()">搜索</el-button>
          <el-button type="primary" @click="openRoomForm()">新增房间</el-button>
          <el-button v-if="!sortMode" @click="enterSortMode()">调整顺序</el-button>
          <template v-if="sortMode">
            <el-button type="primary" plain :disabled="!sortDirty" :loading="sortSaving"
                       @click="saveRoomSort()">保存顺序</el-button>
            <el-button @click="exitSortMode()">退出排序</el-button>
            <span class="toolbar-hint">
              {{sortDirty ? '顺序已调整，点「保存顺序」后生效' : '拖动行或点 ↑ ↓ 调整，顺序即前台展示顺序'}}
            </span>
          </template>
        </div>

        <div v-if="roomError" class="inline-error">
          <span>{{roomError}}</span>
          <el-button size="small" @click="sortMode ? loadAllRooms() : getRooms()">重新加载</el-button>
        </div>

        <div class="table-wrap">
          <el-table :data="roomTableData" border class="table" header-cell-class-name="table-header"
                    :row-class-name="roomRowClass"
                    @dragover="onRoomDragOver" @drop="onRoomDrop" @dragend="onRoomDragEnd">
            <el-table-column v-if="sortMode" label="拖动" width="64" align="center">
              <template #default>
                <span class="drag-handle" draggable="true"
                      @dragstart="onRoomDragStart($event)">⋮⋮</span>
              </template>
            </el-table-column>
            <el-table-column label="顺序" width="72" align="center">
              <template #default="scope">
                <span class="num-text">{{scope.row.sortOrder}}</span>
              </template>
            </el-table-column>
            <el-table-column label="房间" min-width="190">
              <template #default="scope">
                <div class="room-cell">
                  <span class="room-icon" :style="{ background: roomGradient(scope.row) }">{{roomIcon(scope.row)}}</span>
                  <span class="room-name" :title="scope.row.name">{{scope.row.name || '未命名房间'}}</span>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="话题" min-width="200">
              <template #default="scope">
                <span v-if="scope.row.topic" class="desc-text" :title="scope.row.topic">{{scope.row.topic}}</span>
                <span v-else class="empty-text">—</span>
              </template>
            </el-table-column>
            <el-table-column label="主题色" width="104" align="center">
              <template #default="scope">
                <span class="theme-dots">
                  <i v-for="(color, index) in scope.row.theme" :key="index" class="theme-dot"
                     :style="{ background: color }"></i>
                </span>
              </template>
            </el-table-column>
            <el-table-column label="成员" width="76" align="center">
              <template #default="scope">
                <span class="num-text">{{numberText(scope.row.memberCount)}}</span>
              </template>
            </el-table-column>
            <el-table-column label="消息" width="76" align="center">
              <template #default="scope">
                <span class="num-text">{{numberText(scope.row.messageCount)}}</span>
              </template>
            </el-table-column>
            <el-table-column label="创建时间" width="150" align="center">
              <template #default="scope">
                <span class="time-text">{{formatTime(scope.row.createTime)}}</span>
              </template>
            </el-table-column>
            <el-table-column v-if="sortMode" label="调序" width="96" align="center">
              <template #default="scope">
                <el-button type="text" :disabled="scope.$index === 0"
                           @click="moveRoom(scope.$index, scope.$index - 1)">↑</el-button>
                <el-button type="text" :disabled="scope.$index === roomTableData.length - 1"
                           @click="moveRoom(scope.$index, scope.$index + 1)">↓</el-button>
              </template>
            </el-table-column>
            <el-table-column v-else label="操作" width="140" align="center">
              <template #default="scope">
                <el-button type="text" icon="Edit" @click="openRoomForm(scope.row)">编辑</el-button>
                <el-button type="text" icon="Delete" style="color: var(--orangeRed)"
                           @click="removeRoom(scope.row)">删除</el-button>
              </template>
            </el-table-column>
            <template #empty>
              <div class="table-empty">
                <p>{{roomEmptyText}}</p>
                <el-button v-if="!roomKeyword && !sortMode" size="small" type="primary" plain
                           @click="openRoomForm()">新增房间</el-button>
              </div>
            </template>
          </el-table>
          <div v-if="roomLoading || sortLoading" class="table-loading">
            <span class="loading-spinner"></span>
            <span>加载中…</span>
          </div>
        </div>

        <div class="pagination" v-if="!sortMode && roomPager.total > 0">
          <el-pagination background
                         layout="total, sizes, prev, pager, next"
                         :current-page="roomPager.current"
                         :page-size="roomPager.size"
                         :page-sizes="[10, 20, 50]"
                         :total="roomPager.total"
                         @current-change="pageRooms"
                         @size-change="changeRoomSize"></el-pagination>
        </div>
        <p v-if="sortMode" class="sort-note">
          排序模式会一次载入全部 {{sortList.length}} 个房间，保存后按当前顺序写回展示顺序。
        </p>
      </div>

      <!-- ==================== 成员 ==================== -->
      <div v-show="tab === 'member'">
        <div class="handle-box toolbar">
          <el-select v-model="memberRoomId" class="toolbar-select" placeholder="选择房间" clearable
                     @change="searchMembers()">
            <el-option v-for="item in roomOptions" :key="item.id" :label="item.name" :value="item.id"></el-option>
          </el-select>
          <el-input v-model="memberKeyword" class="toolbar-search" clearable placeholder="搜索成员昵称"
                    @keyup.enter="searchMembers()" @clear="searchMembers()">
            <template #prefix>
              <el-icon><Search/></el-icon>
            </template>
          </el-input>
          <el-button :disabled="!memberRoomId" @click="searchMembers()">搜索</el-button>
          <label class="switch-label">
            <el-switch v-model="includeKicked" @change="searchMembers()"></el-switch>
            <span>含已踢出</span>
          </label>
          <span v-if="memberRoomId" class="toolbar-hint">
            共 {{memberPager.total}} 位成员<template v-if="memberHidden > 0">（已隐藏 {{memberHidden}} 条匿名记录）</template>
          </span>
        </div>

        <div v-if="memberError" class="inline-error">
          <span>{{memberError}}</span>
          <el-button size="small" :disabled="!memberRoomId" @click="getMembers()">重新加载</el-button>
        </div>

        <div class="table-wrap">
          <el-table :data="members" border class="table" header-cell-class-name="table-header">
            <el-table-column label="成员" min-width="200">
              <template #default="scope">
                <div class="member-cell">
                  <el-avatar v-if="scope.row.avatar" :size="26" :src="scope.row.avatar"></el-avatar>
                  <span class="member-name">{{scope.row.name}}</span>
                  <span v-if="scope.row.title" class="member-title">{{scope.row.title}}</span>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="角色" width="88" align="center">
              <template #default="scope">
                <el-tag size="small" :type="roleType(scope.row)">{{roleText(scope.row)}}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="在线" width="76" align="center">
              <template #default="scope">
                <span class="status-dot" :class="{ 'is-online': scope.row.online }"></span>
                <span class="num-text">{{scope.row.online ? '在线' : '离线'}}</span>
              </template>
            </el-table-column>
            <el-table-column label="加入时间" width="150" align="center">
              <template #default="scope">
                <span class="time-text">{{formatTime(scope.row.joinTime)}}</span>
              </template>
            </el-table-column>
            <el-table-column label="最近活跃" width="150" align="center">
              <template #default="scope">
                <span class="time-text">{{formatTime(scope.row.lastSeen)}}</span>
              </template>
            </el-table-column>
            <el-table-column label="发言数" width="80" align="center">
              <template #default="scope">
                <span class="num-text">{{numberText(scope.row.messageCount)}}</span>
              </template>
            </el-table-column>
            <el-table-column label="状态" min-width="160">
              <template #default="scope">
                <div class="status-cell">
                  <el-tag v-if="scope.row.kicked" size="small" type="danger">已踢出</el-tag>
                  <el-tag v-else-if="scope.row.muted" size="small" type="warning">
                    禁言至 {{formatTime(scope.row.mutedUntil)}}
                  </el-tag>
                  <el-tag v-else size="small" type="success">正常</el-tag>
                  <span v-if="scope.row.muted && !scope.row.mutedUntil" class="tag-note">（永久禁言）</span>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="228" align="center">
              <template #default="scope">
                <el-button v-if="scope.row.muted" type="text" :loading="isActing(scope.row, 'unmute')"
                           @click="memberAction('unmute', scope.row)">解除禁言</el-button>
                <el-button v-else type="text" :loading="isActing(scope.row, 'mute')"
                           @click="openMuteDialog(scope.row)">禁言</el-button>
                <el-button v-if="scope.row.kicked" type="text" :loading="isActing(scope.row, 'unban')"
                           @click="undoKick(scope.row)">恢复成员</el-button>
                <el-button v-else type="text" style="color: var(--orangeRed)"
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

        <div class="pagination" v-if="memberRoomId && memberPager.total > 0">
          <el-pagination background
                         layout="total, sizes, prev, pager, next"
                         :current-page="memberPager.current"
                         :page-size="memberPager.size"
                         :page-sizes="[20, 50, 100]"
                         :total="memberPager.total"
                         @current-change="pageMembers"
                         @size-change="changeMemberSize"></el-pagination>
        </div>
      </div>

      <!-- ==================== 消息 ==================== -->
      <div v-show="tab === 'message'">
        <div class="handle-box toolbar">
          <el-select v-model="messageRoomId" class="toolbar-select" placeholder="全部房间" clearable
                     @change="searchMessages()">
            <el-option v-for="item in roomOptions" :key="item.id" :label="item.name" :value="item.id"></el-option>
          </el-select>
          <el-input v-model="messageKeyword" class="toolbar-search" clearable placeholder="搜索消息内容"
                    @keyup.enter="searchMessages()" @clear="searchMessages()">
            <template #prefix>
              <el-icon><Search/></el-icon>
            </template>
          </el-input>
          <el-input v-model="messageSenderId" class="toolbar-sender" clearable placeholder="发送者 ID（选填）"
                    @keyup.enter="searchMessages()" @clear="searchMessages()"></el-input>
          <el-button @click="searchMessages()">搜索</el-button>
          <label class="switch-label">
            <el-switch v-model="includeDeleted" @change="searchMessages()"></el-switch>
            <span>含已删除</span>
          </label>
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
            <el-table-column label="发送者" width="150" align="center">
              <template #default="scope">
                <span v-if="scope.row.senderName">{{scope.row.senderName}}</span>
                <span v-else class="empty-text">—</span>
              </template>
            </el-table-column>
            <el-table-column label="内容" min-width="280">
              <template #default="scope">
                <span class="message-text" :title="scope.row.preview">{{scope.row.preview || '（非文本消息）'}}</span>
              </template>
            </el-table-column>
            <el-table-column label="发送时间" width="150" align="center">
              <template #default="scope">
                <span class="time-text">{{formatTime(scope.row.createdAt)}}</span>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="140" align="center">
              <template #default="scope">
                <el-tag v-if="scope.row.deleted" size="small" type="info">已删除</el-tag>
                <el-tag v-else-if="scope.row.revoked" size="small" type="warning">已撤回</el-tag>
                <el-tag v-else size="small" type="success">正常</el-tag>
                <el-tag v-if="scope.row.pinned" size="small" class="pin-tag">置顶</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="104" align="center">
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
                         :page-sizes="[20, 50, 100]"
                         :total="messagePager.total"
                         @current-change="pageMessages"
                         @size-change="changeMessageSize"></el-pagination>
        </div>
      </div>

      <!-- ==================== 操作日志 ==================== -->
      <div v-show="tab === 'audit'">
        <div class="handle-box toolbar">
          <el-select v-model="auditRoomId" class="toolbar-select" placeholder="全部房间" clearable
                     @change="searchAudits()">
            <el-option v-for="item in roomOptions" :key="item.id" :label="item.name" :value="item.id"></el-option>
          </el-select>
          <el-select v-model="auditAction" class="toolbar-select" placeholder="全部操作" clearable
                     @change="searchAudits()">
            <el-option v-for="item in auditActionOptions" :key="item.value" :label="item.label"
                       :value="item.value"></el-option>
          </el-select>
          <el-button @click="searchAudits()">刷新</el-button>
          <span class="toolbar-hint">记录房间增删改、排序，成员禁言/踢出，消息删除等管理动作。</span>
        </div>

        <div v-if="auditError" class="inline-error">
          <span>{{auditError}}</span>
          <el-button size="small" @click="getAudits()">重新加载</el-button>
        </div>

        <div class="table-wrap">
          <el-table :data="audits" border class="table" header-cell-class-name="table-header">
            <el-table-column label="时间" width="150" align="center">
              <template #default="scope">
                <span class="time-text">{{formatTime(scope.row.createTime)}}</span>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="130" align="center">
              <template #default="scope">
                <el-tag size="small" :type="auditTagType(scope.row.action)">{{auditActionText(scope.row.action)}}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作人" width="120" align="center">
              <template #default="scope">
                <span v-if="scope.row.operatorName">{{scope.row.operatorName}}</span>
                <span v-else class="empty-text">#{{scope.row.operatorId}}</span>
              </template>
            </el-table-column>
            <el-table-column label="房间" width="130" align="center">
              <template #default="scope">
                <span v-if="scope.row.roomId">{{roomName(scope.row.roomId)}}</span>
                <span v-else class="empty-text">—</span>
              </template>
            </el-table-column>
            <el-table-column label="对象" width="150" align="center">
              <template #default="scope">
                <span class="target-text" :title="scope.row.targetId">
                  {{targetTypeText(scope.row.targetType)}}{{scope.row.targetId ? '：' + scope.row.targetId : ''}}
                </span>
              </template>
            </el-table-column>
            <el-table-column label="详情" min-width="280">
              <template #default="scope">
                <span class="message-text" :title="scope.row.detail">{{scope.row.detail || '—'}}</span>
              </template>
            </el-table-column>
            <template #empty>
              <div class="table-empty">
                <p>{{auditEmptyText}}</p>
              </div>
            </template>
          </el-table>
          <div v-if="auditLoading" class="table-loading">
            <span class="loading-spinner"></span>
            <span>加载中…</span>
          </div>
        </div>

        <div class="pagination" v-if="auditPager.total > 0">
          <el-pagination background
                         layout="total, sizes, prev, pager, next"
                         :current-page="auditPager.current"
                         :page-size="auditPager.size"
                         :page-sizes="[20, 50, 100]"
                         :total="auditPager.total"
                         @current-change="pageAudits"
                         @size-change="changeAuditSize"></el-pagination>
        </div>
      </div>
    </template>

    <!-- ==================== 房间新增 / 编辑 ==================== -->
    <el-dialog class="admin-dialog"
               :title="roomForm.id ? '编辑房间' : '新增房间'"
               v-model="roomDialogVisible"
               width="520px"
               :close-on-click-modal="false"
               destroy-on-close>
      <el-form :model="roomForm" label-position="top" class="chat-form">
        <el-form-item label="房间名称" required>
          <el-input v-model="roomForm.name" maxlength="60" placeholder="例如：闲聊大厅"
                    @keyup.enter="saveRoom()"></el-input>
        </el-form-item>
        <el-form-item label="房间图标">
          <el-input v-model="roomForm.icon" maxlength="8" placeholder="建议单个 emoji，留空显示 #"></el-input>
        </el-form-item>
        <el-form-item label="房间话题">
          <el-input v-model="roomForm.topic" type="textarea" :rows="3" maxlength="255"
                    show-word-limit placeholder="一句话说明这个房间聊什么，可留空"></el-input>
        </el-form-item>
        <el-form-item label="主题色">
          <div class="theme-editor">
            <span class="theme-preview" :style="{ background: roomGradient(roomForm) }"></span>
            <el-input v-model="roomForm.theme[0]" class="theme-input" placeholder="#6366f1"></el-input>
            <el-input v-model="roomForm.theme[1]" class="theme-input" placeholder="#8b5cf6"></el-input>
          </div>
          <p class="form-hint">两个颜色用渐变展示房间图标，格式如 #6366f1，留空使用默认配色。</p>
        </el-form-item>
        <el-form-item v-if="roomForm.id" label="排序值">
          <span class="form-value">{{roomForm.sortOrder}}</span>
          <p class="form-hint">需要调整顺序请回列表使用「调整顺序」拖动或 ↑ ↓。</p>
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="roomDialogVisible = false">取 消</el-button>
          <el-button type="primary" :loading="roomSaving" @click="saveRoom()">保 存</el-button>
        </span>
      </template>
    </el-dialog>

    <!-- ==================== 成员禁言 ==================== -->
    <el-dialog class="admin-dialog"
               title="禁言成员"
               v-model="muteDialogVisible"
               width="440px"
               :close-on-click-modal="false"
               destroy-on-close>
      <el-form label-position="top" class="chat-form">
        <el-form-item label="成员">
          <span class="form-value">{{muteTarget ? muteTarget.name : ''}}</span>
        </el-form-item>
        <el-form-item label="禁言时长">
          <el-select v-model="muteForm.minutes" class="mute-select">
            <el-option v-for="item in muteOptions" :key="item.value" :label="item.label"
                       :value="item.value"></el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="禁言原因">
          <el-input v-model="muteForm.reason" maxlength="120" show-word-limit
                    placeholder="选填，会写入操作日志"></el-input>
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="muteDialogVisible = false">取 消</el-button>
          <el-button type="primary" :loading="muteSaving" @click="confirmMute()">确定禁言</el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script>
  // 禁言时长（分钟）：0 交给后端按永久禁言处理
  const MUTE_OPTIONS = [
    { label: "10 分钟", value: 10 },
    { label: "1 小时", value: 60 },
    { label: "1 天", value: 1440 },
    { label: "7 天", value: 10080 },
    { label: "永久", value: 0 }
  ];

  // 与后端 ChatAdminService.audit() 写入的 action 保持一致
  const AUDIT_ACTIONS = [
    { value: "room.create", label: "新增房间" },
    { value: "room.update", label: "编辑房间" },
    { value: "room.delete", label: "删除房间" },
    { value: "room.sort", label: "调整顺序" },
    { value: "member.kick", label: "踢出成员" },
    { value: "member.unban", label: "恢复成员" },
    { value: "member.mute", label: "禁言成员" },
    { value: "member.unmute", label: "解除禁言" },
    { value: "message.delete", label: "删除消息" }
  ];

  const DEFAULT_THEME = ["#6366f1", "#8b5cf6"];

  export default {
    name: "ChatAdminView",
    data() {
      return {
        tab: "room",
        // ---------------- 房间 ----------------
        rooms: [],
        roomLoading: false,
        roomError: "",
        roomKeyword: "",
        roomPager: { current: 1, size: 10, total: 0 },
        roomDialogVisible: false,
        roomSaving: false,
        roomForm: this.emptyRoomForm(),
        // 排序模式：一次载入全部房间，保存时整表提交
        sortMode: false,
        sortLoading: false,
        sortSaving: false,
        sortDirty: false,
        sortList: [],
        dragIndex: -1,
        dropIndex: -1,
        // 房间下拉（成员 / 消息 / 日志共用）
        roomOptions: [],
        // ---------------- 成员 ----------------
        members: [],
        memberLoading: false,
        memberError: "",
        memberKeyword: "",
        memberRoomId: "",
        includeKicked: false,
        memberPager: { current: 1, size: 20, total: 0 },
        // 当前页被兜底隐藏的匿名成员数量
        memberHidden: 0,
        muteDialogVisible: false,
        muteSaving: false,
        muteTarget: null,
        muteForm: { minutes: 60, reason: "" },
        muteOptions: MUTE_OPTIONS,
        actingKey: "",
        // ---------------- 消息 ----------------
        messages: [],
        messageLoading: false,
        messageError: "",
        messageKeyword: "",
        messageSenderId: "",
        messageRoomId: "",
        includeDeleted: false,
        messagePager: { current: 1, size: 20, total: 0 },
        // ---------------- 操作日志 ----------------
        audits: [],
        auditLoading: false,
        auditError: "",
        auditRoomId: "",
        auditAction: "",
        auditActionOptions: AUDIT_ACTIONS,
        auditPager: { current: 1, size: 20, total: 0 }
      }
    },
    computed: {
      // 与侧栏 roles 口径一致：1 主理人 / 2 管理员可管理，其余一律不渲染入口
      adminRole() {
        const admin = this.$store.state.currentAdmin || {};
        if (admin.isBoss) {
          return 1;
        }
        const bossId = Number(this.$constant && this.$constant.userId);
        if (Number(admin.id) === bossId && Number(admin.userType) === 1) {
          return 1;
        }
        const type = Number(admin.userType);
        if (type === 1) {
          return 2;
        }
        if (type >= 2 && type <= 5) {
          return type;
        }
        return 4;
      },
      canManage() {
        return this.adminRole === 1 || this.adminRole === 2;
      },
      roomTableData() {
        return this.sortMode ? this.sortList : this.rooms;
      },
      roomEmptyText() {
        if (this.roomKeyword) {
          return "没有匹配的房间，换个关键词再试试";
        }
        return "还没有聊天房间，先建一个吧";
      },
      memberEmptyText() {
        if (!this.memberRoomId) {
          return "先在上方选择一个房间，再查看房间成员";
        }
        if (this.memberKeyword) {
          return "没有匹配的成员，换个关键词再试试";
        }
        return "这个房间还没有成员";
      },
      messageEmptyText() {
        if (this.messageKeyword) {
          return "没有匹配的消息，换个关键词或房间再试试";
        }
        if (this.messageRoomId) {
          return "这个房间还没有消息";
        }
        return "还没有聊天消息";
      },
      auditEmptyText() {
        if (this.auditRoomId || this.auditAction) {
          return "当前筛选条件下没有管理操作记录";
        }
        return "还没有管理操作记录";
      }
    },
    created() {
      if (!this.canManage) {
        return;
      }
      this.getRooms();
      this.getRoomOptions();
    },
    methods: {
      emptyRoomForm() {
        return {
          id: null,
          name: "",
          icon: "",
          topic: "",
          theme: DEFAULT_THEME.slice(),
          sortOrder: 0
        }
      },
      // 聊天室后台接口前缀：生产环境由 nginx 把 /api 反代到后端
      chatUrl(path) {
        return this.$constant.baseURL + "/chat/admin" + path;
      },
      // 统一把异常翻译成可读提示：401/403/404 与业务错误分别处理
      errorText(error, fallback) {
        const response = error && error.response;
        if (response) {
          const status = Number(response.status);
          const body = response.data;
          const message = body && body.message ? String(body.message) : "";
          if (status === 401) {
            return message || "登录已失效，请重新登录后再试";
          }
          if (status === 403) {
            return message || "权限不足，仅站长与管理员可以管理聊天室";
          }
          if (status === 404) {
            return "接口不存在（404），请确认服务端已更新到最新版本";
          }
          if (message) {
            return message;
          }
          return "请求失败（" + status + "），请稍后重试";
        }
        return (error && error.message) || fallback;
      },

      // ---------------- 房间 ----------------

      getRooms() {
        if (this.sortMode) {
          return;
        }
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
            this.rooms = result.items.map(row => this.normalizeRoom(row));
            this.roomPager.total = result.total;
          })
          .catch((error) => {
            this.rooms = [];
            this.roomPager.total = 0;
            this.roomError = this.errorText(error, "房间列表加载失败，请稍后重试");
          })
          .then(() => {
            this.roomLoading = false;
          });
      },
      // 下拉数据单独取一页较大的结果，失败时静默（列表本身会提示）
      getRoomOptions() {
        this.$http.get(this.chatUrl("/rooms"), { pageNum: 1, pageSize: 100 }, true)
          .then((res) => {
            const result = this.readPage(res.data);
            this.roomOptions = result.items.map(row => this.normalizeRoom(row));
            if (!this.memberRoomId && this.roomOptions.length > 0) {
              // 成员分区默认选中第一个房间，省去手动选择
              this.memberRoomId = this.roomOptions[0].id;
            }
          })
          .catch(() => {
            // 下拉失败不单独提示
          });
      },
      readPage(data) {
        if (Array.isArray(data)) {
          return { items: data, total: data.length };
        }
        if (!data) {
          return { items: [], total: 0 };
        }
        const items = data.items || data.records || data.list || data.rows || [];
        let total = Number(data.total);
        if (!isFinite(total)) {
          total = items.length;
        }
        return { items: items, total: total };
      },
      normalizeRoom(row) {
        const theme = Array.isArray(row.theme) ? row.theme.filter(color => !!color) : [];
        return {
          id: row.id,
          name: row.name || "",
          icon: row.icon || "",
          topic: row.topic || "",
          theme: theme.length > 0 ? theme : DEFAULT_THEME.slice(),
          sortOrder: row.sortOrder === null || row.sortOrder === undefined ? 0 : row.sortOrder,
          memberCount: row.memberCount,
          messageCount: row.messageCount,
          createTime: row.createTime,
          updateTime: row.updateTime
        };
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
          icon: row.icon || "",
          topic: row.topic || "",
          theme: (row.theme && row.theme.length > 0 ? row.theme.slice(0, 2) : DEFAULT_THEME.slice()),
          sortOrder: row.sortOrder
        } : this.emptyRoomForm();
        this.roomDialogVisible = true;
      },
      roomPayload() {
        const name = String(this.roomForm.name || "").trim();
        const theme = (this.roomForm.theme || [])
          .map(color => String(color || "").trim())
          .filter(color => color !== "");
        return {
          name: name,
          icon: String(this.roomForm.icon || "").trim(),
          topic: String(this.roomForm.topic || "").trim(),
          theme: theme
        };
      },
      saveRoom() {
        const payload = this.roomPayload();
        if (payload.name === "") {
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
        const editing = !!this.roomForm.id;
        const request = editing
          ? this.$http.put(this.chatUrl("/rooms/" + encodeURIComponent(this.roomForm.id)), payload, true)
          : this.$http.post(this.chatUrl("/rooms"), payload, true);
        request
          .then(() => {
            this.roomSaving = false;
            this.roomDialogVisible = false;
            this.getRooms();
            this.getRoomOptions();
            if (this.tab === "audit") {
              this.getAudits();
            }
            this.$message({
              message: editing ? "房间已更新" : "房间已创建",
              type: "success"
            });
          })
          .catch((error) => {
            this.roomSaving = false;
            this.$message({
              message: this.errorText(error, "房间保存失败，请稍后重试"),
              type: "error"
            });
          });
      },
      removeRoom(row) {
        this.$confirm("确认删除房间《" + (row.name || "未命名房间") + "》？删除后前台聊天室不再展示该房间。",
          "删除房间", {
            confirmButtonText: "确定删除",
            cancelButtonText: "取消",
            type: "warning",
            center: true
          }).then(() => {
            this.$http.delete(this.chatUrl("/rooms/" + encodeURIComponent(row.id)), {}, true)
              .then(() => {
                if (String(this.messageRoomId) === String(row.id)) {
                  this.messageRoomId = "";
                  this.messages = [];
                  this.messagePager.total = 0;
                }
                if (String(this.memberRoomId) === String(row.id)) {
                  this.memberRoomId = "";
                  this.members = [];
                  this.memberPager.total = 0;
                }
                if (this.rooms.length === 1 && this.roomPager.current > 1) {
                  this.roomPager.current -= 1;
                }
                this.getRooms();
                this.getRoomOptions();
                this.$message({
                  message: "房间已删除",
                  type: "success"
                });
              })
              .catch((error) => {
                this.$message({
                  message: this.errorText(error, "房间删除失败，请稍后重试"),
                  type: "error"
                });
              });
          }).catch(() => {
            // 取消删除不做提示
          });
      },

      // ---------------- 房间排序 ----------------

      enterSortMode() {
        this.sortMode = true;
        this.sortDirty = false;
        this.loadAllRooms();
      },
      exitSortMode() {
        this.sortMode = false;
        this.sortDirty = false;
        this.sortList = [];
        this.getRooms();
      },
      // 排序作用于整张表，逐页取完再进入排序模式
      loadAllRooms() {
        this.sortLoading = true;
        this.roomError = "";
        const all = [];
        const fetchPage = (pageNum) => this.$http
          .get(this.chatUrl("/rooms"), { pageNum: pageNum, pageSize: 100 }, true)
          .then((res) => {
            const result = this.readPage(res.data);
            result.items.forEach(row => all.push(this.normalizeRoom(row)));
            if (result.items.length > 0 && all.length < result.total && pageNum < 20) {
              return fetchPage(pageNum + 1);
            }
            this.sortList = all;
            return null;
          });
        fetchPage(1)
          .catch((error) => {
            this.sortList = [];
            this.roomError = this.errorText(error, "房间顺序加载失败，请稍后重试");
          })
          .then(() => {
            this.sortLoading = false;
          });
      },
      moveRoom(from, to) {
        if (from === to || from < 0 || to < 0 || from >= this.sortList.length || to >= this.sortList.length) {
          return;
        }
        const list = this.sortList.slice();
        const moved = list.splice(from, 1)[0];
        list.splice(to, 0, moved);
        this.sortList = list;
        this.sortDirty = true;
      },
      onRoomDragStart(event) {
        const row = event && event.target ? event.target.closest("tr.el-table__row") : null;
        const body = row && row.parentNode;
        if (!body) {
          return;
        }
        this.dragIndex = Array.prototype.indexOf.call(body.querySelectorAll("tr.el-table__row"), row);
        this.dropIndex = this.dragIndex;
        if (event.dataTransfer) {
          event.dataTransfer.effectAllowed = "move";
          try {
            event.dataTransfer.setData("text/plain", String(this.dragIndex));
          } catch (e) {
            // 少数浏览器不允许写入数据，拖拽仍然可用
          }
        }
      },
      roomRowIndex(event) {
        const target = event && event.target;
        const row = target && target.closest ? target.closest("tr.el-table__row") : null;
        if (!row || !row.parentNode) {
          return -1;
        }
        return Array.prototype.indexOf.call(row.parentNode.querySelectorAll("tr.el-table__row"), row);
      },
      onRoomDragOver(event) {
        if (!this.sortMode || this.dragIndex < 0) {
          return;
        }
        const index = this.roomRowIndex(event);
        if (index < 0) {
          return;
        }
        event.preventDefault();
        if (event.dataTransfer) {
          event.dataTransfer.dropEffect = "move";
        }
        this.dropIndex = index;
      },
      onRoomDrop(event) {
        if (!this.sortMode || this.dragIndex < 0) {
          return;
        }
        const index = this.roomRowIndex(event);
        if (index >= 0) {
          event.preventDefault();
          this.moveRoom(this.dragIndex, index);
        }
        this.onRoomDragEnd();
      },
      onRoomDragEnd() {
        this.dragIndex = -1;
        this.dropIndex = -1;
      },
      roomRowClass(scope) {
        const classes = [];
        if (this.sortMode && this.dragIndex === scope.rowIndex) {
          classes.push("is-dragging");
        }
        if (this.sortMode && this.dropIndex === scope.rowIndex && this.dragIndex !== scope.rowIndex) {
          classes.push("is-drop-target");
        }
        return classes.join(" ");
      },
      saveRoomSort() {
        if (this.sortSaving || !this.sortDirty) {
          return;
        }
        this.$confirm("确认保存房间顺序？保存后前台聊天室会按此顺序展示。", "保存顺序", {
          confirmButtonText: "确定保存",
          cancelButtonText: "取消",
          type: "warning",
          center: true
        }).then(() => {
          this.sortSaving = true;
          const roomIds = this.sortList.map(row => row.id);
          this.$http.post(this.chatUrl("/rooms/sort"), { roomIds: roomIds }, true)
            .then(() => {
              this.sortSaving = false;
              this.sortDirty = false;
              this.loadAllRooms();
              this.getRoomOptions();
              this.$message({
                message: "房间顺序已保存",
                type: "success"
              });
            })
            .catch((error) => {
              this.sortSaving = false;
              this.$message({
                message: this.errorText(error, "顺序保存失败，请稍后重试"),
                type: "error"
              });
            });
        }).catch(() => {
          // 取消保存不做提示
        });
      },

      // ---------------- 成员 ----------------

      switchTab(tab) {
        this.tab = tab;
        if (tab === "member") {
          if (!this.memberRoomId && this.roomOptions.length > 0) {
            this.memberRoomId = this.roomOptions[0].id;
          }
          if (this.memberRoomId) {
            this.getMembers();
          }
        }
        if (tab === "message" && this.messages.length === 0 && !this.messageError) {
          this.getMessages();
        }
        if (tab === "audit") {
          this.getAudits();
        }
      },
      searchMembers() {
        this.memberPager.current = 1;
        this.getMembers();
      },
      pageMembers(current) {
        this.memberPager.current = current;
        this.getMembers();
      },
      changeMemberSize(size) {
        this.memberPager.size = size;
        this.memberPager.current = 1;
        this.getMembers();
      },
      getMembers() {
        if (!this.memberRoomId) {
          this.members = [];
          this.memberHidden = 0;
          this.memberPager.total = 0;
          this.memberError = "";
          return;
        }
        this.memberLoading = true;
        this.memberError = "";
        const params = {
          roomId: this.memberRoomId,
          includeKicked: this.includeKicked,
          pageNum: this.memberPager.current,
          pageSize: this.memberPager.size
        };
        const keyword = String(this.memberKeyword || "").trim();
        if (keyword !== "") {
          params.keyword = keyword;
        }
        this.$http.get(this.chatUrl("/members"), params, true)
          .then((res) => {
            const result = this.readPage(res.data);
            const rows = result.items.map(row => this.normalizeMember(row));
            // 匿名访客兜底：不给匿名成员渲染行，成员计数同步扣掉
            const visible = rows.filter(row => !this.isAnonymousMember(row));
            this.memberHidden = rows.length - visible.length;
            this.members = visible;
            this.memberPager.total = Math.max(0, result.total - this.memberHidden);
          })
          .catch((error) => {
            this.members = [];
            this.memberHidden = 0;
            this.memberPager.total = 0;
            this.memberError = this.errorText(error, "成员列表加载失败，请稍后重试");
          })
          .then(() => {
            this.memberLoading = false;
          });
      },
      normalizeMember(row) {
        return {
          userId: row.userId || "",
          sysUserId: row.sysUserId,
          name: row.name || "",
          avatar: row.avatar || "",
          role: String(row.role || "").toLowerCase(),
          title: row.title || "",
          online: row.online === true,
          virtual: row.virtual === true,
          joinTime: row.joinTime,
          lastSeen: row.lastSeen,
          muted: row.muted === true,
          mutedUntil: row.mutedUntil,
          muteReason: row.muteReason || "",
          kicked: row.kicked === true,
          kickTime: row.kickTime,
          kickReason: row.kickReason || "",
          messageCount: row.messageCount,
          // 兼容后端可能补充的匿名标记
          guest: row.guest === true || row.visitor === true || row.anonymous === true
        };
      },
      // 名字为空 / 匿名成员 / guest、visitor 标记，一律视为匿名
      isAnonymousMember(row) {
        const name = String(row.name || "").trim();
        if (name === "" || name === "匿名成员" || name === "匿名访客" || name === "访客") {
          return true;
        }
        if (row.guest === true) {
          return true;
        }
        const markers = [row.userId, row.role].map(value => String(value || "").toLowerCase());
        return markers.some(marker => marker === "guest" || marker === "visitor"
          || marker === "anonymous" || marker.indexOf("guest_") === 0 || marker.indexOf("visitor_") === 0);
      },
      roleText(row) {
        const role = row.role;
        if (role === "owner" || role === "host") {
          return "房主";
        }
        if (role === "admin" || role === "manager") {
          return "管理员";
        }
        return "成员";
      },
      roleType(row) {
        const role = row.role;
        if (role === "owner" || role === "host") {
          return "danger";
        }
        if (role === "admin" || role === "manager") {
          return "warning";
        }
        return "info";
      },
      isActing(row, action) {
        return this.actingKey === this.actionKey(row, action);
      },
      actionKey(row, action) {
        return (row.userId || row.sysUserId || "") + "-" + action;
      },
      memberAction(action, row) {
        if (this.actingKey !== "") {
          // 已有一个成员操作在途，忽略重复点击
          return Promise.resolve();
        }
        this.actingKey = this.actionKey(row, action);
        const data = {
          roomId: this.memberRoomId,
          userId: row.userId
        };
        if (action === "mute") {
          data.minutes = this.muteForm.minutes;
          data.reason = String(this.muteForm.reason || "").trim();
        }
        return this.$http.post(this.chatUrl("/members/" + action), data, true)
          .then(() => {
            this.actingKey = "";
            this.getMembers();
            this.getRoomOptions();
            if (this.tab === "audit") {
              this.getAudits();
            }
            this.$message({
              message: this.actionMessage(action),
              type: "success"
            });
          })
          .catch((error) => {
            this.actingKey = "";
            this.$message({
              message: this.errorText(error, "操作失败，请稍后重试"),
              type: "error"
            });
          });
      },
      actionMessage(action) {
        const map = {
          mute: "已禁言该成员",
          unmute: "已解除禁言",
          kick: "已将该成员踢出房间",
          unban: "已恢复该成员"
        };
        return map[action] || "操作已完成";
      },
      openMuteDialog(row) {
        this.muteTarget = row;
        this.muteForm = { minutes: 60, reason: "" };
        this.muteDialogVisible = true;
      },
      confirmMute() {
        if (!this.muteTarget || this.muteSaving) {
          return;
        }
        this.muteSaving = true;
        this.memberAction("mute", this.muteTarget).then(() => {
          this.muteSaving = false;
          this.muteDialogVisible = false;
        }).catch(() => {
          this.muteSaving = false;
        });
      },
      kickMember(row) {
        this.$confirm("确认将「" + (row.name || row.userId) + "」踢出当前房间？对方需要重新加入才能继续发言。",
          "踢出成员", {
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
      undoKick(row) {
        this.$confirm("确认恢复「" + (row.name || row.userId) + "」的成员身份？恢复后可继续在该房间发言。",
          "恢复成员", {
            confirmButtonText: "确定恢复",
            cancelButtonText: "取消",
            type: "warning",
            center: true
          }).then(() => {
            this.memberAction("unban", row);
          }).catch(() => {
            // 取消不做提示
          });
      },

      // ---------------- 消息 ----------------

      getMessages() {
        this.messageLoading = true;
        this.messageError = "";
        const params = {
          pageNum: this.messagePager.current,
          pageSize: this.messagePager.size,
          includeDeleted: this.includeDeleted
        };
        const keyword = String(this.messageKeyword || "").trim();
        if (keyword !== "") {
          params.keyword = keyword;
        }
        const senderId = String(this.messageSenderId || "").trim();
        if (senderId !== "") {
          params.senderId = senderId;
        }
        if (this.messageRoomId) {
          params.roomId = this.messageRoomId;
        }
        this.$http.get(this.chatUrl("/messages"), params, true)
          .then((res) => {
            const result = this.readPage(res.data);
            this.messages = result.items.map(row => this.normalizeMessage(row));
            this.messagePager.total = result.total;
          })
          .catch((error) => {
            this.messages = [];
            this.messagePager.total = 0;
            this.messageError = this.errorText(error, "消息列表加载失败，请稍后重试");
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
          senderId: row.senderId,
          senderName: row.senderName || "",
          type: row.type || "",
          preview: row.preview || "",
          createdAt: row.createdAt,
          revoked: row.revoked === true,
          deleted: row.deleted === true,
          pinned: row.pinned === true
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
        this.$confirm("确认删除这条消息？删除后前台聊天室不再显示该消息。", "删除消息", {
          confirmButtonText: "确定删除",
          cancelButtonText: "取消",
          type: "warning",
          center: true
        }).then(() => {
          this.$http.post(this.chatUrl("/messages/delete"), {
            messageId: row.id,
            roomId: row.roomId
          }, true)
            .then(() => {
              this.getMessages();
              if (this.tab === "audit") {
                this.getAudits();
              }
              this.$message({
                message: "消息已删除",
                type: "success"
              });
            })
            .catch((error) => {
              this.$message({
                message: this.errorText(error, "消息删除失败，请稍后重试"),
                type: "error"
              });
            });
        }).catch(() => {
          // 取消删除不做提示
        });
      },

      // ---------------- 操作日志 ----------------

      getAudits() {
        this.auditLoading = true;
        this.auditError = "";
        const params = {
          pageNum: this.auditPager.current,
          pageSize: this.auditPager.size
        };
        if (this.auditRoomId) {
          params.roomId = this.auditRoomId;
        }
        if (this.auditAction) {
          params.action = this.auditAction;
        }
        this.$http.get(this.chatUrl("/audit"), params, true)
          .then((res) => {
            const result = this.readPage(res.data);
            this.audits = result.items.map(row => ({
              id: row.id,
              action: row.action || "",
              targetType: row.targetType || "",
              targetId: row.targetId || "",
              roomId: row.roomId || "",
              operatorId: row.operatorId,
              operatorName: row.operatorName || "",
              detail: row.detail || "",
              createTime: row.createTime
            }));
            this.auditPager.total = result.total;
          })
          .catch((error) => {
            this.audits = [];
            this.auditPager.total = 0;
            this.auditError = this.errorText(error, "操作日志加载失败，请稍后重试");
          })
          .then(() => {
            this.auditLoading = false;
          });
      },
      searchAudits() {
        this.auditPager.current = 1;
        this.getAudits();
      },
      pageAudits(current) {
        this.auditPager.current = current;
        this.getAudits();
      },
      changeAuditSize(size) {
        this.auditPager.size = size;
        this.auditPager.current = 1;
        this.getAudits();
      },
      auditActionText(action) {
        const target = AUDIT_ACTIONS.find(item => item.value === action);
        return target ? target.label : (action || "—");
      },
      auditTagType(action) {
        if (action === "room.delete" || action === "message.delete" || action === "member.kick") {
          return "danger";
        }
        if (action === "member.mute" || action === "member.unmute") {
          return "warning";
        }
        if (action === "room.create" || action === "room.update" || action === "room.sort") {
          return "success";
        }
        return "info";
      },
      targetTypeText(type) {
        const map = {
          room: "房间",
          member: "成员",
          message: "消息"
        };
        return map[type] || (type || "对象");
      },

      // ---------------- 公共 ----------------

      roomName(roomId) {
        if (roomId === null || roomId === undefined || roomId === "") {
          return "—";
        }
        const target = this.roomOptions.find(item => String(item.id) === String(roomId));
        // 房间已被删除时保留 id，日志里仍能定位到具体房间
        return target ? target.name : "已删除（" + roomId + "）";
      },
      roomIcon(row) {
        const icon = String(row.icon || "").trim();
        if (icon === "" || icon === "#") {
          const name = String(row.name || "");
          return name ? name.slice(0, 1) : "#";
        }
        return icon;
      },
      roomGradient(row) {
        const theme = (row.theme && row.theme.length > 0) ? row.theme : DEFAULT_THEME;
        const first = theme[0] || DEFAULT_THEME[0];
        const second = theme[1] || theme[0] || DEFAULT_THEME[1];
        return "linear-gradient(135deg, " + first + ", " + second + ")";
      },
      numberText(value) {
        return value === null || value === undefined || value === "" ? "—" : value;
      },
      // 统一按 YYYY-MM-DD HH:mm 渲染：兼容 ISO(2026-12-30T12:30:53.855Z)、
      // 空格分隔的时间戳与毫秒数字，空值显示 —
      formatTime(value) {
        if (value === null || value === undefined || value === "") {
          return "—";
        }
        let date = null;
        if (typeof value === "number") {
          date = new Date(value);
        } else {
          const text = String(value).trim();
          if (text === "") {
            return "—";
          }
          if (/^\d+$/.test(text)) {
            date = new Date(Number(text));
          } else {
            date = new Date(text);
            if (isNaN(date.getTime())) {
              // Safari 等对 "2026-12-30 12:30:53" 更挑剔，退回斜杠格式
              date = new Date(text.replace(/-/g, "/"));
            }
          }
        }
        if (!date || isNaN(date.getTime())) {
          return String(value);
        }
        const pad = (num) => (num < 10 ? "0" + num : "" + num);
        return date.getFullYear() + "-" + pad(date.getMonth() + 1) + "-" + pad(date.getDate()) +
          " " + pad(date.getHours()) + ":" + pad(date.getMinutes());
      }
    }
  }
</script>

<style scoped>
  /* ---------------- 工具条 ---------------- */

  .handle-box.toolbar {
    gap: 10px;
  }

  .toolbar-select {
    width: 168px;
  }

  .toolbar-search {
    width: 230px;
  }

  .toolbar-sender {
    width: 168px;
  }

  .toolbar-hint {
    font-size: 12px;
    color: var(--admin-text-secondary);
  }

  .switch-label {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    font-size: 12px;
    color: var(--admin-text-secondary);
    cursor: pointer;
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

  .room-cell {
    display: flex;
    align-items: center;
    gap: 8px;
    min-width: 0;
  }

  .room-icon {
    flex-shrink: 0;
    width: 26px;
    height: 26px;
    border-radius: 8px;
    color: #fff;
    font-size: 14px;
    line-height: 26px;
    text-align: center;
  }

  .room-name {
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
    font-weight: 500;
    color: var(--admin-text);
  }

  .desc-text,
  .message-text,
  .target-text {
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

  .theme-dots {
    display: inline-flex;
    gap: 4px;
    align-items: center;
  }

  .theme-dot {
    width: 12px;
    height: 12px;
    border: 1px solid rgba(0, 0, 0, 0.08);
    border-radius: 50%;
  }

  .num-text,
  .time-text {
    font-size: 13px;
    font-variant-numeric: tabular-nums;
    color: var(--admin-text-secondary);
  }

  .member-cell {
    display: flex;
    align-items: center;
    gap: 8px;
    min-width: 0;
  }

  .member-name {
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
    font-weight: 500;
    color: var(--admin-text);
  }

  .member-title {
    flex-shrink: 0;
    padding: 1px 6px;
    border-radius: 6px;
    background: var(--admin-subtle);
    font-size: 11px;
    color: var(--admin-text-secondary);
  }

  .status-cell {
    display: flex;
    align-items: center;
    gap: 6px;
  }

  .tag-note {
    font-size: 11px;
    color: var(--admin-text-secondary);
  }

  .status-dot {
    display: inline-block;
    width: 7px;
    height: 7px;
    margin-right: 5px;
    border-radius: 50%;
    background: #c0c6d0;
    vertical-align: middle;
  }

  .status-dot.is-online {
    background: #22c55e;
  }

  .pin-tag {
    margin-left: 4px;
  }

  .drag-handle {
    display: inline-block;
    padding: 0 6px;
    border-radius: 6px;
    font-size: 13px;
    color: var(--admin-text-secondary);
    cursor: grab;
    user-select: none;
  }

  :deep(.is-dragging) {
    opacity: 0.45;
  }

  :deep(.is-drop-target) {
    box-shadow: inset 0 2px 0 var(--admin-primary);
  }

  .sort-note {
    margin: 10px 2px 0;
    font-size: 12px;
    color: var(--admin-text-secondary);
  }

  .chat-form :deep(.el-form-item__label) {
    padding-bottom: 6px;
    font-size: 13px;
    font-weight: 500;
    color: var(--admin-text-soft);
  }

  .form-hint {
    margin: 6px 0 0;
    font-size: 12px;
    color: var(--admin-text-secondary);
  }

  .form-value {
    font-size: 13px;
    color: var(--admin-text);
  }

  .theme-editor {
    display: flex;
    align-items: center;
    gap: 8px;
    width: 100%;
  }

  .theme-preview {
    flex-shrink: 0;
    width: 28px;
    height: 28px;
    border-radius: 8px;
  }

  .theme-input {
    width: 120px;
  }

  .mute-select {
    width: 180px;
  }
</style>
