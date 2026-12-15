import { h } from 'vue'

/**
 * 设备实心图标：显示器 + 右下角手机，导航下拉与「我的设备」页标题卡共用。
 * 实心部分用 currentColor，手机与显示器之间的缝隙用 --panelBg（标题卡里指向卡片底色）。
 */
export const DeviceSolidIcon = {
  name: 'DeviceSolidIcon',
  render() {
    return h('svg', {
      viewBox: '0 0 24 24',
      width: '1em',
      height: '1em',
      fill: 'none',
      'aria-hidden': 'true'
    }, [
      h('rect', {x: 2.4, y: 4, width: 16.6, height: 11.4, rx: 2.4, fill: 'currentColor'}),
      h('path', {
        d: 'M6.8 19.6h5.8',
        stroke: 'currentColor',
        'stroke-width': 2,
        'stroke-linecap': 'round'
      }),
      h('rect', {
        x: 15.2,
        y: 11.4,
        width: 6.4,
        height: 8.6,
        rx: 1.8,
        fill: 'currentColor',
        stroke: 'var(--panelBg, #ffffff)',
        'stroke-width': 1.2
      })
    ])
  }
}
