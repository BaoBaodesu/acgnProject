<template>
  <div class="nico-player" :class="{ 'is-theater': theater, 'is-full': isFullscreen }" @mousemove="hovering = true" @mouseleave="hovering = false">
    <!-- 播放区域：16:9 -->
    <div class="stage" :style="{ transform: mirrored ? 'scaleX(-1)' : 'none' }">
      <video
          ref="videoRef"
          class="video"
          :src="src"
          :poster="poster"
          playsinline
          preload="metadata"
          @loadedmetadata="onLoaded"
          @timeupdate="onTime"
          @progress="onProgress"
          @ended="onEnded"
          @click="togglePlay"
      ></video>
    </div>

    <!-- 底部控制条 -->
    <div class="controls" :class="{ show: hovering || controlsAlwaysOn || showSettings }" @click.stop>
      <!-- 进度 -->
      <div class="progress" ref="barRef" @click="seekByClick" @mousedown="startScrub">
        <div class="progress-loaded" :style="{ width: bufferedPct + '%' }"></div>
        <div class="progress-played" :style="{ width: playedPct + '%' }"></div>
        <div class="progress-handle" :style="{ left: playedPct + '%' }"></div>
      </div>

      <div class="toolbar">
        <div class="left">
          <!-- 播放 -->
          <button class="icon-btn" @click="togglePlay" :title="playing ? '暂停' : '播放'">
            <svg v-if="!playing" viewBox="0 0 24 24"><path d="M8 5v14l11-7z"/></svg>
            <svg v-else viewBox="0 0 24 24"><path d="M6 5h4v14H6zM14 5h4v14h-4z"/></svg>
          </button>

          <!-- 音量 -->
          <div class="volume">
            <button class="icon-btn" @click="toggleMute" :title="muted ? '取消静音' : '静音'">
              <svg v-if="muted" viewBox="0 0 24 24"><path d="M16.5 12l3.5 3.5-1.5 1.5L15 13.5 11.5 17H8v-6h3.5L15 7.5 18.5 4l1.5 1.5z"/></svg>
              <svg v-else viewBox="0 0 24 24"><path d="M3 9v6h4l5 4V5L7 9H3zM16.5 12a4.5 4.5 0 00-3-4.243v8.486A4.5 4.5 0 0016.5 12z"/></svg>
            </button>
            <input class="slider" type="range" min="0" max="1" step="0.01" v-model.number="volume" @input="applyVolume" />
          </div>

          <!-- 时间 -->
          <div class="time">{{ formatTime(currentTime) }} / {{ formatTime(duration) }}</div>

          <!-- 跳秒 -->
          <button class="pill" @click="skip(-backSkip)" :title="`后退 ${backSkip}s`">后退{{ backSkip }}秒</button>
          <button class="pill" @click="skip(fwdSkip)"  :title="`前进 ${fwdSkip}s`">前进{{ fwdSkip }}秒</button>

          <!-- 倍速 -->
          <div class="dropdown">
            <button class="pill">倍速 x{{ playbackRate.toFixed(2) }}</button>
            <ul class="menu">
              <li v-for="r in rates" :key="r" @click="setRate(r)">x{{ r }}</li>
            </ul>
          </div>

          <!-- 字幕占位（可接入 WebVTT） -->
          <div class="dropdown">
            <button class="pill">字幕</button>
            <ul class="menu">
              <li class="disabled">暂无字幕</li>
            </ul>
          </div>
        </div>

        <div class="right">
          <!-- 设置 -->
          <button class="icon-btn" @click="showSettings = !showSettings" title="设置">
            <svg viewBox="0 0 24 24"><path d="M19.14 12.94a7.43 7.43 0 000-1.88l2.03-1.58a.5.5 0 00.12-.64l-1.92-3.32a.5.5 0 00-.6-.22l-2.39.96a7.48 7.48 0 00-1.63-.95l-.36-2.54a.5.5 0 00-.5-.42h-3.84a.5.5 0 00-.5.42l-.36 2.54a7.48 7.48 0 00-1.63.95l-2.39-.96a.5.5 0 00-.6.22L2.7 8.84a.5.5 0 00.12.64l2.03 1.58a7.43 7.43 0 000 1.88L2.82 14.7a.5.5 0 00-.12.64l1.92 3.32a.5.5 0 00.6.22l2.39-.96c.5.38 1.05.7 1.63.95l.36 2.54a.5.5 0 00.5.42h3.84a.5.5 0 00.5-.42l.36-2.54c.58-.25 1.13-.57 1.63-.95l2.39.96a.5.5 0 00.6-.22l1.92-3.32a.5.5 0 00-.12-.64l-2.03-1.58zM12 15.5A3.5 3.5 0 1115.5 12 3.5 3.5 0 0112 15.5z"/></svg>
          </button>

          <!-- 影院模式 -->
          <button class="icon-btn" @click="theater = !theater" :title="theater ? '退出影院模式' : '影院模式'">
            <svg viewBox="0 0 24 24"><path d="M3 5h18v4H3zm0 10h18v4H3z"/></svg>
          </button>

          <!-- 画中画 -->
          <button class="icon-btn" @click="togglePiP" title="画中画">
            <svg viewBox="0 0 24 24"><path d="M3 5h18v14H3zM13 9h7v6h-7z"/></svg>
          </button>

          <!-- 全屏 -->
          <button class="icon-btn" @click="toggleFullscreen" :title="isFullscreen ? '退出全屏' : '全屏'">
            <svg v-if="!isFullscreen" viewBox="0 0 24 24"><path d="M7 14H5v5h5v-2H7v-3zm12 0h-2v3h-3v2h5v-5zM7 7h3V5H5v5h2V7zm10 3h2V5h-5v2h3v3z"/></svg>
            <svg v-else viewBox="0 0 24 24"><path d="M7 16h3v2H5v-5h2v3zm10-3h2v5h-5v-2h3v-3zM7 8H5V3h5v2H7v3zm8-3h3v3h2V3h-5z"/></svg>
          </button>
        </div>
      </div>
    </div>

    <!-- 右侧设置抽屉 -->
    <aside class="drawer" :class="{ open: showSettings }" @click.stop>
      <div class="drawer-head">
        <span>播放器设置</span>
        <button class="icon-btn" @click="showSettings = false">✕</button>
      </div>

      <div class="drawer-body">
        <div class="row">
          <label>画质</label>
          <select v-model="quality">
            <option value="auto">自动</option>
            <option value="1080p">1080p</option>
            <option value="720p">720p</option>
            <option value="480p">480p</option>
          </select>
        </div>

        <div class="row">
          <label>音质</label>
          <select v-model="audioQuality">
            <option value="128k">标准 128kbps</option>
            <option value="192k">较高 192kbps</option>
            <option value="256k">高 256kbps</option>
          </select>
        </div>

        <div class="row">
          <label>倍速</label>
          <select v-model.number="playbackRate" @change="applyRate">
            <option v-for="r in rates" :key="r" :value="r">x{{ r }}</option>
          </select>
        </div>

        <div class="row">
          <label>跳秒</label>
          <div class="skip">
            <button class="pill" :class="{active: backSkip===5}"  @click="backSkip=5">后退5</button>
            <button class="pill" :class="{active: backSkip===10}" @click="backSkip=10">后退10</button>
            <button class="pill" :class="{active: backSkip===30}" @click="backSkip=30">后退30</button>
            <span class="sep"></span>
            <button class="pill" :class="{active: fwdSkip===5}"  @click="fwdSkip=5">前进5</button>
            <button class="pill" :class="{active: fwdSkip===10}" @click="fwdSkip=10">前进10</button>
            <button class="pill" :class="{active: fwdSkip===30}" @click="fwdSkip=30">前进30</button>
          </div>
        </div>

        <div class="row toggle"><label>循环播放</label><input type="checkbox" v-model="loop" @change="applyLoop" /></div>
        <div class="row toggle"><label>自动播放下一集</label><input type="checkbox" v-model="autoNext" /></div>
        <div class="row toggle"><label>反转播放</label><input type="checkbox" v-model="mirrored" /></div>
        <div class="row toggle"><label>控制栏常显</label><input type="checkbox" v-model="controlsAlwaysOn" /></div>
      </div>
    </aside>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount } from 'vue'

