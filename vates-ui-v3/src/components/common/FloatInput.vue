<template>
  <div class="float-field" :class="{ 'is-filled': isFilled, 'has-fill': fill, 'has-placeholder': !!placeholder }" :style="notchStyle">
    <span class="float-border" aria-hidden="true"></span>
    <label ref="label" class="float-label" :for="inputId">{{ label }}</label>
    <!-- 默认用 el-input；留言页这类原生 input（自带按钮/独立背景）通过默认插槽替换 -->
    <el-input
      v-if="!$slots.default"
      :id="inputId"
      class="float-input"
      :model-value="modelValue"
      :placeholder="placeholder"
      v-bind="$attrs"
      @update:model-value="$emit('update:modelValue', $event)"
    />
    <slot v-else></slot>
  </div>
</template>

<script>
  /**
   * 浮动标签输入框：登录页、注册页、找回密码弹窗、留言/评论输入胶囊共用
   * 标签静止时作为占位文字停在输入框内；聚焦或有内容时上浮缩小并骑在上边框线上。
   * 实心输入框（fill）：标签骑在上边框线上，标签本体透明，只在上边框的标签区间
   * 用一条与边框同高、颜色取输入框底色的细条切断边框，因此不产生色块、也不挖空露底。
   * 透明胶囊（留言/评论）：标签背景保持透明，用 clip-path 按标签宽度挖开 1px 边框。
   * 聚焦态由 CSS :focus-within 驱动，键盘 Tab 聚焦同样生效。
   */
  export default {
    name: "FloatInput",
    inheritAttrs: false,
    props: {
      modelValue: {
        type: [String, Number],
        default: ""
      },
      label: {
        type: String,
        required: true
      },
      // 需与 label 的 for 一致，Element Plus 会把 id 透传到原生 input 上
      inputId: {
        type: String,
        required: true
      },
      // 输入框自身有实心底色（白底 / 玻璃底）时为 true：
      // 这类输入框的标签骑线，并在字形背后用同色细条切断边框，见 .has-fill 样式
      fill: {
        type: Boolean,
        default: false
      },
      // 可选的独立占位文案：填写后，空闲未聚焦时隐藏浮动标签、显示原生 placeholder，
      // 聚焦或有内容时恢复标签上浮；不填则保持「标签即占位」的原有行为
      placeholder: {
        type: String,
        default: ""
      }
    },
    emits: ["update:modelValue"],
    data() {
      return {
        // 上浮后标签的渲染宽度（px），决定上边框缺口宽度
        notchWidth: 0
      };
    },
    computed: {
      isFilled() {
        return this.modelValue !== null
          && this.modelValue !== undefined
          && String(this.modelValue).length > 0;
      },
      notchStyle() {
        return {
          "--float-notch-width": this.notchWidth + "px"
        };
      }
    },
    watch: {
      label() {
        this.$nextTick(this.measureLabel);
      }
    },
    mounted() {
      this.measureLabel();
      window.addEventListener("resize", this.measureLabel);
      // 字体加载完成后文字宽度会变，重新量一次
      if (document.fonts && document.fonts.ready) {
        document.fonts.ready.then(this.measureLabel).catch(() => {});
      }
    },
    beforeUnmount() {
      window.removeEventListener("resize", this.measureLabel);
    },
    methods: {
      /**
       * 缺口宽度 = 标签静止时的布局宽度 × 上浮缩放比例（0.8），再左右各放 2px 余量。
       * 天然跟随「账号」「账号 / 邮箱 / 手机号」「确认密码」等长短不同的文案，不写死。
       * 余量单独加：缺口必须比标签盒先张开，字形贴着盒边时也不会被端点切到；
       * 同时让出缩放后 padding 的收缩误差，缺口不会被文字墨迹顶到。
       */
      measureLabel() {
        const label = this.$refs.label;
        if (!label) {
          return;
        }
        this.notchWidth = Math.round((label.offsetWidth * 0.8 + 4) * 100) / 100;
      }
    }
  }
</script>

