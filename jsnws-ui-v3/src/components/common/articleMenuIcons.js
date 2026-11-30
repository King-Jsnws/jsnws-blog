import { h } from 'vue'

// 文章下拉与页面标题卡共用的实心图标。
// 实心部分统一用 currentColor，镂空线条用 --panelBg；标题卡里把 --panelBg 指向卡片底色即可。

export const ArchiveSolidIcon = {
  name: 'ArchiveSolidIcon',
  render() {
    return h('svg', {
      viewBox: '0 0 24 24',
      width: '1em',
      height: '1em',
      fill: 'none',
      'aria-hidden': 'true'
    }, [
      h('rect', {x: 3, y: 3, width: 18, height: 18, rx: 5, fill: 'currentColor'}),
      h('path', {
        d: 'M12 6.8v5.6',
        stroke: 'var(--panelBg, #ffffff)',
        'stroke-width': 1.9,
        'stroke-linecap': 'round'
      }),
      h('path', {
        d: 'm9.3 10 2.7 2.7L14.7 10',
        stroke: 'var(--panelBg, #ffffff)',
        'stroke-width': 1.9,
        'stroke-linecap': 'round',
        'stroke-linejoin': 'round'
      }),
      h('path', {
        d: 'M8.6 16.2h6.8',
        stroke: 'var(--panelBg, #ffffff)',
        'stroke-width': 1.9,
        'stroke-linecap': 'round'
      })
    ])
  }
}

export const GraphSolidIcon = {
  name: 'GraphSolidIcon',
  render() {
    return h('svg', {
      viewBox: '0 0 24 24',
      width: '1em',
      height: '1em',
      fill: 'none',
      'aria-hidden': 'true'
    }, [
      h('path', {
        d: 'M7 6.6h10M7 6.6l4.4 9.6M17 6.6l-4.4 9.6',
        stroke: 'currentColor',
        'stroke-width': 2,
        'stroke-linecap': 'round'
      }),
      h('circle', {cx: 7, cy: 6.4, r: 2.7, fill: 'currentColor'}),
      h('circle', {cx: 17, cy: 6.4, r: 2.7, fill: 'currentColor'}),
      h('circle', {cx: 12, cy: 17.2, r: 2.7, fill: 'currentColor'})
    ])
  }
}

export const FolderSolidIcon = {
  name: 'FolderSolidIcon',
  render() {
    return h('svg', {
      viewBox: '0 0 24 24',
      width: '1em',
      height: '1em',
      fill: 'none',
      'aria-hidden': 'true'
    }, [
      h('path', {
        d: 'M3.2 7.2A2.2 2.2 0 0 1 5.4 5h3.9l2.1 2.5h7.2a2.2 2.2 0 0 1 2.2 2.2v7.6a2.2 2.2 0 0 1-2.2 2.2H5.4a2.2 2.2 0 0 1-2.2-2.2z',
        fill: 'currentColor'
      })
    ])
  }
}

export const HashSolidIcon = {
  name: 'HashSolidIcon',
  render() {
    return h('svg', {
      viewBox: '0 0 24 24',
      width: '1em',
      height: '1em',
      fill: 'none',
      'aria-hidden': 'true'
    }, [
      h('path', {
        d: 'M9.4 4.2 7.8 19.8M16.2 4.2l-1.6 15.6M4.8 9.4h14.6M4.2 14.6h14.6',
        stroke: 'currentColor',
        'stroke-width': 2.2,
        'stroke-linecap': 'round'
      })
    ])
  }
}

export const DocumentSolidIcon = {
  name: 'DocumentSolidIcon',
  render() {
    return h('svg', {
      viewBox: '0 0 24 24',
      width: '1em',
      height: '1em',
      fill: 'none',
      'aria-hidden': 'true'
    }, [
      h('path', {
        d: 'M6 3.6h8.6l4 4V20a1.4 1.4 0 0 1-1.4 1.4H6A1.4 1.4 0 0 1 4.6 20V5A1.4 1.4 0 0 1 6 3.6z',
        fill: 'currentColor'
      }),
      h('path', {
        d: 'M8.4 11h7.2M8.4 14.6h7.2M8.4 18.2h4.6',
        stroke: 'var(--panelBg, #ffffff)',
        'stroke-width': 1.7,
        'stroke-linecap': 'round'
      })
    ])
  }
}
