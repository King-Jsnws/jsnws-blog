<template>
  <div>
    <!-- 两句诗：与归档、标签等页面共用同一组件 -->
    <div class="my-animation-slide-top">
      <TwoPoem :isHitokoto="false"></TwoPoem>
    </div>

    <div class="devices-page my-animation-slide-bottom">
      <!-- 左栏：与归档页同一套侧栏，日历在右栏 -->
      <aside class="devices-aside">
        <MyAside hide-calendar
                 @selectSort="selectSort"
                 @selectArticle="selectArticle"></MyAside>
      </aside>

      <main class="devices-main">
        <!-- 页头卡：沿用归档页标题卡外壳 -->
        <section class="devices-head-card">
          <div class="page-head-row">
            <span class="page-head-icon" aria-hidden="true"><DeviceSolidIcon /></span>
            <h1 class="devices-head-title">我的设备</h1>
            <span v-if="!loading && !error" class="devices-count">{{ devices.length }} 台</span>
          </div>
          <p class="devices-head-sub">一些每天陪我写代码、打游戏、听歌和折腾东西的家伙。</p>
        </section>

        <section class="devices-card">
          <div v-if="loading" class="devices-state">正在读取设备信息…</div>

          <div v-else-if="error" class="devices-state">
            <p>{{ error }}</p>
            <p class="state-tip">请稍后重试</p>
          </div>

          <p v-else-if="devices.length === 0" class="device-empty">暂无设备</p>

          <template v-else>
            <section v-for="group in groups" :key="group.name" class="device-group">
              <div class="group-head">
                <h2 class="group-title">{{ group.name }}</h2>
                <span class="group-count">{{ group.items.length }} 台</span>
              </div>

              <div class="device-grid">
                <article v-for="device in group.items" :key="device.id" class="device-card">
                  <span class="device-icon" aria-hidden="true">
                    <img v-if="device.image" class="device-image" :src="device.image" :alt="device.name">
                    <DeviceTypeIcon v-else :type="device.icon" />
                  </span>
                  <div class="device-body">
                    <div class="device-title-row">
                      <h3 class="device-name" :title="device.name">{{ device.name }}</h3>
                      <span v-if="device.subtitle" class="device-sub">{{ device.subtitle }}</span>
                    </div>
                    <p v-if="device.description" class="device-desc">{{ device.description }}</p>
                    <div v-if="deviceTags(device).length" class="device-tags">
                      <span v-for="tag in deviceTags(device)" :key="tag" class="device-tag">{{ tag }}</span>
                    </div>
                  </div>
                </article>
              </div>
            </section>
          </template>
        </section>
      </main>

      <!-- 右栏：与归档页同一套侧栏模块 -->
      <aside class="devices-side">
        <ArchiveSidebar></ArchiveSidebar>
      </aside>
    </div>

    <MyFooter></MyFooter>
  </div>
</template>

<script>
  import TwoPoem from '../components/common/TwoPoem.vue'
  import MyAside from '../components/common/MyAside.vue'
  import ArchiveSidebar from '../components/common/ArchiveSidebar.vue'
  import MyFooter from '../components/common/MyFooter.vue'
  import { DeviceSolidIcon } from '../components/common/DeviceSolidIcon'
  import { DeviceTypeIcon } from '../components/common/DeviceTypeIcon'
  export default {
    name: 'DevicesView',
    components: {
      TwoPoem,
      MyAside,
      ArchiveSidebar,
      MyFooter,
      DeviceSolidIcon,
      DeviceTypeIcon
    },
    data() {
      return {
        loading: false,
        error: '',
        devices: []
      }
    },
    computed: {
      // 固定分组顺序与参考页一致，未在列表中的分类排在后面
      groups() {
        const order = ['主力设备', '桌面日常', '音乐角落']
        const map = new Map()
        this.devices.forEach((device) => {
          const name = device.category && device.category.trim() ? device.category.trim() : '其他设备'
          if (!map.has(name)) {
            map.set(name, [])
          }
          map.get(name).push(device)
        })
        return Array.from(map.entries())
          .sort((a, b) => {
            const indexA = order.indexOf(a[0])
            const indexB = order.indexOf(b[0])
            return (indexA < 0 ? order.length : indexA) - (indexB < 0 ? order.length : indexB)
          })
          .map(([name, items]) => ({name, items}))
      }
    },
    created() {
      this.loadDevices()
    },
    methods: {
      loadDevices() {
        this.loading = true
        this.error = ''
        this.$http.get(this.$constant.baseURL + '/webInfo/listDevice')
          .then((res) => {
            this.devices = this.$common.isEmpty(res.data) ? [] : res.data
          })
          .catch((error) => {
            this.error = error.message || '设备信息加载失败'
          })
          .finally(() => {
            this.loading = false
          })
      },
      deviceTags(device) {
        const tags = []
        if (device.specs) {
          device.specs.split(/[,，、]/).forEach((item) => {
            const text = item.trim()
            if (text) {
              tags.push(text)
            }
          })
        }
        if (device.system && device.system.trim()) {
          tags.push(device.system.trim())
        }
        return tags
      },
      selectSort(sort) {
        this.$router.push({name: 'category', params: {slug: sort.slug || String(sort.id)}})
      },
      selectArticle(articleSearch) {
        if (!this.$common.isEmpty(articleSearch)) {
          this.$router.push({path: '/'})
        }
      }
    }
  }
