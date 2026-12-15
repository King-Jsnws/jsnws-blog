import { h } from 'vue'

// 哔哩哔哩：小电视造型（圆角电视框 + 顶部天线 + 两个实心圆点）
// 前台导航与后台侧栏共用，保证两处图标一致
export default {
  name: 'BilibiliSolidIcon',
  render() {
    return h('svg', {
      viewBox: '0 0 24 24',
      width: '1em',
      height: '1em',
      fill: 'none',
      'aria-hidden': 'true'
    }, [
      h('rect', {
        x: 2.8,
        y: 6,
        width: 18.4,
        height: 14,
        rx: 3.4,
        stroke: 'currentColor',
        'stroke-width': 2
      }),
      h('path', {
        d: 'M7.8 5.6 10.1 2.6M16.2 5.6 13.9 2.6',
        stroke: 'currentColor',
        'stroke-width': 2,
        'stroke-linecap': 'round'
      }),
      h('circle', {cx: 8.7, cy: 12.4, r: 1.7, fill: 'currentColor'}),
      h('circle', {cx: 15.3, cy: 12.4, r: 1.7, fill: 'currentColor'})
    ])
  }
}
