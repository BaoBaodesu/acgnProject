<template>
  <div class="page-wrap">
    <ContentState
        :loading="isLoading"
        :error="loadError"
        :empty="!ep"
        empty-description="未找到对应剧集"
        @retry="loadEpisode"
    >
      <div class="grid" v-if="ep">
        <div class="left">
          <div class="module-box">
            <ArtNicoPlayer
                :src="currentPlayUrl || testVideo"
                :poster="animeDetail?.cover || '/covers/demo.jpg'"
                :autoPlay="false"
                :muted="false"
                :initialTime="0"
                :qualities="qualityOptions"
                :quality="quality"
                :subtitles="subtitleOptions"
                :subtitle="subtitle"
                @quality-change="onQualitySelect"
                @subtitle-change="onSubtitleSelect"
                @timeupdate="onTime"
                @ended="onEnded"
            />
          </div>

          <div class="module-box">
            <InteractionBar
                :like="stats.like"
                :dislike="stats.dislike"
                v-model:liked="state.liked"
                v-model:disliked="state.disliked"
                v-model:collected="state.collected"
                v-model:subscribed="state.subscribed"
                @like="toggleLike"
                @dislike="toggleDislike"
                @collect="toggleCollect"
                @subscribe="toggleSubscribe"
                @share="share"
                @download="downloadEpisode"
            />
          </div>

          <div class="module-box">
            <VideoMetaCard
                :title="ep.title"
                :epNo="ep.epNo"
                :duration="ep.duration"
                :publishTime="ep.publishTime"
                :cover="animeDetail?.cover"
                :seriesTitle="animeTitle"
                :tags="animeDetail?.tags"
                :region="animeDetail?.region"
                :statusText="animeDetail?.status"
                :summary="animeDetail?.summary"
            />
          </div>

          <div class="module-box">
            <CommentSection
                :total="commentTotal"
                :userAvatar="userAvatar"
                @post="handlePostComment"
            />
          </div>
        </div>

        <div class="right">
          <div class="module-box">
            <div class="aside-title">视频合集</div>
            <PlaylistSection
                :episodes="episodeList"
                :activeId="ep.id"
                @select="goEpisode"
            />
          </div>

          <div class="module-box" v-if="recommends.length">
            <div class="aside-title">相关推荐</div>
            <RecommendList :list="recommends" @open="openRecommend"/>
          </div>
        </div>
      </div>
    </ContentState>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import ContentState from '@/components/ContentState.vue'
import ArtNicoPlayer from '@/components/ArtNicoPlayer.vue'

import InteractionBar from '@/components/anime/InteractionBar.vue'
import VideoMetaCard from '@/components/anime/VideoMetaCard.vue'
import CommentSection from '@/components/CommentSection.vue'
import PlaylistSection from '@/components/anime/Playlist.vue'
import RecommendList from '@/components/anime/RecommendList.vue'

import { getAnimeEpisodes, getAnimeDetail, getRelatedAnimes } from '@/api/animeApi.js'
import {
  fetchAnimeInteraction,
  saveEpisodeProgress,
  toggleAnimeDislike,
  toggleAnimeFavorite,
  toggleAnimeFollow,
  toggleAnimeLike
} from '@/api/animeInteraction'

const route = useRoute()
const router = useRouter()

const contentId = ref(route.params.id ? String(route.params.id) : "")
const pendingEpisodeId = ref(route.query.episodeId != null ? String(route.query.episodeId) : null)
const unwrap = (res) => (res && typeof res === 'object' && 'data' in res ? res.data : res)

const isLoading = ref(true)
const loadError = ref(null)
const ep = ref(null)
const episodeList = ref([])
const animeDetail = ref(null)

const quality = ref('1080P')
const subtitle = ref('')
const qualityOptions = ref(['480P','720P','1080P'])
const subtitleOptions = ref([])

const testVideo = ref('')

function normQ(q) {
  return (q || '').toString().trim().toLowerCase(); // '1080p' == '1080P'
}

function sortSourcesLatestFirst(list = []) {
  // 用 URL 里的时间戳/文件名做一个“倒序”，新文件在前
  const arr = [...list];
  arr.sort((a, b) => {
    const sa = a?.url || '', sb = b?.url || '';
    return sb.localeCompare(sa); // 字符串倒序：...230530_... 会排在 ...225233_... 前
  });
  return arr;
}

const currentPlayUrl = computed(() => {
  const raw = Array.isArray(ep.value?.sources) ? ep.value.sources : [];
  const sources = sortSourcesLatestFirst(raw);

  // 1) 先按清晰度（忽略大小写）找
  const prefer = sources.find(s => normQ(s.quality) === normQ(quality.value));
  if (prefer?.url) return prefer.url;

  // 2) 找不到就用“新文件中的第一个”
  return sources[0]?.url || '';
});

const animeTitle = computed(() => animeDetail.value?.title || '')

const state = ref({ liked:false, disliked:false, collected:false, subscribed:false })
const stats = ref({ like: 5515, dislike: 0 })
const userAvatar = '/avatar/default.png'
const commentTotal = ref(432)

