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
        <!-- 左列 -->
        <div class="left">
          <!-- 播放器 -->
          <div class="module-box">
            <ArtNicoPlayer
                :src="currentPlayUrl || testVideo"
                poster="/covers/demo.jpg"
                :autoPlay="false"
                :muted="false"
                :initialTime="0"
                @timeupdate="onTime"
                @ended="onEnded"
            />
          </div>

          <!-- 互动条 -->
          <div class="module-box">
            <InteractionBar
                :like="stats.like"
                :dislike="stats.dislike"
                v-model:liked="state.liked"
                v-model:disliked="state.disliked"
                :collected="state.collected"
                :subscribed="state.subscribed"
                :quality="quality"
                :qualities="qualityOptions"
                :subtitle="subtitle"
                :subtitles="subtitleOptions"
                @quality-change="onQualityChange"
                @subtitle-change="v => subtitle = v"
                @collect="toggleCollect"
                @subscribe="toggleSubscribe"
                @share="share"
            />
          </div>

          <!-- 视频信息 -->
          <div class="module-box">
            <VideoMetaCard
                :title="ep.title"
                :epNo="ep.epNo"
                :duration="ep.duration"
                :publishTime="ep.publishTime"
                :cover="ep.cover"
                :seriesTitle="animeTitle"
                :tags="ep.tags"
                :region="ep.region"
                :summary="ep.summary"
            />
          </div>

          <!-- 评论区域 -->
          <div class="module-box">
            <CommentSection
                :total="commentTotal"
                :userAvatar="userAvatar"
                @post="handlePostComment"
            />
          </div>
        </div>

        <!-- 右列 -->
        <div class="right">
          <div class="module-box">
            <div class="aside-title">视频合集</div>
            <PlaylistSection
                :episodes="episodeList"
                :activeId="ep.id"
                @select="goEpisode"
            />
          </div>

          <div class="module-box">
            <div class="aside-title">相关推荐</div>
            <RecommendList :list="recommends" @open="openRecommend"/>
          </div>
        </div>
      </div>
    </ContentState>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import ContentState from '@/components/ContentState.vue'
import ArtNicoPlayer from '@/components/ArtNicoPlayer.vue'

import InteractionBar from '@/components/anime/InteractionBar.vue'
import VideoMetaCard from '@/components/anime/VideoMetaCard.vue'
import CommentSection from '@/components/CommentSection.vue'
import PlaylistSection from '@/components/anime/Playlist.vue'
import RecommendList from '@/components/anime/RecommendList.vue'

import { getAnimeEpisodes, reportPlayProgress } from '@/js/animeApi'

const route = useRoute()
const router = useRouter()

// 解析路由
const rawId = Number(route.params.id)
const epId = Number.isFinite(rawId) ? rawId : 0
const animeId = Number.isFinite(epId) ? Math.floor(epId / 1000) : 0

const isLoading = ref(true)
const loadError = ref(null)
const ep = ref(null)
const episodeList = ref([])
const animeTitle = ref('')

const quality = ref('1080P')
const subtitle = ref('') // url
const qualityOptions = ref(['360P','720P','1080P'])
const subtitleOptions = ref([]) // [{lang,url}]

const testVideo = ref('/videos/testVideo1.mp4')
const currentPlayUrl = computed(() => {
  const s = ep.value?.sources?.find(x => x.quality === quality.value)
  return s?.url || ''
})

// 互动状态与统计
const state = ref({ liked:false, disliked:false, collected:false, subscribed:false })
const stats = ref({ like: 5515, dislike: 0 })
const userAvatar = '/avatar/default.png'
const commentTotal = ref(432)

// 推荐
const recommends = ref([
  {id:9001, title:'相关视频 A', duration:'5:12', author:'官方', cover:'/covers/demo.jpg'},
  {id:9002, title:'相关视频 B', duration:'4:20', author:'官方', cover:'/covers/demo.jpg'}
])

async function loadEpisode(){
  isLoading.value = true
  loadError.value = null
  ep.value = null
  try{
    const all = await getAnimeEpisodes(animeId) || []
    episodeList.value = all.map(x => ({
      id:x.id, epNo:x.epNo, title:x.title, cover:x.cover || '/covers/demo.jpg'
    }))
    animeTitle.value = '番剧' + animeId
    const target = all.find(x => x.id === epId)
    if(!target) throw new Error(`未找到 epId=${epId}`)
    ep.value = target
    quality.value = target?.sources?.[0]?.quality || '1080P'
    subtitle.value = target?.subtitles?.[0]?.url || ''
    subtitleOptions.value = (target?.subtitles || []).map(s => ({ lang: s.lang || '字幕', url: s.url }))
    commentTotal.value = target?.commentCount || commentTotal.value
  }catch(e){
    loadError.value = e?.message || '加载失败，请稍后重试'
  }finally{
    isLoading.value = false
  }
}

function onQualityChange(){
  // 仅保留时间上报逻辑（ArtNicoPlayer 内部切流由组件完成）
}
let tick = 0
async function onTime(e){
  tick++
  if (tick % 30 === 0) {
    try{ await reportPlayProgress(epId, (e?.target?.currentTime | 0)) }catch{}
  }
}
async function onEnded(){
  try{ await reportPlayProgress(epId, 0) }catch{}
}

function toggleCollect(){ state.value.collected = !state.value.collected }
function toggleSubscribe(){ state.value.subscribed = !state.value.subscribed }
function share(){ /* 集成系统分享或复制链接 */ }

function handlePostComment(text){
  commentTotal.value += 1
  // 提交后端接口留空
}

function goEpisode(item){
  router.push({ name: 'Player', params: { id: item.id } })
}

function openRecommend(v){
  // 根据你的路由模型跳转
  router.push({ name:'Player', params:{ id: v.id } })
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

