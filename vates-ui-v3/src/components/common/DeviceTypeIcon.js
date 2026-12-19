import { h } from 'vue'

/**
 * 设备类型图标：按后台配置的 icon 标识渲染内联 SVG。
 * 前台设备卡与后台设备管理预览共用。
 */
export const DeviceTypeIcon = {
  name: 'DeviceTypeIcon',
  props: {
    type: {type: String, default: 'laptop'}
  },
  render() {
    const svg = (children) => h('svg', {
      viewBox: '0 0 24 24',
      width: '1em',
      height: '1em',
      fill: 'none',
      'aria-hidden': 'true'
    }, children)
    const phone = svg([
      h('rect', {x: 7, y: 2.4, width: 10, height: 19.2, rx: 2.6, fill: 'currentColor'}),
      h('rect', {x: 9.4, y: 5, width: 5.2, height: 12.6, rx: 1, fill: 'var(--panelBg, #ffffff)'}),
      h('circle', {cx: 12, cy: 19.4, r: 0.9, fill: 'var(--panelBg, #ffffff)'})
    ])
    const tablet = svg([
      h('rect', {x: 4, y: 2.8, width: 16, height: 18.4, rx: 2.4, fill: 'currentColor'}),
      h('path', {
        d: 'M10.2 18.6h3.6',
        stroke: 'var(--panelBg, #ffffff)',
        'stroke-width': 1.4,
        'stroke-linecap': 'round'
      })
    ])
    const watch = svg([
      h('rect', {x: 9.2, y: 1.2, width: 5.6, height: 4.2, rx: 1.4, fill: 'currentColor'}),
      h('rect', {x: 9.2, y: 18.6, width: 5.6, height: 4.2, rx: 1.4, fill: 'currentColor'}),
      h('rect', {x: 6.4, y: 4.6, width: 11.2, height: 14.8, rx: 3.4, fill: 'currentColor'}),
      h('rect', {x: 17.6, y: 9.2, width: 1.6, height: 2.8, rx: 0.8, fill: 'currentColor'}),
      h('rect', {x: 8.6, y: 6.8, width: 6.8, height: 10.4, rx: 1.8, fill: 'var(--panelBg, #ffffff)'})
    ])
    const desktop = svg([
      h('rect', {x: 1.8, y: 4.2, width: 13.4, height: 9.6, rx: 1.8, fill: 'currentColor'}),
      h('rect', {x: 7.4, y: 13.8, width: 2.2, height: 3.2, fill: 'currentColor'}),
      h('rect', {x: 4.8, y: 17, width: 7.4, height: 1.9, rx: 0.95, fill: 'currentColor'}),
      h('rect', {x: 16.6, y: 4.2, width: 5.6, height: 16.8, rx: 1.8, fill: 'currentColor'}),
      h('rect', {x: 18.2, y: 6.6, width: 2.4, height: 1.5, rx: 0.75, fill: 'var(--panelBg, #ffffff)'}),
      h('circle', {cx: 19.4, cy: 17.9, r: 1.1, fill: 'var(--panelBg, #ffffff)'})
    ])
    const earbuds = svg([
      h('circle', {cx: 7.2, cy: 7.4, r: 4, fill: 'currentColor'}),
      h('rect', {x: 5.4, y: 9.6, width: 3.6, height: 10.2, rx: 1.8, fill: 'currentColor'}),
      h('circle', {cx: 16.8, cy: 7.4, r: 4, fill: 'currentColor'}),
      h('rect', {x: 15, y: 9.6, width: 3.6, height: 10.2, rx: 1.8, fill: 'currentColor'}),
      h('circle', {cx: 7.2, cy: 6.4, r: 1.1, fill: 'var(--panelBg, #ffffff)'}),
      h('circle', {cx: 16.8, cy: 6.4, r: 1.1, fill: 'var(--panelBg, #ffffff)'})
    ])
    switch (this.type) {
      case 'phone':
        return phone
      case 'tablet':
        return tablet
      case 'watch':
        return watch
      case 'desktop':
        return desktop
      case 'keyboard':
        return svg([
          h('rect', {x: 2, y: 6.4, width: 20, height: 11.2, rx: 2, fill: 'currentColor'}),
          h('path', {
            d: 'M5.2 9.6h.01M8.4 9.6h.01M11.6 9.6h.01M14.8 9.6h.01M18 9.6h.01M5.2 12.4h.01M8.4 12.4h.01M11.6 12.4h.01M14.8 12.4h.01M18 12.4h.01M8 15.2h8',
            stroke: 'var(--panelBg, #ffffff)',
            'stroke-width': 1.5,
            'stroke-linecap': 'round'
          })
        ])
      case 'mouse':
        return svg([
          h('rect', {x: 7, y: 2.6, width: 10, height: 18.8, rx: 5, fill: 'currentColor'}),
          h('path', {
            d: 'M12 6v4.4',
            stroke: 'var(--panelBg, #ffffff)',
            'stroke-width': 1.6,
            'stroke-linecap': 'round'
          })
        ])
      case 'headphones':
        return svg([
          h('path', {
            d: 'M4 14v-2a8 8 0 0 1 16 0v2',
            stroke: 'currentColor',
            'stroke-width': 2.2,
            'stroke-linecap': 'round'
          }),
          h('rect', {x: 2.8, y: 13, width: 4.4, height: 7.4, rx: 1.8, fill: 'currentColor'}),
          h('rect', {x: 16.8, y: 13, width: 4.4, height: 7.4, rx: 1.8, fill: 'currentColor'})
        ])
      case 'earbuds':
        return earbuds
      case 'speaker':
        return svg([
          h('rect', {x: 5.2, y: 2.4, width: 13.6, height: 19.2, rx: 2.6, fill: 'currentColor'}),
          h('circle', {cx: 12, cy: 15, r: 3.1, fill: 'var(--panelBg, #ffffff)'}),
          h('circle', {cx: 12, cy: 6.2, r: 1.4, fill: 'var(--panelBg, #ffffff)'})
        ])
      case 'guitar':
        return svg([
          h('path', {
            d: 'M14.8 2.6l2.6 2.6-5.4 5.4 1.4 1.4-2 2-1.4-1.4-3.6 3.6a3.4 3.4 0 1 0 2.4 2.4l3.6-3.6-1.4-1.4 2-2 1.4 1.4 5.4-5.4 2.6 2.6',
            stroke: 'currentColor',
            'stroke-width': 1.8,
            'stroke-linecap': 'round',
            'stroke-linejoin': 'round'
          })
        ])
      case 'monitor':
        return svg([
          h('rect', {x: 2.4, y: 3.6, width: 19.2, height: 12.8, rx: 2.2, fill: 'currentColor'}),
          h('circle', {cx: 18.6, cy: 13.4, r: 0.85, fill: 'var(--panelBg, #ffffff)'}),
          h('path', {d: 'M9 20.4h6', stroke: 'currentColor', 'stroke-width': 2, 'stroke-linecap': 'round'}),
          h('path', {d: 'M12 16.4v4', stroke: 'currentColor', 'stroke-width': 2})
        ])
      case 'other':
        return phone
      default:
        // 笔记本：屏幕 + 底座
        return svg([
          h('rect', {x: 4, y: 4.4, width: 16, height: 10.8, rx: 2, fill: 'currentColor'}),
          h('path', {
            d: 'M2.4 18.4h19.2l-1.4 2H3.8z',
            fill: 'currentColor'
          })
        ])
    }
  }
}
