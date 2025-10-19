<template>
  <div class="page-wrap">
    <ContentState
        :loading="isLoading"
        :error="loadError"
        :empty="!ep"
        empty-description="未找到对应剧集"
        @retry="loadEpisode"
    >
      <div class="page" v-if="ep">
        <div class="video-wrap module-box">
          <ArtNicoPlayer
              :src="testVideo"
          poster="/covers/demo.jpg"
          :autoPlay="false"
          :muted="false"
          :initialTime="0"
          />

        </div>

        <div class="ep-meta module-box">
          <h2>{{ ep.title }}</h2>
          <div class="sub">第 {{ ep.epNo }} 话 · {{ Math.round(ep.duration/60) }} 分钟</div>
        </div>
      </div>
    </ContentState>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { getAnimeEpisodes, reportPlayProgress } from '@/js/animeApi'
import ContentState from '@/components/ContentState.vue'
import ArtNicoPlayer from '@/components/ArtNicoPlayer.vue'

const route = useRoute()

// 路由参数健壮性
const rawId = Number(route.params.id)
const epId = Number.isFinite(rawId) ? rawId : 0
const animeId = Number.isFinite(epId) ? Math.floor(epId / 1000) : 0

const ep = ref(null)
const quality = ref('1080P')
const subtitle = ref('') // url
const videoRef = ref(null)
const isLoading = ref(true)
const loadError = ref(null)
const testVideo = ref('/videos/testVideo1.mp4')

// 修正：第二段可选链
const currentSource = computed(() => ep.value?.sources?.find(s => s.quality === quality.value))

function onQualityChange () {
  const v = videoRef.value
  const source = currentSource.value
  if (!v || !source?.url) return
  const cur = v.currentTime
  v.src = source.url
  v.addEventListener('loadedmetadata', () => {
    v.currentTime = cur
    v.play().catch(() => {})
  }, { once: true })
}

let tick = 0
async function onTime (e) {
  tick++
  if (tick % 30 === 0) {
    try {
      await reportPlayProgress(epId, (e.target.currentTime | 0))
    } catch (err) {
      // 静默失败，避免打断播放
      // console.warn('reportPlayProgress failed', err)
    }
  }
}

async function onEnded () {
  try {
    await reportPlayProgress(epId, 0)
  } catch {}
}

async function loadEpisode () {
  isLoading.value = true
  loadError.value = null
  ep.value = null

  try {
    const all = await getAnimeEpisodes(animeId)
    const list = Array.isArray(all) ? all : []
    const target = list.find(x => x.id === epId) || null

    if (!target) {
      throw new Error(`未找到 epId=${epId} 的剧集`)
    }

    ep.value = target

    // 默认清晰度：取 sources[0]，否则保留 1080P
    quality.value = target?.sources?.[0]?.quality || '1080P'

    // 默认字幕：取第一条
    subtitle.value = target?.subtitles?.[0]?.url || ''
  } catch (error) {
    console.error('加载剧集失败', error)
    loadError.value = error?.message || '加载失败，请稍后重试'
    ep.value = null
  } finally {
    isLoading.value = false
  }
}

onMounted(loadEpisode)
</script>


<style scoped>
.page-wrap{
  width: 100%;
  max-width: 1600px;
  margin: 0 auto;
  padding: 16px 20px;
  display: block;
}

/* 页面与模块 */
.page {
  max-width: 1600px;
  padding: 16px;
}
.module-box {
  margin-top: 10px;
  background: #fff;
  padding: 12px;
  border-radius: 8px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, .06);
  border: 1px solid #eaeaea;
}
/* 播放器 */
.video-wrap video {
  width: 100%;
  display: block;
  background: #000;
  border-radius: 6px;
}
.toolbar {
  display: flex;
  gap: 16px;
  align-items: center;
  padding: 8px 0;
}
.toolbar select {
  background: #fff;
  border: 1px solid #ccc;
  border-radius: 6px;
  padding: 4px 8px;
}
.back {
  margin-left: auto;
  color: #3366ff;
  border: 1px solid #d0d7ff;
  border-radius: 8px;
  padding: 4px 10px;
}

/* 元信息 */
.ep-meta .sub { color: #666; }

</style>