<style scoped>
  .float-field {
    position: relative;
    margin-bottom: var(--float-margin-bottom, 16px);
    /* 圆角、缺口起点、标签配色可由使用方按自己的输入框规格覆盖 */
    --float-radius: 4px;
    --float-notch-left: 12px;
    --float-border-color: rgba(148, 163, 184, 0.35);
    --float-label-color: var(--maxGreyFont);
    --float-label-active-color: var(--fontColor);
    --float-accent-color: var(--floatAccent);
    --float-label-size: 0.9rem;
    /* 上浮标签始终透明；骑线时可给一层与页面底色一致的极细描边，避免字形和边框糊在一起 */
    --float-label-halo: transparent;
    /* 缺口高度只需盖住 1px 上边框，再留 2px 余量 */
    --float-notch-height: 3px;
    /* 缺口比标签盒左右各多 2px，先于字形张开 */
    --float-notch-start: calc(var(--float-notch-left) - 2px);
  }

  /* 自绘边框：替换 el-input 自带的 inset 阴影，才能在上边框真正开缺口 */
  .float-border {
    position: absolute;
    inset: 0;
    border: 1px solid var(--float-border-color);
    border-radius: var(--float-radius);
    pointer-events: none;
    /* el-input 自带背景绘制在后续兄弟节点上，边框层必须抬高一层才可见 */
    z-index: 1;
    /* 静止态缺口宽度为 0：多边形点重合、等于没挖，
       和上浮态保持同样的点数，切换时缺口随标签一起张开/收合，不会有突跳 */
    clip-path: polygon(
      0 0,
      var(--float-notch-start) 0,
      var(--float-notch-start) 0,
      var(--float-notch-start) 0,
      var(--float-notch-start) 0,
      100% 0,
      100% 100%,
      0 100%
    );
    transition: border-color 0.18s ease, clip-path 0.18s ease;
  }

  .float-field :deep(.el-input__wrapper),
  .float-field :deep(.el-input__wrapper.is-focus),
  .float-field :deep(.el-input__wrapper:hover) {
    box-shadow: none !important;
  }

  /* 上浮后：在上边框的标签区间挖空，标签背后完全透明（不是铺一块底色）。
     用 clip-path 而不是 mask-composite：mask 的多层合成在部分浏览器/内核里不生效，
     会退化成「整条边框不透明」，表现为标签飞上去但缺口没开。 */
  .float-field:not(.has-fill):focus-within .float-border,
  .float-field:not(.has-fill).is-filled .float-border {
    clip-path: polygon(
      0 0,
      var(--float-notch-start) 0,
      var(--float-notch-start) var(--float-notch-height),
      calc(var(--float-notch-start) + var(--float-notch-width)) var(--float-notch-height),
      calc(var(--float-notch-start) + var(--float-notch-width)) 0,
      100% 0,
      100% 100%,
      0 100%
    );
  }

  .float-field:focus-within .float-border {
    border-color: var(--float-accent-color);
  }

  .float-label {
    position: absolute;
    left: var(--float-notch-left);
    top: 50%;
    transform: translateY(-50%);
    max-width: calc(100% - 56px);
    padding: 0 6px;
    font-size: var(--float-label-size);
    line-height: 1.2;
    color: var(--float-label-color);
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
    pointer-events: none;
    /* 输入框背景绘制在标签之上，需抬高标签层级 */
    z-index: 2;
    transform-origin: left center;
    background: transparent;
    text-shadow:
      1px 0 0 var(--float-label-halo),
      -1px 0 0 var(--float-label-halo),
      0 1px 0 var(--float-label-halo),
      0 -1px 0 var(--float-label-halo);
    transition: top 0.18s ease, transform 0.18s ease, color 0.18s ease;
  }

  /* 聚焦或有内容：标签骑在上边框线上，字号缩小，颜色随主题。
     line-height 为 1.2（盒高 1.2em，缩放后 0.96em），-50% 让缩放后的盒中心落在
     field 顶边，再 +0.5px 与 1px 边框线的中心重合，形成跨线居中的观感。 */
  .float-field:focus-within .float-label,
  .float-field.is-filled .float-label {
    top: 0;
    transform: translateY(calc(-50% + 0.5px)) scale(0.8);
    color: var(--float-label-active-color);
  }

  .float-field:focus-within .float-label {
    color: var(--float-accent-color);
  }

  /* 独立占位模式：空闲且未聚焦时标签让位给原生 placeholder */
  .float-field.has-placeholder:not(:focus-within):not(.is-filled) .float-label {
    opacity: 0;
  }

  .float-field.has-placeholder .float-label {
    transition: top 0.18s ease, transform 0.18s ease, color 0.18s ease, opacity 0.18s ease;
  }

  /* 独立占位模式下，标签接管后隐藏原生 placeholder，避免两段文字重叠 */
  .float-field.has-placeholder:focus-within :deep(input::placeholder),
  .float-field.has-placeholder.is-filled :deep(input::placeholder) {
    color: transparent;
  }

  /* 实心输入框（登录 / 注册 / 找回密码）：骑线标签的上半截落在表单面板上、
     下半截落在输入框内，两处底色不同（面板 --glassBg vs 输入框 --glassInputBg），
     所以不能给整块标签铺底色，否则面板一侧会露出色块。
     改为标签本体保持透明，只用一条与边框同高、颜色取输入框底色的细条压在边框上，
     在字形背后把 1px 边框切断：视觉上是边框到标签处自然断开，且不产生任何色块。
     细条宽高按标签缩放前的尺寸给：高 2px 缩放后约 1.6px，刚好盖住 1px 边框；
     left/right 为 0，连同左右各 6px 的 padding 一起断开，字形不贴断口边缘。 */
  .float-field.has-fill:focus-within .float-label::after,
  .float-field.has-fill.is-filled .float-label::after {
    content: "";
    position: absolute;
    left: 0;
    right: 0;
    top: calc(50% - 1px);
    height: 2px;
    background: var(--float-label-bg, var(--glassInputBg, #ffffff));
    pointer-events: none;
    z-index: -1;
  }

  @media (prefers-reduced-motion: reduce) {
    .float-label,
    .float-border {
      transition: none;
    }
  }
</style>