</script>

<style scoped>
  .devices-page {
    /* 栅格与归档页一致：<768 单列；768–1279 左+主；≥1280 三栏 280/1fr/280 */
    display: grid;
    grid-template-columns: minmax(0, 1fr);
    gap: var(--ui-page-gap);
    align-items: start;
    width: var(--ui-page-inline);
    max-width: var(--ui-page-width);
    margin: 0 auto;
    padding: var(--ui-page-top-banner) var(--ui-page-gutter) var(--ui-page-bottom);
    background: var(--ui-page-bg);
    --dev-75: rgba(0, 0, 0, 0.75);
    --dev-50: rgba(0, 0, 0, 0.5);
    --dev-30: rgba(0, 0, 0, 0.3);
    --dev-line: rgba(0, 0, 0, 0.1);
    --dev-icon-bg: rgba(0, 0, 0, 0.04);
    --dev-hover: rgba(0, 0, 0, 0.03);
    --dev-chip: rgba(120, 120, 120, 0.1);
  }

  html.dark .devices-page {
    --dev-75: rgba(255, 255, 255, 0.75);
    --dev-50: rgba(255, 255, 255, 0.5);
    --dev-30: rgba(255, 255, 255, 0.3);
    --dev-line: rgba(255, 255, 255, 0.12);
    --dev-icon-bg: rgba(255, 255, 255, 0.06);
    --dev-hover: rgba(255, 255, 255, 0.06);
    --dev-chip: rgba(224, 224, 224, 0.1);
  }

  .devices-aside {
    display: none;
    grid-template-columns: minmax(0, 1fr);
    gap: 16px;
    align-content: start;
    min-width: 0;
  }

  .devices-side {
    display: none;
    min-width: 0;
  }

  .devices-main {
    min-width: 0;
  }

  /* 标题卡与归档页同规格 */
  .devices-head-card {
    margin-bottom: var(--ui-page-gap);
    padding: var(--ui-card-padding-y) var(--ui-card-padding-x);
    border: var(--ui-card-border);
    border-radius: var(--ui-card-radius);
    background: var(--ui-card-bg);
    box-shadow: var(--ui-card-shadow);
  }

  .devices-head-title {
    margin: 0;
    font-size: var(--text-xl);
    line-height: 32px;
    font-weight: 700;
    color: var(--ui-title-color);
  }

  .devices-count {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    height: 24px;
    padding: 0 10px;
    margin-left: auto;
    border-radius: 999px;
    background: color-mix(in srgb, var(--ui-accent) 14%, transparent);
    color: var(--ui-accent);
    font-size: var(--text-xs);
    line-height: 16px;
    font-weight: 700;
  }

  .devices-head-sub {
    margin: 8px 0 0;
    font-size: var(--text-sm);
    line-height: 20px;
    color: var(--dev-50);
  }

  .devices-card {
    padding: 24px 32px;
    border: var(--ui-card-border);
    border-radius: var(--ui-card-radius);
    background: var(--ui-card-bg);
    box-shadow: var(--ui-card-shadow);
  }

  .devices-state {
    padding: 56px 0;
    text-align: center;
    font-size: var(--text-sm);
    line-height: var(--leading-sm);
    color: var(--dev-50);
  }

  .state-tip {
    margin-top: 6px;
    opacity: 0.8;
  }

  .device-group + .device-group {
    margin-top: 28px;
  }

  .group-head {
    display: flex;
    align-items: baseline;
    gap: 10px;
    margin-bottom: 14px;
    min-width: 0;
  }

  .group-title {
    margin: 0;
    flex: none;
    font-size: var(--text-lg, 18px);
    line-height: 26px;
    font-weight: 700;
    color: var(--dev-75);
  }

  .group-count {
    flex: none;
    font-size: var(--text-xs);
    line-height: 18px;
    color: var(--dev-30);
  }

  .device-grid {
    display: grid;
    grid-template-columns: minmax(0, 1fr);
    gap: 16px;
  }

  /* 设备卡：参考页的「左图标 + 右信息」卡片，1px 描边、16px 圆角、悬停轻投影 */
  .device-card {
    display: flex;
    align-items: flex-start;
    gap: 16px;
    padding: 16px;
    border: 1px solid var(--dev-line);
    border-radius: var(--ui-card-radius);
    background: var(--ui-card-bg);
    transition: border-color 0.2s ease, box-shadow 0.2s ease, background 0.2s ease;
  }

  .device-card:hover {
    background: var(--dev-hover);
    box-shadow: 0 8px 24px rgba(0, 0, 0, 0.08);
  }

  html.dark .device-card:hover {
    box-shadow: 0 10px 26px rgba(0, 0, 0, 0.4);
  }

  .device-icon {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    flex: none;
    width: 48px;
    height: 48px;
    overflow: hidden;
    border-radius: 12px;
    background: var(--dev-icon-bg);
    color: var(--dev-50);
    font-size: 26px;
    /* 图标内部镂空取卡片底色，避免手机/平板描边出现白线 */
    --panelBg: var(--ui-card-bg);
    transition: transform 0.2s ease, color 0.2s ease;
  }

  .device-card:hover .device-icon {
    transform: scale(1.08);
    color: var(--ui-accent);
  }

  .device-image {
    width: 100%;
    height: 100%;
    object-fit: cover;
  }

  .device-body {
    flex: 1 1 auto;
    min-width: 0;
  }

  .device-title-row {
    display: flex;
    align-items: center;
    gap: 8px;
    min-width: 0;
  }

  .device-name {
    margin: 0;
    overflow: hidden;
    font-size: var(--text-md);
    line-height: 24px;
    font-weight: 700;
    color: var(--dev-75);
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .device-sub {
    flex: none;
    font-size: var(--text-xs);
    line-height: 18px;
    color: var(--dev-30);
  }

  .device-desc {
    margin: 4px 0 0;
    font-size: var(--text-sm);
    line-height: 20px;
    color: var(--dev-50);
  }

  .device-tags {
    display: flex;
    flex-wrap: wrap;
    gap: 6px;
    margin-top: 10px;
  }

  .device-tag {
    display: inline-flex;
    align-items: center;
    height: 20px;
    padding: 0 8px;
    border-radius: 5px;
    background: var(--dev-chip);
    color: var(--dev-50);
    font-size: 11px;
    line-height: 20px;
    white-space: nowrap;
  }

  .device-empty {
    margin: 4px 0 0;
    padding: 40px 0;
    border: 1px dashed var(--dev-line);
    border-radius: var(--ui-card-radius);
    text-align: center;
    font-size: var(--text-sm);
    line-height: 20px;
    color: var(--dev-30);
  }

  @media (min-width: 768px) {
    .devices-page {
      grid-template-columns: var(--ui-aside-width) minmax(0, 1fr);
    }

    .devices-aside {
      display: grid;
    }

    .device-grid {
      grid-template-columns: repeat(2, minmax(0, 1fr));
    }

    .device-icon {
      width: 56px;
      height: 56px;
      font-size: 30px;
    }
  }

  @media (min-width: 1280px) {
    .devices-page {
      grid-template-columns: var(--ui-aside-width) minmax(0, 1fr) var(--ui-aside-width);
    }

    .devices-side {
      display: grid;
    }
  }

  @media screen and (max-width: 767px) {
    .devices-card {
      padding: 18px 16px;
    }

    .device-card {
      padding: 14px;
    }
  }
</style>
