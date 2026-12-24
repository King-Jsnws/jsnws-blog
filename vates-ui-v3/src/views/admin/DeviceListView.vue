<template>
  <div class="admin-card">
    <admin-page-head title="我的设备" desc="维护前台「我的设备」页面展示的设备，按分组与排序值从小到大展示。">
      <template #meta>
        <span class="admin-pill is-muted">共 {{ deviceList.length }} 台设备</span>
      </template>
      <template #actions>
        <el-button type="primary" icon="Plus" @click="openAdd()">新增设备</el-button>
      </template>
    </admin-page-head>

    <div class="table-scroll">
      <el-table v-loading="loading" :data="deviceList" border class="table" header-cell-class-name="table-header">
        <el-table-column prop="id" label="ID" width="55" align="center"></el-table-column>
        <el-table-column label="图标" width="70" align="center">
          <template #default="scope">
            <el-image v-if="scope.row.image" lazy class="table-td-thumb table-td-thumb--preview"
                      :src="scope.row.image" fit="cover" @click="previewImage(scope.row.image)"></el-image>
            <span v-else class="device-icon-preview"><DeviceTypeIcon :type="scope.row.icon"/></span>
          </template>
        </el-table-column>
        <el-table-column prop="name" label="设备名称" min-width="140" align="center"></el-table-column>
        <el-table-column prop="subtitle" label="副标题" width="120" align="center">
          <template #default="scope">
            <span v-if="scope.row.subtitle">{{ scope.row.subtitle }}</span>
            <span v-else class="empty-text">—</span>
          </template>
        </el-table-column>
        <el-table-column prop="category" label="分组" width="100" align="center"></el-table-column>
        <el-table-column prop="system" label="系统" width="110" align="center">
          <template #default="scope">
            <span v-if="scope.row.system">{{ scope.row.system }}</span>
            <span v-else class="empty-text">—</span>
          </template>
        </el-table-column>
        <el-table-column label="配置标签" min-width="160" align="center">
          <template #default="scope">
            <span v-if="scope.row.specs" class="lyrics-preview" :title="scope.row.specs">{{ scope.row.specs }}</span>
            <span v-else class="empty-text">—</span>
          </template>
        </el-table-column>
        <el-table-column prop="sort" label="排序" width="60" align="center"></el-table-column>
        <el-table-column label="操作" width="150" align="center">
          <template #default="scope">
            <el-button type="text" icon="Edit" @click="openEdit(scope.row)">编辑</el-button>
            <el-button type="text" icon="Delete" style="color: var(--admin-danger)"
                       @click="removeDevice(scope.row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog class="admin-dialog"
               :title="form.id ? '编辑设备' : '新增设备'"
               v-model="dialogVisible"
               width="560px"
               :before-close="handleClose"
               destroy-on-close>
      <el-form :model="form" label-position="top">
        <div class="admin-form-grid">
          <el-form-item label="设备名称">
            <el-input maxlength="100" v-model="form.name" placeholder="例如：华硕天选 4"></el-input>
          </el-form-item>
          <el-form-item label="副标题">
            <el-input maxlength="100" v-model="form.subtitle" placeholder="例如：主力开发本，留空不显示"></el-input>
          </el-form-item>
          <el-form-item label="分组">
            <el-select v-model="form.category" filterable allow-create default-first-option
                       style="width: 100%" placeholder="选择或输入分组">
              <el-option v-for="item in categoryOptions" :key="item" :label="item" :value="item"></el-option>
            </el-select>
          </el-form-item>
          <el-form-item label="图标">
            <el-select v-model="form.icon" style="width: 100%" placeholder="选择图标">
              <el-option v-for="item in iconOptions" :key="item.value" :label="item.label" :value="item.value">
                <span class="icon-option">
                  <span class="device-icon-preview is-small"><DeviceTypeIcon :type="item.value"/></span>
                  {{ item.label }}
                </span>
              </el-option>
            </el-select>
          </el-form-item>
          <el-form-item label="系统">
            <el-input maxlength="100" v-model="form.system" placeholder="例如：Windows 11"></el-input>
          </el-form-item>
          <el-form-item label="排序">
            <el-input v-model="form.sort" placeholder="数字越小越靠前，留空按 0 处理"></el-input>
          </el-form-item>
        </div>
        <el-form-item label="配置标签">
          <el-input maxlength="300" v-model="form.specs"
                    placeholder="型号/配置，多个用逗号分隔，例如：i9-13900H, RTX 4060, 3TB SSD"></el-input>
        </el-form-item>
        <el-form-item label="图片">
          <div class="media-row">
            <el-input v-model="form.image" placeholder="图片地址，留空则使用左侧图标"></el-input>
            <el-image v-if="form.image" class="media-thumb media-thumb--preview"
                      :src="form.image" fit="cover" @click="previewImage(form.image)"></el-image>
          </div>
          <UploadPicture :isAdmin="true" :prefix="'deviceImage'" style="margin-top: 10px"
                         @addPicture="addImage" :maxSize="2" :maxNumber="1"></UploadPicture>
        </el-form-item>
        <el-form-item label="描述 / 备注">
          <el-input maxlength="1000" v-model="form.description" type="textarea" :rows="4"
                    placeholder="设备用途、使用感受或备注，留空不显示"></el-input>
        </el-form-item>
      </el-form>

      <template #footer>
        <span class="dialog-footer">
          <el-button @click="handleClose()">取消</el-button>
          <el-button type="primary" @click="saveDevice()">确定</el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script>
  import UploadPicture from "../../components/common/UploadPicture.vue";
  import { DeviceTypeIcon } from "../../components/common/DeviceTypeIcon";

  export default {
    name: "DeviceListView",
    components: {
      UploadPicture,
      DeviceTypeIcon
    },
    data() {
      return {
        deviceList: [],
        dialogVisible: false,
        categoryOptions: ["主力设备", "桌面日常", "音乐角落"],
        iconOptions: [
          { value: "laptop", label: "笔记本" },
          { value: "desktop", label: "PC" },
          { value: "monitor", label: "显示器" },
          { value: "phone", label: "手机" },
          { value: "tablet", label: "平板" },
          { value: "watch", label: "手表" },
          { value: "keyboard", label: "键盘" },
          { value: "mouse", label: "鼠标" },
          { value: "headphones", label: "耳机" },
          { value: "earbuds", label: "入耳式耳机" },
          { value: "speaker", label: "音箱" },
          { value: "guitar", label: "吉他" },
          { value: "other", label: "其他" }
        ],
        form: this.emptyForm(),
        loading: false
      }
    },
    created() {
      this.getDevices();
    },
    methods: {
      emptyForm() {
        return {
          id: null,
          name: "",
          subtitle: "",
          specs: "",
          system: "",
          description: "",
          icon: "laptop",
          image: "",
          category: "主力设备",
          sort: ""
        }
      },
      getDevices() {
        this.loading = true;
        this.$http.get("/webInfo/listAdminDevice", {}, true)
          .then((res) => {
            this.deviceList = this.$common.isEmpty(res.data) ? [] : res.data;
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
      openAdd() {
        this.form = this.emptyForm();
        this.dialogVisible = true;
      },
      openEdit(device) {
        this.form = Object.assign(this.emptyForm(), device, {
          sort: device.sort === null || device.sort === undefined ? "" : device.sort
        });
        this.dialogVisible = true;
      },
      addImage(picture) {
        this.form.image = picture;
      },
      previewImage(url) {
        this.$common.previewImage(url);
      },
      saveDevice() {
        if (this.$common.isEmpty(this.form.name)) {
          this.$message({
            message: "请填写设备名称！",
            type: "warning"
          });
          return;
        }
        let data = Object.assign({}, this.form);
        data.sort = this.$common.isEmpty(data.sort) || isNaN(Number(data.sort)) ? 0 : Number(data.sort);
        let url = data.id ? "/webInfo/updateDevice" : "/webInfo/saveDevice";
        this.$http.post(url, data, true)
          .then(() => {
            this.handleClose();
            this.getDevices();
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
      removeDevice(device) {
        this.$confirm('确认删除「' + device.name + '」？', '提示', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'success',
          center: true
        }).then(() => {
          this.$http.post("/webInfo/deleteDevice", {id: device.id}, true, false)
            .then(() => {
              this.getDevices();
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
        });
      },
      handleClose() {
        this.dialogVisible = false;
        this.form = this.emptyForm();
      }
    }
  }
</script>

<style scoped>
  .device-icon-preview {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 30px;
    height: 30px;
    border-radius: var(--admin-radius-sm);
    background: var(--admin-info-soft);
    color: var(--admin-text-tertiary);
    font-size: 18px;
    vertical-align: middle;
  }

  .device-icon-preview.is-small {
    width: 22px;
    height: 22px;
    margin-right: 6px;
    border-radius: var(--admin-radius-xs);
    font-size: 14px;
  }

  .icon-option {
    display: inline-flex;
    align-items: center;
  }
</style>
