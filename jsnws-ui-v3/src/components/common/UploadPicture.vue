<template>
  <div :class="{ 'upload-admin': isAdmin }">
    <el-upload
      class="upload-demo"
      ref="upload"
      multiple
      drag
      :action="$store.state.sysConfig.qiniuUrl"
      :on-change="handleChange"
      :before-upload="beforeUpload"
      :on-success="handleSuccess"
      :on-error="handleError"
      :on-remove="handleRemove"
      :http-request="customUpload"
      :list-type="listType"
      :accept="accept"
      :limit="maxNumber"
      :auto-upload="false">
      <div class="el-upload__text">
        <svg viewBox="0 0 1024 1024" width="40" height="40">
          <path
            d="M666.2656 629.4528l-113.7664-112.4864c-20.7872-20.5824-54.3232-20.5312-75.1104 0.1024l-113.3056 112.4864c-20.8896 20.736-21.0432 54.528-0.256 75.4688 20.736 20.8896 54.528 21.0432 75.4688 0.256l22.6304-22.4256v189.5936c0 29.44 23.9104 53.3504 53.3504 53.3504s53.3504-23.9104 53.3504-53.3504v-189.5424l22.6816 22.4256a53.1456 53.1456 0 0 0 37.5296 15.4112c13.7728 0 27.4944-5.2736 37.9392-15.8208 20.6336-20.9408 20.4288-54.7328-0.512-75.4688z"
            fill="#FFE37B"></path>
          <path
            d="M820.992 469.504h-5.376c-3.072-163.328-136.3456-294.8096-300.4416-294.8096S217.856 306.1248 214.784 469.504H209.408c-100.7104 0-182.3744 81.664-182.3744 182.3744s81.664 182.3744 182.3744 182.3744h209.7664V761.856c-30.208 5.5808-62.464-3.3792-85.6576-26.7264-37.3248-37.5808-37.0688-98.5088 0.512-135.7824l113.3056-112.4864c37.2224-36.9664 97.8432-37.0176 135.168-0.1536l113.7664 112.4864c18.2272 18.0224 28.3648 42.0864 28.5184 67.7376 0.1536 25.6512-9.728 49.8176-27.7504 68.0448a95.40096 95.40096 0 0 1-68.3008 28.5184c-5.9392 0-11.776-0.512-17.5104-1.5872v72.3456h209.7664c100.7104 0 182.3744-81.664 182.3744-182.3744S921.7024 469.504 820.992 469.504z"
            fill="#8C7BFD"></path>
        </svg>
        <div>
          {{ isAdmin ? (listType === "picture" ? "点击或拖拽图片到此处上传" : "点击或拖拽文件到此处上传") : "拖拽上传 / 点击上传" }}
        </div>
      </div>
      <template #tip>
        <div v-if="listType === 'picture'" class="el-upload__tip">
          一次最多上传{{maxNumber}}张图片，且每张图片不超过{{maxSize}}M！
        </div>
        <div v-else class="el-upload__tip">
          一次最多上传{{maxNumber}}个文件，且每个文件不超过{{maxSize}}M！
        </div>
      </template>
    </el-upload>

    <div class="upload-submit">
      <el-button v-if="isAdmin" type="primary" plain size="small" @click="submitUpload">开始上传</el-button>
      <el-button v-else class="ui-btn ui-btn--sm ui-btn--primary" @click="submitUpload">上传</el-button>
    </div>
  </div>
</template>

