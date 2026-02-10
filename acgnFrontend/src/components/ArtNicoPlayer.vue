<template>
  <div ref="wrap" class="art-wrap"></div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, watch, defineProps, defineEmits, h, render } from 'vue'
import Artplayer from 'artplayer'
import Hls from 'hls.js'
// 引入 Heroicons
import { SignalIcon, ChatBubbleLeftRightIcon } from '@heroicons/vue/24/outline'

const props = defineProps({
  src: { type: String, required: true },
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
const playbackRates = [0.5, 0.75, 1, 1.25, 1.5, 2]

// --- 数据处理工具函数 ---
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
    list.push({ label: '关闭', value: '' })
  }
  return list
}

// --- DOM 操作逻辑 ---

function destroyExtraControls() {
  dropdownCleanups.splice(0).forEach(fn => fn?.())
  if (extraControlsEl) {
    extraControlsEl.remove()
    extraControlsEl = null
  }
}

// 创建类似原生风格的下拉菜单
function createDropdown({ title, value, items, onSelect, icon: IconComp }) {
  const control = document.createElement('div')
  // 添加 art-control 类以便继承部分原生行为（如高度对齐）
  control.className = 'extra-control art-control'

  const button = document.createElement('div')
  button.className = 'extra-btn'

  const current = items.find(item => item.value === value) || items[0] || { label: title, value: value }

  // 1. 图标部分
  const iconWrap = document.createElement('span')
  iconWrap.className = 'extra-icon'
  button.appendChild(iconWrap)

  if (IconComp) {
    // 渲染 Heroicons，设置宽高使其与原生图标一致
    render(h(IconComp, { class: 'w-5 h-5' }), iconWrap)
    dropdownCleanups.push(() => render(null, iconWrap))
  }

  // 2. 文本部分 (例如: "1080P")
  const textWrap = document.createElement('span')
  textWrap.className = 'extra-text'
  // 简化显示：只显示当前选中的 label，去除 "画质：" 前缀以保持简洁，更像原生风格
  textWrap.textContent = current?.label || title
  button.appendChild(textWrap)

  control.appendChild(button)

  // 3. 下拉菜单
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

      // 更新按钮文字
      textWrap.textContent = item.label

      onSelect?.(item.value)
      closeMenu()
    })
    menuItems.push({ el: li, value: item.value })
    menu.appendChild(li)
  })

  control.appendChild(menu)

  const handleOutside = (event) => {
    if (!control.contains(event.target)) closeMenu()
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
  // 使用 art-controls-left 或 right 的对齐方式
  extraControlsEl.className = 'art-extra-controls'

  // 画质
  if (qList.length) {
    const control = createDropdown({
      title: '画质',
      value: props.quality || qList[0].value,
      items: qList,
      icon: SignalIcon,
      onSelect: (val) => emit('quality-change', val),
    })
    extraControlsEl.appendChild(control)
  }

  // 字幕
  if (sList.length) {
    const control = createDropdown({
      title: '字幕',
      value: props.subtitle,
      items: sList,
      icon: ChatBubbleLeftRightIcon,
      onSelect: (val) => emit('subtitle-change', val),
    })
    extraControlsEl.appendChild(control)
  }

  // 插入到 Artplayer 控制栏右侧区域的最前面
  const rightControls =
      (art?.template && (art.template.$controlsRight || art.template.controlsRight)) ||
      wrap.value.querySelector('.art-controls-right')

  if (rightControls) {
    rightControls.prepend(extraControlsEl)
  } else {
    wrap.value.appendChild(extraControlsEl)
  }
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

function buildSettings() {
  return [
    {
      html: '播放速度',
      tooltip: '1x',
      selector: playbackRates.map(rate => ({ html: `${rate}x`, value: rate })),
      onSelect: (item) => {
        if (art) art.playbackRate = item.value
        return item.html
      },
    },
    {
      html: '循环播放',
      tooltip: '关闭',
      selector: [
        { html: '开启', value: true },
        { html: '关闭', value: false },
      ],
      onSelect: (item) => {
        if (art) art.loop = item.value
        return item.html
      },
    },
  ]
}

function createArt() {
  if (!props.src) return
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
    setting: true,
    settings: buildSettings(),
    hotkey: true,
    pip: true,
    fullscreen: true,
    fullscreenWeb: true,
    miniProgressBar: true,
    lang: 'zh-cn',
    theme: '#3596e5',
    moreVideoAttr: { crossOrigin: 'anonymous', playsinline: true },
    customType: {
      m3u8: (video, url, artInstance) => {
        if (Hls.isSupported()) {
          const hls = new Hls()
          hls.loadSource(url)
          hls.attachMedia(video)
          artInstance.on('destroy', () => hls.destroy())
        } else if (video.canPlayType('application/vnd.apple.mpegurl')) {
          video.src = url
        }
      },
    },
  })

  if (props.initialTime > 0) art.seek(props.initialTime)

  art.i18n.update({
    'Play': '播放', 'Pause': '暂停', 'Speed': '倍速', 'PIP Mode': '画中画',
    'Web Fullscreen': '网页全屏', 'Fullscreen': '全屏', 'Settings': '设置'
  })

  // 渲染自定义控件
  renderExtraControls()
  applySubtitle()
}