const recommends = ref([])
const contentNumericId = computed(() => Number(contentId.value || 0))

async function loadInteractionState() {
  if (!contentNumericId.value) return
  try {
    const res = await fetchAnimeInteraction(contentNumericId.value)
    const data = unwrap(res) || {}
    state.value.liked = !!data.liked
    state.value.disliked = !!data.disliked
    state.value.collected = !!data.favorited
    state.value.subscribed = !!data.followed
  } catch (error) {
    console.warn('获取互动状态失败', error)
  }
}

async function loadEpisode() {
  if (!contentId.value) {
    loadError.value = '无效的视频ID'
    ep.value = null
    return
  }
  isLoading.value = true
  loadError.value = null
  ep.value = null
  try {
    const [detailData, episodesData, relatedData] = await Promise.all([
      getAnimeDetail(contentId.value),
      getAnimeEpisodes(contentId.value),
      getRelatedAnimes(contentId.value, 6)
    ])
    animeDetail.value = detailData || null
    episodeList.value = Array.isArray(episodesData)
        ? episodesData.map(item => ({
          ...item,
          id: String(item.id),
          cover: item.cover || detailData?.cover || '/covers/demo.jpg'
        }))
        : []

    recommends.value = Array.isArray(relatedData)
        ? relatedData.map(item => ({
          id: item.id,
          title: item.title,
          duration: item.totalEpisodes ? `${item.totalEpisodes} 集` : '',
          author: item.region || '',
          cover: item.cover,
        }))
        : []
    await loadInteractionState()
    updateCurrentEpisode(pendingEpisodeId.value)
  } catch (error) {
    console.error('加载剧集信息失败', error)
    loadError.value = error?.message || '加载失败，请稍后重试'
    ep.value = null
    episodeList.value = []
    animeDetail.value = null
    recommends.value = []
  } finally {
    isLoading.value = false
  }
}

function updateCurrentEpisode(rawId) {
  let targetId = rawId != null ? String(rawId) : null
  let target = targetId ? episodeList.value.find(item => String(item.id) === targetId) : null

  if (!target) {
    target = episodeList.value[0] || null
    targetId = target?.id ?? null
  }
  if (targetId) {
    pendingEpisodeId.value = targetId
    const current = route.query.episodeId != null ? String(route.query.episodeId) : null
    if (current !== targetId) {
      router.replace({ name: 'Player', params: { id: contentId.value }, query: { episodeId: targetId } })
    }
  } else {
    pendingEpisodeId.value = null
    if (route.query.episodeId) {
      router.replace({ name: 'Player', params: { id: contentId.value } })
    }
  }
  ep.value = target
  if (target) {
    const sources = Array.isArray(target.sources) ? target.sources : []
    const opts = sources.map(s => (s.quality || '默认').toString())
        .map(s => s.toUpperCase())         // 显示统一成大写
    .filter((v, i, a) => a.indexOf(v) === i); // 去重
    qualityOptions.value = opts.length ? opts : ['默认']

    if (!qualityOptions.value.length) qualityOptions.value = ['默认']
    if (!qualityOptions.value.includes(quality.value)) {
      quality.value = qualityOptions.value[0]   // 质量值用大写
    }
    subtitleOptions.value = (target.subtitles || []).map(s => ({ lang: s.lang || '字幕', url: s.url }))
    if (!subtitleOptions.value.some(item => !item.url)) {
      subtitleOptions.value.push({ lang: '关闭字幕', url: '' })
    }
    const firstSubtitle = subtitleOptions.value.find(item => item.url)
    subtitle.value = firstSubtitle?.url || ''
    commentTotal.value = target.commentCount ?? commentTotal.value
  }
}

watch(() => route.params.id, (val) => {
  const next = val != null ? String(val) : ""
  if (next && next !== contentId.value) {
    contentId.value = next
    pendingEpisodeId.value = route.query.episodeId != null ? String(route.query.episodeId) : null
    loadEpisode()
  }
})

watch(() => route.query.episodeId, (val) => {
  const next = val != null ? String(val) : null
  if (pendingEpisodeId.value !== next) {
    pendingEpisodeId.value = next
    if (!isLoading.value) updateCurrentEpisode(next)
  }
})


function onQualitySelect(val){
  if (!val) return
  const match = qualityOptions.value.find(item => String(item).toUpperCase() === String(val).toUpperCase())
  if (match) {
    quality.value = match
  }
}

function onSubtitleSelect(val){
  subtitle.value = val || ''
}

function downloadEpisode(){
  const url = ep.value?.downloadUrl || currentPlayUrl.value
  if (!url) {
    if (typeof window !== 'undefined') window.alert('暂无可下载的视频链接')
    else console.warn('暂无可下载的视频链接')
    return
  }
  const a = document.createElement('a')
  a.href = url
  a.download = ''
  document.body.appendChild(a)
  a.click()
  a.remove()
}
let tick = 0
async function onTime(e){
  tick++
  if (tick % 30 === 0 && ep.value) {
    await reportProgress(Math.max(0, e?.target?.currentTime | 0))
  }
}
async function onEnded(){
  if (ep.value) {
    await reportProgress(0)
  }
}

