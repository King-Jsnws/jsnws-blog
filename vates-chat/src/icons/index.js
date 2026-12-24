import { h } from 'vue'
import { lineIconPaths } from './line-icons'

/**
 * 把路径表编译成 Vue 组件，用于覆盖 Element Plus 同名图标。
 * 统一 24 viewBox、1.6 描边、圆角端点，默认渲染 20px。
 */
export const lineIcons = {}

for (const [name, inner] of Object.entries(lineIconPaths)) {
  lineIcons[name] = {
    name: `${name}Line`,
    props: {
      size: { type: [Number, String], default: 20 }
    },
    setup(props) {
      return () =>
        h('svg', {
          class: 'line-icon',
          viewBox: '0 0 24 24',
          width: props.size,
          height: props.size,
          fill: 'none',
          stroke: 'currentColor',
          'stroke-width': 1.6,
          'stroke-linecap': 'round',
          'stroke-linejoin': 'round',
          'aria-hidden': 'true',
          innerHTML: inner
        })
    }
  }
}