<script>
  import upload from '../../utils/ajaxUpload';
  import { ElUpload } from 'element-plus';
  import 'element-plus/es/components/upload/style/css.mjs';

  export default {
    components: {
      ElUpload
    },
    props: {
      isAdmin: {
        type: Boolean,
        default: false
      },
      prefix: {
        type: String,
        default: ""
      },
      listType: {
        type: String,
        default: "picture"
      },
      storeType: {
        type: String,
        default: localStorage.getItem("defaultStoreType")
      },
      accept: {
        type: String,
        default: "image/*"
      },
      maxSize: {
        type: Number,
        default: 5
      },
      maxNumber: {
        type: Number,
        default: 5
      },
      registerResource: {
        type: Boolean,
        default: false
      }
    },

    data() {
      return {}
    },

    computed: {},

    watch: {},

    created() {
    },

    mounted() {

    },

    methods: {
      submitUpload() {
        this.$refs.upload.submit();
      },

      customUpload(options) {
        let suffix = "";
        if (options.file.name.lastIndexOf('.') !== -1) {
          suffix = options.file.name.substring(options.file.name.lastIndexOf('.'));
        }

        let key = this.prefix + "/" + (!this.$common.isEmpty(this.$store.state.currentUser.username) ? (this.$store.state.currentUser.username.replace(/[^a-zA-Z]/g, '') + this.$store.state.currentUser.id) : (this.$store.state.currentAdmin.username.replace(/[^a-zA-Z]/g, '') + this.$store.state.currentAdmin.id)) + new Date().getTime() + Math.floor(Math.random() * 1000) + suffix;

        if (this.storeType === "local") {
          let fd = new FormData();
          fd.append("file", options.file);
          fd.append("originalName", options.file.name);
          fd.append("key", key);
          fd.append("relativePath", key);
          fd.append("type", this.prefix);
          fd.append("storeType", this.storeType);
          if (this.registerResource) {
            fd.append("register", "true");
          }

          return this.$http.upload(this.$constant.baseURL + "/resource/upload", fd, this.isAdmin, options);
        } else if (this.storeType === "qiniu") {
          const xhr = new XMLHttpRequest();
          xhr.open('get', this.$constant.baseURL + "/qiniu/getUpToken?key=" + key, false);
          if (this.isAdmin) {
            xhr.setRequestHeader("Authorization", localStorage.getItem("adminToken"));
          } else {
            xhr.setRequestHeader("Authorization", localStorage.getItem("userToken"));
          }

          try {
            xhr.send();
            const res = JSON.parse(xhr.responseText);
            if (res !== null && res.hasOwnProperty("code") && res.code === 200) {
              options.data = {
                token: res.data,
                key: key
              };
              return upload(options);
            } else if (res !== null && res.hasOwnProperty("code") && res.code !== 200) {
              return Promise.reject(res.message);
            } else {
              return Promise.reject("服务异常！");
            }
          } catch (e) {
            return Promise.reject(e.message);
          }
        }
      },

      // 文件上传成功时的钩子
      handleSuccess(response, file, fileList) {
        let url;
        if (this.storeType === "local") {
          url = response.data;
        } else if (this.storeType === "qiniu") {
          url = this.$store.state.sysConfig['qiniu.downloadUrl'] + response.key;
          this.$common.saveResource(this, this.prefix, url, file.size, file.raw.type, file.name, "qiniu", this.isAdmin);
        }
        this.$emit("addPicture", url);
      },
      handleError(err, file, fileList) {
        this.$message({
          message: err,
          type: "error"
        });
      },
      // 上传文件之前的钩子，参数为上传的文件，若返回 false 或者返回 Promise 且被 reject，则停止上传
      beforeUpload(file) {
      },
      // 文件列表移除文件时的钩子
      handleRemove(file, fileList) {
      },
      // 添加文件、上传成功和上传失败时都会被调用
      handleChange(file, fileList) {
        let flag = false;

        if (file.size > this.maxSize * 1024 * 1024) {
          this.$message({
            message: "图片最大为" + this.maxSize + "M！",
            type: "warning"
          });
          flag = true;
        }

        if (flag) {
          fileList.splice(fileList.size - 1, 1);
        }
      }
    }
  }
</script>

<style scoped>

  .upload-submit {
    margin-top: 20px;
    text-align: center;
  }

  /* 后台统一风格：浅底虚线框 + 主题蓝色文字，去掉原彩色图标与绿色按钮 */
  .upload-admin {
    width: 100%;
  }

  .upload-admin :deep(.el-upload) {
    width: 100%;
  }

  .upload-admin :deep(.el-upload-dragger) {
    width: 100%;
    padding: 18px 12px;
    border: 1px dashed var(--cardBorder);
    border-radius: var(--radius-md);
    background: var(--subtleBg);
    transition: border-color .2s, background-color .2s;
  }

  .upload-admin :deep(.el-upload-dragger:hover) {
    border-color: #4c6fff;
    background: var(--blueSoftBg);
  }

  .upload-admin :deep(.el-upload__text svg) {
    display: none;
  }

  .upload-admin :deep(.el-upload__text) {
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
    color: #4c6fff;
  }

  .upload-admin :deep(.el-upload__text::before) {
    content: "+";
    display: block;
    width: 22px;
    height: 22px;
    margin: 0 auto 6px;
    border-radius: 50%;
    background: var(--el-color-primary-light-9);
    color: #4c6fff;
    font-size: var(--text-md);
    line-height: var(--leading-md);
    line-height: 22px;
    text-align: center;
  }

  .upload-admin :deep(.el-upload__tip) {
    margin-top: 6px;
    font-size: var(--text-xs);
    line-height: var(--leading-xs);
    color: var(--greyFont);
  }

  .upload-admin :deep(.el-upload-list--picture) {
    margin: 8px 0 0;
  }

  .upload-admin :deep(.el-upload-list--picture .el-upload-list__item) {
    border-radius: var(--radius-sm);
  }

  .upload-admin .upload-submit {
    margin-top: 10px;
    text-align: right;
  }
</style>