async function toggleLike(next){
  const prev = state.value.liked
  state.value.liked = next
  try {
    const res = await toggleAnimeLike(contentNumericId.value)
    const liked = !!unwrap(res)
    state.value.liked = liked
    if (liked) state.value.disliked = false
  } catch (error) {
    console.warn('切换点赞失败', error)
    state.value.liked = prev
  }
}

async function toggleDislike(next){
  const prev = state.value.disliked
  state.value.disliked = next
  try {
    const res = await toggleAnimeDislike(contentNumericId.value)
    const disliked = !!unwrap(res)
    state.value.disliked = disliked
    if (disliked) state.value.liked = false
  } catch (error) {
    console.warn('切换点踩失败', error)
    state.value.disliked = prev
  }
}

async function toggleCollect(next){
  const prev = state.value.collected
  state.value.collected = next
  try {
    const res = await toggleAnimeFavorite(contentNumericId.value)
    state.value.collected = !!unwrap(res)
  } catch (error) {
    console.warn('切换收藏失败', error)
    state.value.collected = prev
  }
}

async function toggleSubscribe(next){
  const prev = state.value.subscribed
  state.value.subscribed = next
  try {
    const res = await toggleAnimeFollow(contentNumericId.value)
    state.value.subscribed = !!unwrap(res)
  } catch (error) {
    console.warn('切换追番失败', error)
    state.value.subscribed = prev
  }
}

function share(){ }

async function reportProgress(position){
  if (!ep.value || !contentNumericId.value) return
  try {
    await saveEpisodeProgress(
        contentNumericId.value,
        Number(ep.value.id),
        Number(ep.value.epNo || 0),
        position
    )
  } catch (error) {
    console.warn('上报播放进度失败', error)
  }
}

function handlePostComment(text){
  commentTotal.value += 1
}

function goEpisode(item){
  if (!item?.id) return
  router.push({ name: 'Player', params: { id: contentId.value }, query: { episodeId: String(item.id) } })
}


function openRecommend(v){
  if (!v?.id) return
  router.push({ name: 'AnimeDetail', params: { id: v.id } })
}

onMounted(loadEpisode)
</script>

<style scoped>
/* —— 基础容器与布局（桌面大屏） —— */
/* 容器：最大宽度 1600，左右留白 20 */
.page-wrap {
  width: 100%;
  max-width: 1600px;
  margin: 0 auto;
  padding: 16px 20px;
}

/* 网格：主列 + 360px 侧栏，列间距 16 */
.grid {
  display: grid;
  grid-template-columns: 1fr 360px;
  gap: 16px;
}

.left, .right { display: flex; flex-direction: column; gap: 12px; }

.module-box {
  background: #fff;
  border: 1px solid #eaeaea;
  border-radius: 8px;
  padding: 12px;
  box-shadow: 0 4px 12px rgba(0,0,0,.06);
}

.player-box { padding: 0; } /* 播放器容器去内边距 */
.aside-title { font-weight: 600; margin-bottom: 8px; }

/* 如果你用了保持 16:9 的外包裹（可选），保持播放器自适应 */
.player-aspect {
  position: relative;
  width: 100%;
  aspect-ratio: 16 / 9;
  background: #000;
  overflow: hidden;
  border-radius: 8px;
}
.player-aspect :global(video),
.player-aspect :global(canvas),
.player-aspect :global(.artplayer) {
  position: absolute; inset: 0;
  width: 100%; height: 100%;
}

/* —— 断点一：≤1600 —— 适配宽屏到中屏，略缩布局 —— */
@media (max-width: 1600px) {
  .page-wrap { max-width: 1400px; padding: 16px; }
  .grid { grid-template-columns: 1fr 340px; gap: 14px; }
}

/* —— 断点二：≤1400 —— 常见笔记本 1536/1366 更紧凑 —— */
@media (max-width: 1400px) {
  .page-wrap { max-width: 1280px; padding: 14px 16px; }
  .grid { grid-template-columns: 1fr 320px; gap: 14px; }
  .module-box { padding: 10px; }
}

/* —— 断点三：≤1200 —— 小一点的笔电，侧栏 300，间距 12 —— */
@media (max-width: 1200px) {
  .page-wrap { max-width: 1140px; padding: 12px 14px; }
  .grid { grid-template-columns: 1fr 300px; gap: 12px; }
  /* 互动条允许换行，避免溢出（如需放到 InteractionBar.vue 内则忽略这条） */
  .interaction-bar { flex-wrap: wrap; }
}

/* —— 断点四：≤1000 —— 平板/更窄笔记本，单列堆叠 —— */
@media (max-width: 1000px) {
  .page-wrap { max-width: 100%; padding: 10px 12px; }
  .grid { grid-template-columns: 1fr; gap: 12px; }
  .left, .right { gap: 10px; }
  .module-box { padding: 10px; }
}

/* —— 断点五：≤768 —— 手机进一步紧凑（可选） —— */
@media (max-width: 768px) {
  .page-wrap { padding: 8px 10px; }
  .module-box { border-radius: 6px; }
}
</style>

