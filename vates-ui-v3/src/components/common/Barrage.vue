<template>
  <div class="barrage-container">
    <div v-for="(item, index) in barrageList"
         :key="item.id"
         class="barrage-item"
         :style="itemStyle(index)">
      <img v-if="item.avatar" class="barrage-avatar" :src="item.avatar" alt="">
      <span v-else class="barrage-avatar barrage-avatar-fallback">匿</span>
      <span class="barrage-msg">{{ item.msg }}</span>
    </div>
  </div>
</template>

<script>
  // vue-baberrage 的轻量替代：按轨道循环滚动，保留原组件 barrageList / loop 两个入参
  export default {
    name: 'Barrage',
    props: {
      barrageList: {
        type: Array,
        default: () => []
      },
      loop: {
        type: Boolean,
        default: false
      }
    },
    methods: {
      itemStyle(index) {
        const item = this.barrageList[index] || {}
        const lanes = 5
        // 胶囊高度 40px，轨道间距放大到 48px，保证滚动时上下不重叠、不被裁切
        const laneHeight = 48
        return {
          top: (index % lanes) * laneHeight + 10 + 'px',
          animationDuration: (item.time || 10) + 's',
          animationDelay: index * 0.6 + 's',
          animationIterationCount: this.loop ? 'infinite' : '1'
        }
      }
    }
  }
</script>

<style scoped>
  .barrage-container {
    position: relative;
    width: 100%;
    height: 100%;
    overflow: hidden;
    pointer-events: none;
  }

  /* 胶囊：深色半透明底 + 轻微模糊，无描边，透出背景图同时保证文字可读 */
  .barrage-item {
    position: absolute;
    left: 100%;
    display: inline-flex;
    align-items: center;
    gap: 9px;
    box-sizing: border-box;
    max-width: calc(100vw - 24px);
    height: 40px;
    padding: 0 18px 0 5px;
    border: none;
    border-radius: 999px;
    background: rgba(10, 30, 40, 0.85);
    backdrop-filter: blur(6px) saturate(120%);
    -webkit-backdrop-filter: blur(6px) saturate(120%);
    box-shadow: 0 2px 10px rgba(6, 24, 38, 0.35);
    color: #ffffff;
    font-size: var(--text-md);
    font-weight: 600;
    line-height: var(--leading-md);
    white-space: nowrap;
    /* 单独开启命中测试，鼠标悬停到胶囊上时暂停滚动 */
    pointer-events: auto;
    animation-name: barrage-move;
    animation-timing-function: linear;
    animation-fill-mode: both;
  }

  /* 悬停停住：鼠标移入胶囊时冻结当前帧，移出后继续 */
  .barrage-item:hover {
    animation-play-state: paused;
  }

  /* 头像：24px 圆形白底，无描边 */
  .barrage-avatar {
    flex: 0 0 auto;
    box-sizing: border-box;
    width: 24px;
    height: 24px;
    border: none;
    border-radius: 50%;
    background: #fff;
    object-fit: cover;
  }

  /* 无头像时：白色圆 + 深色「匿」字 */
  .barrage-avatar-fallback {
    display: flex;
    align-items: center;
    justify-content: center;
    border: none;
    background: #fff;
    color: #1f2d36;
    font-size: var(--text-xs);
    font-weight: 700;
    line-height: var(--leading-xs);
  }

  .barrage-msg {
    flex: 0 1 auto;
    min-width: 0;
    display: block;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  @media screen and (max-width: 768px) {
    .barrage-item {
      height: 34px;
      padding: 0 14px 0 4px;
      gap: 7px;
      border-radius: 999px;
      font-size: var(--text-sm);
      line-height: var(--leading-sm);
    }

    .barrage-avatar {
      width: 20px;
      height: 20px;
    }

    .barrage-avatar-fallback {
      font-size: 10px;
    }
  }

  @keyframes barrage-move {
    from {
      transform: translateX(0);
    }
    to {
      transform: translateX(calc(-100vw - 100%));
    }
  }
</style>