const props = defineProps({
  src: { type: String, required: true },
  poster: { type: String, default: '' }
})

const videoRef = ref(null)
const barRef   = ref(null)

const playing = ref(false)
const duration = ref(0)
const currentTime = ref(0)
const bufferedPct = ref(0)
const playedPct = ref(0)

const volume = ref(0.8)
const muted = ref(false)
const playbackRate = ref(1)
const rates = [0.5, 0.75, 1, 1.25, 1.5, 1.75, 2]
const backSkip = ref(10)
const fwdSkip  = ref(10)
const loop = ref(false)
const autoNext = ref(false)
const mirrored = ref(false)

const isFullscreen = ref(false)
const theater = ref(false)
const hovering = ref(true)
const controlsAlwaysOn = ref(true)

const showSettings = ref(false)
const quality = ref('auto')
const audioQuality = ref('128k')

const onLoaded = () => {
  duration.value = videoRef.value.duration || 0
}
const onTime = () => {
  currentTime.value = videoRef.value.currentTime
  playedPct.value = duration.value ? (currentTime.value / duration.value) * 100 : 0
}
const onProgress = () => {
  try {
    const v = videoRef.value
    if (v.buffered.length) {
      const end = v.buffered.end(v.buffered.length - 1)
      bufferedPct.value = duration.value ? (end / duration.value) * 100 : 0
    }
  } catch {}
}
const onEnded = () => {
  playing.value = false
  if (autoNext.value) {
    // 在这里触发你的“下一集”逻辑
  }
}

