// 全站悬浮 BGM 本地歌单
// 后端暂无 BGM 接口，先按参考站字段约定在前端维护：id/title/artist/cover/audioUrl/duration/lyrics。
// audioUrl 为空时由 WebAudio 按 bpm / scale / chords 实时合成，保证开箱可播；
// 后续接入后端时，只需把接口返回的同结构数组替换 BGM_TRACKS 即可（封面与歌词均为本地原创占位）。

/**
 * 生成抽象冰晶封面（内联 SVG，避免外链图片与版权素材）
 * @param {string} from 起始色
 * @param {string} to 中间色
 * @param {string} deep 背景深色
 * @returns {string} data URI
 */
function makeCover(from, to, deep) {
  const svg = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 256 256">
    <defs>
      <radialGradient id="g" cx="30%" cy="22%" r="92%">
        <stop offset="0%" stop-color="${from}"/>
        <stop offset="52%" stop-color="${to}"/>
        <stop offset="100%" stop-color="${deep}"/>
      </radialGradient>
      <linearGradient id="s" x1="0" y1="0" x2="1" y2="1">
        <stop offset="0%" stop-color="#ffffff" stop-opacity=".85"/>
        <stop offset="100%" stop-color="#ffffff" stop-opacity="0"/>
      </linearGradient>
    </defs>
    <rect width="256" height="256" fill="url(#g)"/>
    <circle cx="128" cy="128" r="86" fill="none" stroke="#ffffff" stroke-opacity=".28" stroke-width="1.5"/>
    <circle cx="128" cy="128" r="62" fill="none" stroke="#ffffff" stroke-opacity=".2" stroke-width="1"/>
    <circle cx="128" cy="128" r="38" fill="none" stroke="#ffffff" stroke-opacity=".16" stroke-width="1"/>
    <path d="M128 40v176M40 128h176M66 66l124 124M190 66 66 190" stroke="#ffffff" stroke-opacity=".16" stroke-width="1.2"/>
    <path d="M128 78l9 41 41 9-41 9-9 41-9-41-41-9 41-9z" fill="url(#s)"/>
    <circle cx="128" cy="128" r="9" fill="#ffffff" fill-opacity=".72"/>
    <circle cx="196" cy="62" r="3" fill="#ffffff" fill-opacity=".7"/>
    <circle cx="58" cy="188" r="2" fill="#ffffff" fill-opacity=".6"/>
  </svg>`
  return 'data:image/svg+xml;charset=utf-8,' + encodeURIComponent(svg)
}

export const BGM_TRACKS = [
  {
    id: 'crystal-snowfall',
    title: '初雪微光',
    artist: 'Vates',
    cover: makeCover('#e0f2fe', '#7dd3fc', '#4f46e5'),
    audioUrl: '',
    duration: '03:12',
    lyrics: [
      '[00:00.00]初雪落在窗沿',
      '[00:12.00]风把夜色吹得很轻',
      '[00:26.50]一盏灯 一杯热茶',
      '[00:42.00]把冬天慢慢听完',
      '[00:58.00]冰晶在指尖发亮',
      '[01:16.00]远处的雪原安静',
      '[01:36.00]我们隔着呼吸相望',
      '[01:58.00]等一场极光醒来',
      '[02:24.00]让时间停在此刻',
      '[02:48.00]雪落无声 歌未央'
    ].join('\n'),
    synth: {
      bpm: 68,
      scale: [0, 2, 4, 7, 9, 12, 14, 16],
      chords: [[0, 4, 7, 11], [5, 9, 12, 16], [7, 11, 14, 18], [2, 7, 11, 14]]
    }
  },
  {
    id: 'aurora-lullaby',
    title: '极光摇篮',
    artist: 'Vates',
    cover: makeCover('#c7d2fe', '#67e8f9', '#312e81'),
    audioUrl: '',
    duration: '03:00',
    lyrics: [
      '[00:00.00]绿光爬上夜的脊背',
      '[00:14.00]云层像一条安静的河',
      '[00:30.00]把疲惫交给风',
      '[00:48.00]让梦沿着雪线生长',
      '[01:06.00]星星在湖面练习呼吸',
      '[01:28.00]极光替我们守夜',
      '[01:52.00]如果世界此刻安静',
      '[02:16.00]就听见彼此的心跳'
    ].join('\n'),
    synth: {
      bpm: 58,
      scale: [0, 2, 3, 5, 7, 8, 10, 12],
      chords: [[0, 3, 7], [5, 8, 12], [3, 7, 10], [7, 10, 14]]
    }
  },
  {
    id: 'winter-window',
    title: '冬日窗棂',
    artist: 'Vates',
    cover: makeCover('#fef3c7', '#7dd3fc', '#1d4ed8'),
    audioUrl: '',
    duration: '02:46',
    lyrics: [
      '[00:00.00]霜花在玻璃上写字',
      '[00:13.00]写下今天的温度',
      '[00:27.00]街灯把雪照成金色',
      '[00:44.00]行人走得很慢',
      '[01:02.00]屋里有热汤和旧唱片',
      '[01:22.00]时间在窗边打盹',
      '[01:44.00]等雪停 等风暖',
      '[02:06.00]等春天敲门'
    ].join('\n'),
    synth: {
      bpm: 76,
      scale: [0, 2, 4, 7, 9, 12, 14],
      chords: [[0, 4, 7], [7, 11, 14], [9, 12, 16], [5, 9, 12]]
    }
  },
  {
    id: 'stardust-letter',
    title: '星屑信笺',
    artist: 'Vates',
    cover: makeCover('#fbcfe8', '#93c5fd', '#4338ca'),
    audioUrl: '',
    duration: '02:38',
    lyrics: [
      '[00:00.00]把星屑装进信封',
      '[00:11.00]寄往没有地址的夜',
      '[00:24.00]月亮在窗上盖一枚邮戳',
      '[00:40.00]风是唯一的信使',
      '[00:58.00]如果它也迷了路',
      '[01:16.00]就让歌声替我抵达',
      '[01:38.00]在你还未入睡之前',
      '[02:00.00]轻轻说一声晚安'
    ].join('\n'),
    synth: {
      bpm: 84,
      scale: [0, 2, 4, 5, 7, 9, 11, 12],
      chords: [[0, 4, 7], [2, 5, 9], [4, 7, 11], [5, 9, 12]]
    }
  },
  {
    id: 'snow-night-walk',
    title: '雪夜漫步',
    artist: 'Vates',
    cover: makeCover('#bae6fd', '#a5b4fc', '#0f172a'),
    audioUrl: '',
    duration: '03:05',
    lyrics: [
      '[00:00.00]沿着没有脚印的路',
      '[00:15.00]听雪落在肩上',
      '[00:31.00]呼吸变成一朵朵云',
      '[00:49.00]路灯把影子拉长',
      '[01:08.00]远处传来教堂的钟',
      '[01:29.00]一下 两下 三下',
      '[01:52.00]世界安静得刚刚好',
      '[02:18.00]再走一段就回家'
    ].join('\n'),
    synth: {
      bpm: 92,
      scale: [0, 2, 3, 5, 7, 9, 10, 12],
      chords: [[0, 3, 7], [5, 8, 12], [7, 10, 14], [3, 7, 10]]
    }
  },
  {
    id: 'snowfield-echo',
    title: '雪原回声',
    artist: 'Vates',
    cover: makeCover('#dbeafe', '#a7f3d0', '#0e7490'),
    audioUrl: '',
    duration: '03:18',
    lyrics: [
      '[00:00.00]喊一声 雪原回答',
      '[00:16.00]声音滚过很远的山脊',
      '[00:34.00]风把尾音吹散',
      '[00:52.00]又轻轻送回来',
      '[01:12.00]脚印被新雪覆盖',
      '[01:34.00]回声也慢慢变轻',
      '[01:58.00]只有呼吸还在数',
      '[02:24.00]一步一步向前'
    ].join('\n'),
    synth: {
      bpm: 64,
      scale: [0, 2, 3, 7, 8, 12, 15],
      chords: [[0, 3, 7], [8, 12, 15], [5, 8, 12], [3, 7, 10]]
    }
  },
  {
    id: 'ice-lake-reflection',
    title: '冰湖倒影',
    artist: 'Vates',
    cover: makeCover('#ede9fe', '#fbcfe8', '#4c1d95'),
    audioUrl: '',
    duration: '02:52',
    lyrics: [
      '[00:00.00]湖面结了一层薄冰',
      '[00:13.00]把天空折成两半',
      '[00:28.00]一半是云 一半是光',
      '[00:45.00]中间站着沉默的我',
      '[01:04.00]石子落下 没有涟漪',
      '[01:26.00]倒影却先晃了一下',
      '[01:50.00]原来风一直住在',
      '[02:14.00]看不见的深处'
    ].join('\n'),
    synth: {
      bpm: 72,
      scale: [0, 2, 4, 7, 9, 12, 14],
      chords: [[0, 4, 9], [5, 9, 12], [7, 11, 16], [2, 7, 9]]
    }
  },
  {
    id: 'northland-dawn',
    title: '北境晨光',
    artist: 'Vates',
    cover: makeCover('#e0f2fe', '#fde68a', '#0369a1'),
    audioUrl: '',
    duration: '03:34',
    lyrics: [
      '[00:00.00]天边裂开一道浅金',
      '[00:15.00]雪线慢慢亮起来',
      '[00:33.00]昨夜的风停了',
      '[00:52.00]屋檐挂着细小的光',
      '[01:14.00]第一班车驶过小镇',
      '[01:38.00]面包店升起白雾',
      '[02:04.00]我们把围巾系紧',
      '[02:32.00]走进新的清晨'
    ].join('\n'),
    synth: {
      bpm: 80,
      scale: [0, 2, 4, 5, 7, 9, 11, 12],
      chords: [[0, 4, 7], [7, 11, 14], [9, 12, 16], [5, 9, 12]]
    }
  }
]

/**
 * 把 mm:ss 转成秒；非法值回落到 0
 * @param {string} text
 */
export function durationToSeconds(text) {
  const match = String(text || '').trim().match(/^(\d{1,3}):(\d{2})$/)
  if (!match) {
    return 0
  }
  return Number(match[1]) * 60 + Number(match[2])
}
