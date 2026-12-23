/**
 * 点歌台内置曲目的 Web Audio 合成器。
 * 浏览器媒体解码在无音频设备/精简容器里可能不可用，这里用振荡器按“曲目 + 播放位置”
 * 确定性地合成旋律，所有客户端拿到同一 positionMs 就会得到同一段声音，仍然保持同步。
 */
const STEP = 0.25
const LOOP_SECONDS = 32
const ROOTS = [60, 57, 53, 55, 52, 57, 50, 55]
const THIRDS = [4, 3, 4, 4, 3, 3, 3, 4]
const MELODIES = [
  [72, 74, 76, 79, 76, 74, 72, 67, 69, 72, 74, 76, 74, 72, 69, 67,
    72, 74, 76, 79, 81, 79, 76, 74, 72, 69, 67, 69, 72, 74, 72, 67],
  [76, 79, 83, 81, 79, 76, 74, 71, 74, 76, 79, 81, 79, 76, 74, 71,
    72, 74, 76, 79, 81, 83, 81, 79, 76, 74, 72, 71, 74, 76, 79, 76],
  [67, 71, 74, 76, 74, 71, 69, 67, 69, 71, 74, 71, 69, 67, 64, 67,
    72, 74, 76, 74, 72, 71, 69, 71, 74, 76, 79, 76, 74, 71, 69, 67],
  [69, 72, 76, 74, 72, 69, 67, 64, 67, 69, 72, 74, 72, 69, 67, 64,
    69, 72, 76, 79, 76, 72, 69, 67, 69, 72, 74, 72, 69, 67, 64, 62]
]

function frequency(midi) {
  return 440 * Math.pow(2, (midi - 69) / 12)
}

export function isSynthTrack(song) {
  return Boolean(song && typeof song.musicId === 'string' && song.musicId.startsWith('mu_'))
}

export class TrackSynth {
  constructor() {
    this.context = null
    this.master = null
    this.volume = 0.7
    this.scheduled = new Set()
    this.songId = ''
    this.expected = null
    this.suspended = true
  }

  ensure() {
    if (this.context) return true
    const Context = window.AudioContext || window.webkitAudioContext
    if (!Context) return false
    this.context = new Context()
    this.master = this.context.createGain()
    this.master.gain.value = this.volume * 0.5
    this.master.connect(this.context.destination)
    return true
  }

  setVolume(value) {
    this.volume = value
    if (this.master) this.master.gain.setTargetAtTime(value * 0.5, this.context.currentTime, 0.05)
  }

  async resume() {
    if (!this.ensure()) return false
    if (this.context.state === 'suspended') {
      try {
        await this.context.resume()
      } catch (error) {
        return false
      }
    }
    this.suspended = this.context.state !== 'running'
    if (this.master) this.master.gain.setTargetAtTime(this.volume * 0.5, this.context.currentTime, 0.05)
    return !this.suspended
  }

  pause() {
    this.suspended = true
    if (this.master && this.context) {
      this.master.gain.setTargetAtTime(0, this.context.currentTime, 0.015)
    }
  }

  reset(songId) {
    this.scheduled.clear()
    this.songId = songId || ''
    this.expected = null
  }

  /**
   * @param {number} position 当前有效播放位置（秒）
   * @param {string} songId 曲目 id，用于挑选旋律
   * @param {boolean} playing 是否播放中
   */
  tick(position, songId, playing) {
    if (!playing) {
      this.pause()
      return
    }
    if (!this.context || this.context.state !== 'running') {
      // 自动播放被拦截时等用户点击：保持挂起，不提前排程
      return
    }
    this.suspended = false
    if (this.master) this.master.gain.setTargetAtTime(this.volume * 0.5, this.context.currentTime, 0.05)
    if (songId !== this.songId) this.reset(songId)
    if (this.expected !== null && Math.abs(position - this.expected) > 1.2) {
      this.scheduled.clear()
    }
    this.expected = position

    const track = trackIndex(songId)
    const until = position + 0.9
    const first = Math.floor(position / STEP)
    const last = Math.floor(until / STEP)
    for (let step = first; step <= last; step += 1) {
      const key = `${songId}:${step}`
      if (this.scheduled.has(key)) continue
      const time = step * STEP
      const when = this.context.currentTime + Math.max(0.01, time - position)
      this.scheduleStep(step, when, track)
      this.scheduled.add(key)
      if (this.scheduled.size > 400) {
        const cutoff = step - 64
        for (const item of this.scheduled) {
          const value = Number(item.split(':')[1])
          if (Number.isFinite(value) && value < cutoff) this.scheduled.delete(item)
        }
      }
    }
  }

  scheduleStep(step, when, track) {
    const position = step * STEP
    const chordIndex = Math.floor(position / 4) % ROOTS.length
    const root = ROOTS[chordIndex]
    const third = root + THIRDS[chordIndex]
    const seventh = root + (chordIndex === 3 ? 10 : 11)
    const arp = [root, third, root + 7, seventh, root + 7, third, root + 12, root + 7]
    const note = arp[Math.floor(step) % arp.length]
    this.tone(note, when, 0.32, 0.05, 'sine')
    this.tone(note + 12, when, 0.18, 0.014, 'sine')

    const melody = MELODIES[track % MELODIES.length]
    if (step % 4 === 0) {
      const melodyNote = melody[Math.floor(position) % melody.length]
      this.tone(melodyNote, when, 0.9, 0.065, 'triangle')
      this.tone(melodyNote + 12, when, 0.5, 0.012, 'sine')
    }
    if (step % 16 === 0) {
      this.tone(root - 12, when, 1.8, 0.075, 'sine')
    }
  }

  tone(midi, when, duration, level, type) {
    if (!this.context || !this.master) return
    const oscillator = this.context.createOscillator()
    const gain = this.context.createGain()
    oscillator.type = type
    oscillator.frequency.value = frequency(midi)
    gain.gain.setValueAtTime(0.0001, when)
    gain.gain.exponentialRampToValueAtTime(Math.max(0.0002, level), when + 0.02)
    gain.gain.exponentialRampToValueAtTime(0.0001, when + duration)
    oscillator.connect(gain)
    gain.connect(this.master)
    oscillator.start(when)
    oscillator.stop(when + duration + 0.02)
  }
}

function trackIndex(songId) {
  const order = ['mu_wind', 'mu_stars', 'mu_coffee', 'mu_rain']
  const index = order.indexOf(songId)
  if (index >= 0) return index
  let hash = 0
  for (let i = 0; i < songId.length; i += 1) hash = (hash * 31 + songId.charCodeAt(i)) % 997
  return hash % MELODIES.length
}

export { LOOP_SECONDS }
