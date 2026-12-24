<template>
  <div class="admin-kpi" :class="toneClass">
    <span class="admin-kpi__label">{{ label }}</span>
    <span class="admin-kpi__value">
      <slot>{{ value }}</slot>
    </span>
    <span v-if="foot || $slots.foot" class="admin-kpi__foot">
      <slot name="foot">{{ foot }}</slot>
    </span>
    <span v-if="icon" class="admin-kpi__icon">
      <el-icon>
        <component :is="icon"/>
      </el-icon>
    </span>
  </div>
</template>

<script>
  /**
   * 后台统计卡片：仪表盘、数据统计等页面的数字块统一使用。
   * tone 控制图标配色（默认主色 / success / warning / danger）。
   */
  export default {
    name: "AdminStatCard",
    props: {
      label: {
        type: String,
        default: ""
      },
      value: {
        type: [String, Number],
        default: ""
      },
      foot: {
        type: String,
        default: ""
      },
      // 图标名或图标组件
      icon: {
        type: [String, Object, Function],
        default: ""
      },
      tone: {
        type: String,
        default: ""
      }
    },
    computed: {
      toneClass() {
        return this.tone ? "is-" + this.tone : "";
      }
    }
  }
</script>
