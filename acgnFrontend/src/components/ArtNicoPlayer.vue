<template>
  <div ref="wrap" class="art-wrap"></div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, watch } from 'vue'
import Artplayer from 'artplayer'
import Hls from 'hls.js'

const props = defineProps({
  src: { type: String, required: true },      // .mp4 或 .m3u8
  poster: { type: String, default: '' },
  autoPlay: { type: Boolean, default: false },
  muted: { type: Boolean, default: false },
  initialTime: { type: Number, default: 0 },
  qualities: { type: Array, default: () => [] },
  quality: { type: String, default: '' },
  subtitles: { type: Array, default: () => [] },
  subtitle: { type: String, default: '' },
})

const emit = defineEmits(['quality-change', 'subtitle-change'])

const wrap = ref(null)
let art = null
let extraControlsEl = null
const dropdownCleanups = []

function getQualityList() {
  if (!Array.isArray(props.qualities)) return []
  return props.qualities
      .map(item => {
        if (typeof item === 'string') {
          const raw = item.trim()
          const value = raw ? raw.toUpperCase() : '默认'
          return { label: value, value }
        }
        if (item && typeof item === 'object') {
          const label = item.label || item.lang || item.value || '默认'
          const value = (item.value || item.url || label || '默认').toString().toUpperCase()
          return { label: value, value }
        }
        return null
      })
      .filter(Boolean)
}

function getSubtitleList() {
  if (!Array.isArray(props.subtitles)) return []
  const list = props.subtitles
      .map(item => {
        if (typeof item === 'string') {
          const label = item || '字幕'
          return { label, value: item }
        }
        if (item && typeof item === 'object') {
          return { label: item.lang || item.label || '字幕', value: item.url || item.value || '' }
        }
        return null
      })
      .filter(Boolean)
  if (!list.some(item => !item.value)) {
    list.push({ label: '关闭字幕', value: '' })
  }
  return list
}

function destroyExtraControls() {
  dropdownCleanups.splice(0).forEach(fn => fn?.())
  if (extraControlsEl) {
    extraControlsEl.remove()
    extraControlsEl = null
  }
}

function createDropdown({ title, value, items, onSelect }) {
  const control = document.createElement('div')
  control.className = 'extra-control'

  const button = document.createElement('button')
  button.type = 'button'
  button.className = 'extra-btn'
  const current = items.find(item => item.value === value) || items[0] || { label: title, value: value }
  button.textContent = `${title}：${current?.label || ''}`
  control.appendChild(button)

  const menu = document.createElement('ul')
  menu.className = 'extra-menu'
  const menuItems = []
  items.forEach(item => {
    const li = document.createElement('li')
    li.textContent = item.label
    if (item.value === value) li.classList.add('active')
    li.addEventListener('click', (e) => {
      e.stopPropagation()
      menuItems.forEach(entry => entry.el.classList.toggle('active', entry.value === item.value))
      button.textContent = `${title}：${item.label}`
      onSelect?.(item.value)
      closeMenu()
    })
    menuItems.push({ el: li, value: item.value })
    menu.appendChild(li)
  })
  control.appendChild(menu)

  const handleOutside = (event) => {
    if (!control.contains(event.target)) {
      closeMenu()
    }
  }

  function openMenu() {
    control.classList.add('open')
    document.addEventListener('click', handleOutside, true)
  }

  function closeMenu() {
    control.classList.remove('open')
    document.removeEventListener('click', handleOutside, true)
  }

  dropdownCleanups.push(() => document.removeEventListener('click', handleOutside, true))

  button.addEventListener('click', (e) => {
    e.stopPropagation()
    if (control.classList.contains('open')) closeMenu()
    else openMenu()
  })

  return control
}

function renderExtraControls() {
  destroyExtraControls()
  if (!wrap.value) return
  const qList = getQualityList()
  const sList = getSubtitleList()
  if (!qList.length && !sList.length) return

  extraControlsEl = document.createElement('div')
  extraControlsEl.className = 'art-extra-controls'

  if (qList.length) {
    const control = createDropdown({
      title: '画质',
      value: props.quality || qList[0].value,
      items: qList,
      onSelect: (val) => emit('quality-change', val),
    })
    extraControlsEl.appendChild(control)
  }

  if (sList.length) {
    const control = createDropdown({
      title: '设置',
      value: props.subtitle,
      items: sList,
      onSelect: (val) => emit('subtitle-change', val),
    })
    extraControlsEl.appendChild(control)
  }

  wrap.value.appendChild(extraControlsEl)
}

function applySubtitle() {
  if (!art) return
  const url = props.subtitle || ''
  if (!url) {
    if (art.subtitle) art.subtitle.show = false
    return
  }
  const type = url.endsWith('.ass') ? 'ass' : 'vtt'
  if (!art.subtitle || typeof art.subtitle.switch !== 'function') {
    art.subtitle = {
      url,
      type,
      encoding: 'utf-8',
      style: { color: '#fff', 'font-size': '18px', 'text-shadow': '0 1px 2px rgba(0,0,0,.6)' },
    }
  } else {
    art.subtitle.switch(url)
    art.subtitle.type = type
  }
  art.subtitle.show = true
}