onMounted(createArt)
onBeforeUnmount(() => art?.destroy?.())
onBeforeUnmount(destroyExtraControls)

watch(() => props.src, (val, oldVal) => {
  if (!art || !val || val === oldVal) return
  const video = art.video
  const lastTime = Number(video?.currentTime || 0)
  const wasPlaying = !!video && !video.paused && !video.ended

  art.switchUrl(val)

  const nextVideo = art.video
  if (!nextVideo) return

  const restoreProgress = () => {
    if (lastTime > 0) {
      const duration = Number(nextVideo.duration || 0)
      const safeTime = duration > 0 ? Math.min(lastTime, Math.max(duration - 0.5, 0)) : lastTime
      nextVideo.currentTime = safeTime
    }
    if (wasPlaying) {
      const playPromise = nextVideo.play?.()
      if (playPromise && typeof playPromise.catch === 'function') {
        playPromise.catch(() => {})
      }
    }
  }

  nextVideo.addEventListener('loadedmetadata', restoreProgress, { once: true })
})
watch([() => props.qualities, () => props.subtitles], () => { if (art) renderExtraControls() }, { deep: true })
watch([() => props.quality, () => props.subtitle], () => { if (art) renderExtraControls(); applySubtitle() })
</script>

<style scoped>
.art-wrap {
  width: 100%;
  max-width: 1600px;
  margin: 0 auto;
  aspect-ratio: 16/9;
  background: #000;
  border-radius: 10px;
  overflow: hidden;
  position: relative;
  /* 防止图标在外部影响 */
  --art-theme: #3596e5;
}

/* --- 自定义控件容器 --- */
.art-wrap :deep(.art-extra-controls) {
  display: flex;
  height: 100%; /* 填满控制栏高度 */
  align-items: center;
}

/* --- 单个控件包装 --- */
.art-wrap :deep(.extra-control) {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  height: 100%; /* 关键：高度与原生控件一致 */
  cursor: pointer;
  margin-right: 5px; /* 控件间距 */
}

/* --- 按钮主体 (透明风格) --- */
.art-wrap :deep(.extra-btn) {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  padding: 0 10px;
  height: 100%;
  color: rgba(255, 255, 255, 0.8); /* 默认微透明白色 */
  font-size: 13px;
  transition: all 0.2s ease;
  background: transparent; /* 关键：去除背景 */
  border: none; /* 关键：去除边框 */
  border-radius: 0;
}

/* 悬停效果：变亮，像原生图标一样 */
.art-wrap :deep(.extra-btn:hover),
.art-wrap :deep(.extra-control.open .extra-btn) {
  color: #fff;
  opacity: 1;
}

/* 文本微调 */
.art-wrap :deep(.extra-text) {
  font-weight: 500;
  white-space: nowrap;
}

/* 图标微调 */
.art-wrap :deep(.extra-icon) {
  display: flex;
  align-items: center;
  justify-content: center;
}

/* --- 下拉菜单 (保持原有逻辑，微调位置) --- */
.art-wrap :deep(.extra-menu) {
  position: absolute;
  left: 50%;
  transform: translateX(-50%) translateY(10px);
  bottom: 45px; /* 控制栏高度之上 */
  background: rgba(21, 21, 21, 0.9); /* 深色背景 */
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 4px;
  padding: 5px 0;
  min-width: 100px;
  list-style: none;
  margin: 0;
  opacity: 0;
  visibility: hidden;
  transition: all 0.2s ease;
  backdrop-filter: blur(5px);
  z-index: 50;
  text-align: center;
  box-shadow: 0 5px 15px rgba(0,0,0,0.3);
}

.art-wrap :deep(.extra-control.open .extra-menu) {
  opacity: 1;
  visibility: visible;
  transform: translateX(-50%) translateY(0);
}

.art-wrap :deep(.extra-menu li) {
  padding: 8px 15px;
  cursor: pointer;
  color: #ccc;
  font-size: 13px;
  transition: background 0.15s;
}

.art-wrap :deep(.extra-menu li:hover) {
  background: rgba(255, 255, 255, 0.1);
  color: #fff;
}

.art-wrap :deep(.extra-menu li.active) {
  color: var(--art-theme); /* 选中高亮色 */
}
</style>
