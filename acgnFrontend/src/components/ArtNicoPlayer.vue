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
  downloadUrl: { type: String, default: '' },  // 下载直链（后端建议加 attachment 响应头）
})

const wrap = ref(null)
let art = null

// 画质菜单（如不需要可设为空数组）
const qualities = [
  { html: '自动',  url: '/m3u8/index.m3u8', default: true },
  { html: '1080p', url: '/m3u8/1080/index.m3u8' },
  { html: '720p',  url: '/m3u8/720/index.m3u8'  },
  { html: '480p',  url: '/m3u8/480/index.m3u8'  },
]

// 字幕菜单（如不需要可设为空数组）
const subs = [
  { html: '中文字幕', url: '/sub/zh.vtt' },
  { html: '英文字幕', url: '/sub/en.vtt' },
  { html: '关闭',     url: '' },
]

function createArt() {
  if (!props.src) {
    console.warn('[Art] src 为空，未创建播放器实例')
    return
  }
  if (art) { art.destroy(false); art = null }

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

  art.controls.add({
    position: 'right',
    html: '下载',
    tooltip: '下载视频',
    click() {
      if (props.downloadUrl) {
        const a = document.createElement('a')
        a.href = props.downloadUrl
        a.download = ''
        document.body.appendChild(a)
        a.click()
        a.remove()
      } else {
        art.notice.show = '暂无下载链接'
      }
    },
  })

  // 字幕菜单（可选）
  if (subs.length) {
    const def = subs.find(s => s.url) || null
    if (def) {
      art.subtitle = {
        url: def.url,
        type: def.url.endsWith('.ass') ? 'ass' : 'vtt',
        encoding: 'utf-8',
        style: { color: '#fff', 'font-size': '18px', 'text-shadow': '0 1px 2px rgba(0,0,0,.6)' },
      }
    }
    art.setting.add({
      name: 'subtitle',
      html: '字幕',
      selector: subs.map(s => ({
        html: s.html,
        url: s.url,
        default: def ? s.url === def.url : false,
      })),
      onSelect(item) {
        if (item.url) { art.subtitle.switch(item.url); art.subtitle.show = true }
        else { art.subtitle.show = false }
        return item.html
      },
    })
  }

  // 画质菜单（可选）
  if (qualities.length) {
    const defQ = qualities.find(q => q.default) || qualities[0]
    art.setting.add({
      name: 'quality',
      html: '画质',
      tooltip: defQ.html,
      selector: qualities.map(q => ({
        html: q.html,
        url: q.url,
        default: q === defQ,
      })),
      onSelect(item) {
        art.setting.update({ name: 'quality', tooltip: item.html })
        art.switchUrl(item.url)
        return item.html
      },
    })
  }
}

onMounted(createArt)
onBeforeUnmount(() => art?.destroy?.())

// 切换视频地址时平滑切换
watch(() => props.src, (val) => { if (art) art.switchUrl(val) })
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
}
.art-wrap .art-control svg {
  transition: transform .15s ease, filter .15s ease, color .15s ease;
}
.art-wrap .art-control:hover svg {
  transform: scale(1.18);
  color: #3596e5; /* 或用当前 Artplayer theme 色 */
  filter: drop-shadow(0 0 4px rgba(53,150,229,.6));
}

</style>
