// BGM 合成器：为没有 audioUrl 的曲目提供 WebAudio 实时演奏
// 参考站的做法是正弦波铺和弦、三角波奏旋律；这里复用同一条 WebAudio 链路
//（master gain → 声场滤波 → analyser），因此合成曲与真实音频共用音量、声场和频谱。

const NOTE_BASE = 261.625565 // C4
const STEPS_PER_BAR = 8 // 以八分音符为一步，一小节 4 拍 = 8 步

function clamp(value, min, max) {
  return Math.min(max, Math.max(min, value))
}

// 与步数绑定的伪随机：同一首曲子每次播放的旋律一致，不会每拍乱跳
function pseudoRandom(seed) {
  const x = Math.sin(seed * 12.9898 + 78.233) * 43758.5453
  return x - Math.floor(x)
}

/**
 * 创建合成器实例
 * @param {AudioContext} ctx 全站唯一的 AudioContext
 * @param {AudioNode} destination 合成器的输出节点（master gain）
 */
export function createBgmSynth(ctx, destination) {
  let track = null
  let total = 0
  let timer = null
  let voices = new Set()
  let playing = false
  let offset = 0
  let startCtxTime = 0
  let stepIndex = 0
  let nextStepTime = 0

  function playTone(freq, when, duration, type, peak, attack) {
    const osc = ctx.createOscillator()
    const gain = ctx.createGain()
    osc.type = type
    osc.frequency.setValueAtTime(freq, when)
    // 指数包络：起音后缓慢衰减，避免方波般的爆音
    gain.gain.setValueAtTime(0.0001, when)
    gain.gain.exponentialRampToValueAtTime(Math.max(peak, 0.0002), when + Math.max(attack, 0.01))
    gain.gain.exponentialRampToValueAtTime(0.0001, when + Math.max(duration, attack + 0.08))
    osc.connect(gain)
    gain.connect(destination)
    const voice = { osc, gain }
    voices.add(voice)
    osc.onended = () => {
      voices.delete(voice)
      try {
        gain.disconnect()
      } catch (e) {
        // 已断开则忽略
      }
    }
    osc.start(when)
    osc.stop(when + Math.max(duration, attack + 0.1))
  }

  function scheduleChord(bar, when, stepDur) {
    const chords = track.chords
    if (!chords || !chords.length) {
      return
    }
    const chord = chords[bar % chords.length]
    chord.forEach((semitone, index) => {
      playTone(
        NOTE_BASE * Math.pow(2, semitone / 12),
        when,
        stepDur * STEPS_PER_BAR * 1.05,
        'sine',
        0.13 / (1 + index * 0.42),
        0.75
      )
    })
    // 低八度根音，让和弦有落点
    playTone(
      NOTE_BASE * Math.pow(2, (chord[0] - 12) / 12),
      when,
      stepDur * STEPS_PER_BAR * 0.95,
      'sine',
      0.11,
      0.2
    )
  }

  function scheduleStep(step, when, stepDur) {
    const bar = Math.floor(step / STEPS_PER_BAR)
    const inBar = step % STEPS_PER_BAR
    if (inBar === 0) {
      scheduleChord(bar, when, stepDur)
    }
    // 旋律走八分音符的反拍，留一点空白更像随性的八音盒
    if (inBar % 2 === 1) {
      const gate = pseudoRandom(step + 7)
      if (gate > 0.32) {
        const scale = track.scale
        const pick = scale[Math.floor(pseudoRandom(step + 31) * scale.length)]
        const octave = pseudoRandom(step + 61) > 0.7 ? 12 : 0
        playTone(
          NOTE_BASE * Math.pow(2, (pick + octave + 12) / 12),
          when,
          stepDur * 1.7,
          'triangle',
          0.15,
          0.015
        )
      }
    }
    // 每两小节补一颗高音星屑
    if (step % 16 === 12) {
      const scale = track.scale
      const pick = scale[Math.floor(pseudoRandom(step + 101) * scale.length)]
      playTone(
        NOTE_BASE * Math.pow(2, (pick + 24) / 12),
        when,
        stepDur * 0.9,
        'sine',
        0.06,
        0.01
      )
    }
  }

  function tick() {
    if (!playing || !track) {
      return
    }
    const stepDur = 30 / track.bpm
    const horizon = ctx.currentTime + 0.25
    let guard = 0
    while (nextStepTime < horizon && guard < 64) {
      scheduleStep(stepIndex, nextStepTime, stepDur)
      nextStepTime += stepDur
      stepIndex += 1
      guard += 1
    }
  }

  function stopVoices() {
    const now = ctx.currentTime
    voices.forEach(({ osc, gain }) => {
      try {
        gain.gain.cancelScheduledValues(now)
        gain.gain.setTargetAtTime(0.0001, now, 0.03)
      } catch (e) {
        // 忽略已结束的包络
      }
      try {
        osc.stop(now + 0.12)
      } catch (e) {
        // 已经停止的振荡器直接忽略
      }
    })
    voices.clear()
  }

  function getCurrentTime() {
    if (!track) {
      return 0
    }
    if (!playing) {
      return offset
    }
    return clamp(offset + Math.max(0, ctx.currentTime - startCtxTime), 0, total)
  }

  function start(nextTrack, from, duration) {
    stop()
    if (!nextTrack || !nextTrack.bpm) {
      return
    }
    track = nextTrack
    total = Math.max(1, duration || 0)
    playing = true
    offset = clamp(from || 0, 0, Math.max(0, total - 0.05))
    startCtxTime = ctx.currentTime + 0.05
    const stepDur = 30 / track.bpm
    stepIndex = Math.ceil(offset / stepDur)
    nextStepTime = startCtxTime + (stepIndex * stepDur - offset)
    // 从曲子中间开始（拖动进度后）先补一个和弦，避免等到下一小节才有声音
    if (stepIndex % STEPS_PER_BAR !== 0) {
      scheduleChord(Math.floor(stepIndex / STEPS_PER_BAR), startCtxTime, stepDur)
    }
    timer = setInterval(tick, 60)
    tick()
  }

  function pause() {
    if (!playing) {
      return
    }
    offset = getCurrentTime()
    playing = false
    if (timer) {
      clearInterval(timer)
      timer = null
    }
    stopVoices()
  }

  function seek(seconds) {
    if (!track || !playing) {
      offset = clamp(seconds, 0, Math.max(0, total - 0.05))
      return
    }
    const target = clamp(seconds, 0, Math.max(0, total - 0.05))
    pause()
    start(track, target, total)
  }

  function stop() {
    if (playing) {
      pause()
    }
    offset = 0
    track = null
  }

  return {
    start,
    pause,
    seek,
    stop,
    getCurrentTime,
    get playing() {
      return playing
    }
  }
}