function createArt() {
  if (!props.src) {
    console.warn('[Art] src 为空，未创建播放器实例')
    return
  }
  if (art) { art.destroy(false); art = null }
  destroyExtraControls()

  art = new Artplayer({
    container: wrap.value,
    url: props.src,
    poster: props.poster,
    autoplay: props.autoPlay,
    muted: props.muted,
    autoSize: true,
    autoMini: true,
    setting: true,          // 显示“设置”入口
    hotkey: true,
    pip: true,              // 画中画
    flip: true,             // 反转
    rotate: true,           // 旋转
    playbackRate: true,     // 倍速按钮
    aspectRatio: true,      // 比例
    fullscreen: true,
    fullscreenWeb: true,    // 网页全屏（影院）
    miniProgressBar: true,
    lang: 'zh-cn',
    theme: '#3596e5',
    moreVideoAttr: { crossOrigin: 'anonymous', playsinline: true },
    // m3u8 支持
    customType: {
      m3u8: (video, url, artInstance) => {
        if (Hls.isSupported()) {
          const hls = new Hls()
          hls.loadSource(url)
          hls.attachMedia(video)
          artInstance.on('destroy', () => hls.destroy())
        } else if (video.canPlayType('application/vnd.apple.mpegurl')) {
          video.src = url
        } else {
          artInstance.notice.show = '当前环境不支持 HLS'
        }
      },
    },
  })

  // 起始时间
  if (props.initialTime > 0) art.seek(props.initialTime)

  // 中文增强
  art.i18n.update({
    'Play': '播放', 'Pause': '暂停', 'Speed': '倍速', 'Playback rate': '倍速',
    'PIP Mode': '画中画', 'Web Fullscreen': '网页全屏', 'Fullscreen': '全屏',
    'Settings': '设置', 'Flip': '反转', 'Rotate': '旋转', 'Aspect ratio': '画面比例',
  })

  // —— 自定义按钮：后退10秒 / 前进10秒 / 下载 —— //
// 后退10秒
  art.controls.add({
    position: 'left',
    html: `
    <svg xmlns="http://www.w3.org/2000/svg" width="22" height="22" fill="white" viewBox="0 0 24 24">
      <path d="M12 5V2L8 6l4 4V7c3.31 0 6 2.69 6 6a6 6 0 0 1-6 6v2a8 8 0 0 0 0-16zm-2 9v-2H6v2h4z"/>
    </svg>
  `,
    tooltip: '后退10秒',
    click: (ctx) => ctx.seek(Math.max(ctx.currentTime - 10, 0)),
  })

// 前进10秒
  art.controls.add({
    position: 'left',
    html: `
    <svg xmlns="http://www.w3.org/2000/svg" width="22" height="22" fill="white" viewBox="0 0 24 24">
      <path d="M12 5V2l4 4-4 4V7a6 6 0 0 0-6 6c0 3.31 2.69 6 6 6v2a8 8 0 0 1 0-16zm2 9v-2h4v2h-4z"/>
    </svg>
  `,
    tooltip: '前进10秒',
    click: (ctx) => ctx.seek(Math.min(ctx.currentTime + 10, ctx.duration || 0)),
  })
  applySubtitle()
  renderExtraControls()
}

onMounted(createArt)
onBeforeUnmount(() => art?.destroy?.())
onBeforeUnmount(destroyExtraControls)

// 切换视频地址时平滑切换
watch(() => props.src, (val) => { if (art) art.switchUrl(val) })

watch(() => props.qualities, () => { if (art) renderExtraControls() }, { deep: true })
watch(() => props.quality, () => { if (art) renderExtraControls() })
watch(() => props.subtitles, () => {
  if (!art) return
  renderExtraControls()
  applySubtitle()
}, { deep: true })
watch(() => props.subtitle, () => {
  if (!art) return
  renderExtraControls()
  applySubtitle()
})
</script>

<style scoped>
.art-wrap{
  width:100%;
  max-width:1600px;
  margin:0 auto;
  aspect-ratio:16/9;
  background:#000;
  border-radius:10px;
  overflow:hidden;
  position:relative;
}
.art-wrap .art-control svg {
  transition: transform .15s ease, filter .15s ease, color .15s ease;
}
.art-wrap .art-control:hover svg {
  transform: scale(1.18);
  color: #3596e5; /* 或用当前 Artplayer theme 色 */
  filter: drop-shadow(0 0 4px rgba(53,150,229,.6));
}

.art-wrap :deep(.art-extra-controls) {
  position: absolute;
  right: 16px;
  bottom: 16px;
  display: flex;
  gap: 10px;
  z-index: 10;
}

.art-wrap :deep(.extra-control) {
  position: relative;
}

.art-wrap :deep(.extra-btn) {
  background: rgba(0, 0, 0, 0.6);
  color: #fff;
  border: 1px solid rgba(255, 255, 255, 0.3);
  border-radius: 999px;
  padding: 4px 14px;
  font-size: 13px;
  cursor: pointer;
  transition: all 0.2s ease;
}

.art-wrap :deep(.extra-btn:hover) {
  background: rgba(0, 0, 0, 0.8);
}

.art-wrap :deep(.extra-control .extra-menu) {
  position: absolute;
  right: 0;
  bottom: calc(100% + 8px);
  background: rgba(0, 0, 0, 0.85);
  border: 1px solid rgba(255, 255, 255, 0.2);
  border-radius: 8px;
  padding: 6px 0;
  min-width: 120px;
  list-style: none;
  margin: 0;
  opacity: 0;
  pointer-events: none;
  transform: translateY(6px);
  transition: all 0.15s ease;
  backdrop-filter: blur(4px);
}

.art-wrap :deep(.extra-control.open .extra-menu) {
  opacity: 1;
  pointer-events: auto;
  transform: translateY(0);
}

.art-wrap :deep(.extra-control .extra-menu li) {
  padding: 6px 14px;
  cursor: pointer;
  color: #fff;
  font-size: 13px;
}

.art-wrap :deep(.extra-control .extra-menu li:hover),
.art-wrap :deep(.extra-control .extra-menu li.active) {
  background: rgba(255, 255, 255, 0.1);
}

</style>