function togglePlay() {
  const v = videoRef.value
  if (!v) return
  if (v.paused) { v.play(); playing.value = true } else { v.pause(); playing.value = false }
}
function toggleMute() {
  const v = videoRef.value
  v.muted = !v.muted
  muted.value = v.muted
}
function applyVolume() {
  const v = videoRef.value
  v.volume = volume.value
  v.muted = volume.value === 0
  muted.value = v.muted
}
function setRate(r) {
  playbackRate.value = r
  applyRate()
}
function applyRate() {
  videoRef.value.playbackRate = playbackRate.value
}
function applyLoop() {
  videoRef.value.loop = loop.value
}
function skip(sec) {
  const v = videoRef.value
  v.currentTime = Math.min(Math.max(0, v.currentTime + sec), duration.value || v.duration || 0)
}

function seekByClick(e) {
  const rect = barRef.value.getBoundingClientRect()
  const pct = (e.clientX - rect.left) / rect.width
  const t = (duration.value || videoRef.value.duration || 0) * Math.min(Math.max(pct, 0), 1)
  videoRef.value.currentTime = t
}
let dragging = false
function startScrub(e) {
  dragging = true
  const move = ev => seekByClick(ev)
  const up = () => { dragging = false; window.removeEventListener('mousemove', move); window.removeEventListener('mouseup', up) }
  window.addEventListener('mousemove', move)
  window.addEventListener('mouseup', up)
}
function togglePiP() {
  const v = videoRef.value
  if (document.pictureInPictureElement) document.exitPictureInPicture()
  else if (v.requestPictureInPicture) v.requestPictureInPicture()
}
function toggleFullscreen() {
  const root = document.fullscreenElement ? document : videoRef.value.parentElement?.parentElement
  if (!document.fullscreenElement) {
    root.requestFullscreen && root.requestFullscreen()
    isFullscreen.value = true
  } else {
    document.exitFullscreen && document.exitFullscreen()
    isFullscreen.value = false
  }
}

onMounted(() => {
  applyVolume()
  applyLoop()
  const onFS = () => { isFullscreen.value = !!document.fullscreenElement }
  document.addEventListener('fullscreenchange', onFS)
  onBeforeUnmount(() => document.removeEventListener('fullscreenchange', onFS))
})

function formatTime(s) {
  s = s || 0
  const h = Math.floor(s / 3600)
  const m = Math.floor((s % 3600) / 60)
  const sec = Math.floor(s % 60).toString().padStart(2, '0')
  return h ? `${h}:${m.toString().padStart(2,'0')}:${sec}` : `${m}:${sec}`
}
</script>

