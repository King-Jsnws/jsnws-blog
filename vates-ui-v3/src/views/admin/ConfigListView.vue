<template>
  <div class="admin-card">
    <admin-page-head title="配置管理" desc="维护系统键值配置，支持私有与公开两种类型。">
      <template #meta>
        <span class="admin-pill is-muted">共 {{ configList.length }} 项</span>
      </template>
      <template #actions>
        <el-button type="primary" icon="Plus" @click="configDialog = true">新增配置</el-button>
      </template>
    </admin-page-head>

    <div class="table-scroll">
      <el-table v-loading="loading" :data="configList" height="75vh" border class="table"
                header-cell-class-name="table-header">
        <el-table-column prop="id" label="ID" width="55" align="center"></el-table-column>
        <el-table-column prop="configName" label="名称" align="center"></el-table-column>
        <el-table-column prop="configKey" label="键名" align="center"></el-table-column>
        <el-table-column prop="configValue" label="键值" align="center"></el-table-column>
        <el-table-column label="类型" align="center">
          <template #default="scope">
            <span v-if="scope.row.configType === '1'">私有</span>
            <span v-else-if="scope.row.configType === '2'">公开</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" align="center">
          <template #default="scope">
            <el-button type="text" @click="editConfig(scope.row)">
              <el-icon><Edit /></el-icon>
              编辑
            </el-button>
            <el-button type="text" style="color: var(--admin-danger)"
                       @click="deleteHandle(scope.row.id)">
              <el-icon><Delete /></el-icon>
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog class="admin-dialog"
               title="配置"
               v-model="configDialog"
               width="480px"
               :before-close="handleClose"
               :append-to-body="true"
               destroy-on-close>
      <el-form :model="config" label-position="top">
        <div class="admin-form-grid">
          <el-form-item label="类型" class="is-full">
            <el-radio-group v-model="config.configType">
              <el-radio-button label="1">私有</el-radio-button>
              <el-radio-button label="2">公开</el-radio-button>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="名称">
            <el-input placeholder="请输入名称" v-model="config.configName"></el-input>
          </el-form-item>
          <el-form-item label="键名">
            <el-input placeholder="请输入键名" v-model="config.configKey"></el-input>
          </el-form-item>
          <el-form-item label="键值" class="is-full">
            <el-input placeholder="请输入键值" v-model="config.configValue"></el-input>
          </el-form-item>
        </div>
      </el-form>

      <template #footer>
        <el-button @click="handleClose()">取消</el-button>
        <el-button type="primary" @click="saveOrEditConfig()">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script>
  export default {
    data() {
      return {
        configDialog: false,
        configList: [],
        // 表格加载态
        loading: false,
        config: {
          id: null,
          configName: "",
          configKey: "",
          configValue: "",
          configType: ""
        }
      }
    },

    computed: {},

    watch: {},

    created() {
      this.getConfigInfo();
    },

    mounted() {

    },

    methods: {
      deleteHandle(id) {
        this.$confirm('确认删除？', '提示', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'success',
          center: true
        }).then(() => {
          this.$http.post("/sysConfig/deleteConfig", {id: id}, true, false)
            .then((res) => {
              this.$message({
                message: "删除成功！",
                type: "success"
              });
              this.getConfigInfo();
              this.handleClose();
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
      saveOrEditConfig() {
        if (this.$common.isEmpty(this.config.configName) ||
          this.$common.isEmpty(this.config.configKey) ||
          this.$common.isEmpty(this.config.configType)) {
          this.$message({
            message: "请完善所有配置信息！",
            type: "error"
          });
          return;
        }

        this.$http.post("/sysConfig/saveOrUpdateConfig", this.config, true)
          .then((res) => {
            this.$message({
              message: "保存成功！",
              type: "success"
            });
            this.getConfigInfo();
            this.handleClose();
          })
          .catch((error) => {
            this.$message({
              message: error.message,
              type: "error"
            });
          });
      },
      editConfig(config) {
        this.configDialog = true;
        this.config.id = config.id;
        this.config.configName = config.configName;
        this.config.configKey = config.configKey;
        this.config.configValue = config.configValue;
        this.config.configType = config.configType;
      },
      handleClose() {
        this.config = {
          id: null,
          configName: "",
          configKey: "",
          configValue: "",
          configType: ""
        };
        this.configDialog = false;
      },
      getConfigInfo() {
        this.loading = true;
        this.$http.get("/sysConfig/listConfig", {}, true)
          .then((res) => {
            if (!this.$common.isEmpty(res.data)) {
              this.configList = res.data;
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
      }
    }
  }
</script>