<style scoped>
.nico-player { position: relative; background: #000; border-radius: 10px; overflow: hidden; }
.nico-player.is-theater { max-width: 1600px; margin: 0 auto; }
.nico-player.is-full { width: 100%; height: 100%; }

.stage { position: relative; width: 100%; aspect-ratio: 16/9; background: #000; }
.video { width: 100%; height: 100%; object-fit: contain; display: block; }

/* 控制条 */
.controls {
  position: absolute; left: 0; right: 0; bottom: 0;
  background: linear-gradient(to top, rgba(0,0,0,.6), rgba(0,0,0,0));
  opacity: 0; transform: translateY(8px);
  transition: opacity .2s ease, transform .2s ease;
  padding-top: 8px;
}
.controls.show { opacity: 1; transform: translateY(0); }

.progress { position: relative; height: 6px; margin: 0 12px 8px; background: rgba(255,255,255,.25); cursor: pointer; }
.progress-loaded { position: absolute; top: 0; left: 0; height: 100%; background: rgba(255,255,255,.35); }
.progress-played { position: absolute; top: 0; left: 0; height: 100%; background: #e53935; }
.progress-handle { position: absolute; top: 50%; width: 12px; height: 12px; transform: translate(-50%,-50%); border-radius: 50%; background: #ff6f61; }

.toolbar { display: flex; align-items: center; justify-content: space-between; padding: 6px 8px 10px; color: #fff; }
.left, .right { display: inline-flex; align-items: center; gap: 8px; }

.icon-btn { width: 36px; height: 32px; display: inline-flex; align-items: center; justify-content: center; border: none; background: rgba(0,0,0,.45); color: #fff; border-radius: 6px; cursor: pointer; }
.icon-btn svg { width: 18px; height: 18px; fill: currentColor; }
.icon-btn:hover { background: rgba(0,0,0,.6); }

.pill { padding: 6px 10px; border-radius: 999px; background: rgba(255,255,255,.1); color: #fff; border: 1px solid rgba(255,255,255,.25); cursor: pointer; }
.pill:hover { background: rgba(255,255,255,.2); }
.pill.active { background: rgba(255,255,255,.25); }

.dropdown { position: relative; }
.dropdown .menu {
  position: absolute; left: 0; bottom: 110%;
  background: rgba(20,20,20,.95); color: #fff; border: 1px solid rgba(255,255,255,.1);
  border-radius: 8px; padding: 6px 0; min-width: 120px; display: none; z-index: 10;
}
.dropdown:hover .menu { display: block; }
.dropdown .menu li { padding: 8px 12px; cursor: pointer; }
.dropdown .menu li:hover { background: rgba(255,255,255,.08); }
.dropdown .menu .disabled { color: #888; cursor: default; }

.volume { display: inline-flex; align-items: center; gap: 4px; }
.slider { width: 90px; }

.time { font-variant-numeric: tabular-nums; opacity: .95; }

/* 右侧设置抽屉 */
.drawer {
  position: absolute; right: 12px; top: 12px; bottom: 56px; width: 320px;
  background: rgba(24,24,24,.95); color: #fff; border: 1px solid rgba(255,255,255,.1);
  border-radius: 10px; transform: translateX(16px); opacity: 0; pointer-events: none; transition: all .2s ease;
}
.drawer.open { transform: translateX(0); opacity: 1; pointer-events: auto; }

.drawer-head { display: flex; align-items: center; justify-content: space-between; padding: 10px 12px; border-bottom: 1px solid rgba(255,255,255,.08); }
.drawer-body { padding: 10px 12px; display: grid; gap: 12px; }
.row { display: grid; grid-template-columns: 110px 1fr; align-items: center; gap: 10px; }
.row.toggle { grid-template-columns: 1fr auto; }
.row select { width: 100%; background: #1f1f1f; color: #fff; border: 1px solid rgba(255,255,255,.2); border-radius: 6px; height: 32px; padding: 0 8px; }
.skip { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.sep { width: 1px; height: 18px; background: rgba(255,255,255,.15); display: inline-block; }
</style>
