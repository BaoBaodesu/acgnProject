<template>
  <div class="min-h-screen bg-gray-50 font-sans text-gray-800">
    <div
      v-if="loading && !loaded"
      class="fixed inset-0 z-50 flex items-center justify-center bg-white/80 backdrop-blur-sm"
    >
      <div class="text-center">
        <div class="inline-block w-16 h-16 border-4 border-blue-500 border-t-transparent rounded-full animate-spin"></div>
        <p class="mt-4 text-gray-600 text-lg">加载首页数据中...</p>
      </div>
    </div>

    <div
      v-if="error && !loading"
      class="fixed top-20 left-1/2 -translate-x-1/2 z-50 max-w-md"
    >
      <div class="bg-red-50 border border-red-200 rounded-lg p-4 shadow-lg">
        <div class="flex items-start gap-3">
          <div class="flex-1">
            <h3 class="text-red-800 font-medium">加载失败</h3>
            <p class="text-red-600 text-sm mt-1">{{ error }}</p>
            <button
              @click="refreshHomeData"
              class="mt-2 text-sm text-red-700 hover:text-red-900 underline"
            >
              点击重试
            </button>
          </div>
        </div>
      </div>
    </div>

    <main class="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-8">
      <!-- 顶部：轮播 + 今日专辑 + 小组件 -->
      <section class="grid grid-cols-1 lg:grid-cols-12 gap-6">
        <!-- 轮播图 -->
        <div
            class="lg:col-span-7 bg-white rounded-2xl shadow-sm overflow-hidden border border-gray-100 group"
        >
          <el-carousel trigger="click" height="400px" class="h-full">
            <el-carousel-item
                v-for="item in carouselItems"
                :key="item.id || item.contentId"
            >
              <div
                  class="relative w-full h-full cursor-pointer"
                  @click="handleCarouselClick(item)"
              >
                <img
                    :src="item.image || item.displayImageUrl || item.coverUrl || item.customImageUrl"
                    class="w-full h-full object-cover"
                />
                <div
                    class="absolute bottom-0 left-0 w-full p-6 bg-gradient-to-t from-black/80 to-transparent"
                >
                  <p
                      class="text-white text-xl font-bold tracking-wide"
                  >
                    {{ item.summary || item.title }}
                  </p>
                </div>
              </div>
            </el-carousel-item>
          </el-carousel>
        </div>

        <!-- 今日推荐专辑 -->
        <div
            class="lg:col-span-3 bg-white rounded-2xl shadow-sm border border-gray-100 p-5 flex flex-col items-center justify-center hover:shadow-md transition-shadow duration-300 cursor-pointer"
            @click="goToContent(todayAlbum)"
        >
          <div class="w-full flex items-center justify-between mb-4">
            <h2
                class="text-lg font-bold text-gray-900 flex items-center"
            >
              <MusicalNoteIcon class="w-5 h-5 mr-2 text-pink-500" />
              今日推荐专辑
            </h2>
            <button
                class="text-gray-400 hover:text-gray-600 transition-colors disabled:opacity-40 disabled:cursor-not-allowed"
                :disabled="todayAlbums.length <= 1"
                @click.stop="nextTodayAlbum"
                title="Switch"
            >
              <ArrowPathIcon class="w-5 h-5" />
            </button>
          </div>
          <template v-if="todayAlbum">
            <div
                class="relative w-full aspect-square rounded-xl overflow-hidden group mb-4"
            >
              <img
                  :src="todayAlbum.cover || todayAlbum.coverUrl"
                  class="w-full h-full object-cover transition-transform duration-500 group-hover:scale-110"
              />
              <div
                  class="absolute inset-0 bg-black/30 flex items-center justify-center opacity-0 group-hover:opacity-100 transition-opacity duration-300"
              >
                <PlayCircleIcon class="w-16 h-16 text-white" />
              </div>
            </div>
            <div class="text-center">
              <h3
                  class="font-bold text-gray-800 truncate px-2"
              >
                {{ todayAlbum.title }}
              </h3>
              <p class="text-sm text-gray-500 mt-1">
                {{ todayAlbum.type || todayAlbum.subtitle }}
              </p>
            </div>
          </template>
          <div v-else class="w-full aspect-square rounded-xl bg-gray-100 text-gray-500 text-sm flex items-center justify-center">
            暂无今日专辑
          </div>
        </div>

        <!-- 每日一卦 + 日期 -->
        <div class="lg:col-span-2 flex flex-col gap-6">
          <!-- 每日一卦 -->
          <div
              class="bg-white rounded-2xl shadow-sm border border-gray-100 p-5 flex-1 flex flex-col justify-between hover:shadow-md transition-shadow"
          >
            <div>
              <h3
                  class="font-bold text-gray-900 flex items-center gap-2 mb-2"
              >
                <SparklesIcon class="w-5 h-5 text-purple-500" />
                每日一卦
              </h3>
              <p
                  class="text-sm text-gray-600 leading-relaxed"
              >
                {{ fortune }}
              </p>
            </div>
            <button
                @click="drawFortune"
                class="self-end mt-4 px-4 py-1.5 text-xs font-medium text-purple-600 bg-purple-50 rounded-full hover:bg-purple-100 transition-colors"
            >
              抽签
            </button>
          </div>

          <!-- 日期与天气 -->
          <div
              class="bg-white rounded-2xl shadow-sm border border-gray-100 p-5 flex-1 flex flex-col justify-center hover:shadow-md transition-shadow"
          >
            <h3
                class="font-bold text-gray-900 flex items-center gap-2 mb-2"
            >
              <CalendarDaysIcon class="w-5 h-5 text-blue-500" />
              日期
            </h3>
            <p class="text-gray-500 text-sm">
              {{ date }}
            </p>
            <div class="mt-2">
              <p v-if="weatherLoading" class="text-xs text-gray-400">天气加载中...</p>
              <p v-else-if="weatherError" class="text-xs text-gray-400">{{ weatherError }}</p>
              <div
                  v-else
                  class="flex items-center gap-2 text-orange-500 font-medium"
              >
                <component :is="weatherIconComponent" class="w-5 h-5" />
                {{ displayTemperature }}°C {{ weatherText || '天气未知' }}
              </div>
              <p v-if="city" class="text-xs text-gray-400 mt-1">{{ city }}</p>
            </div>
          </div>
        </div>
      </section>

      <!-- 今日推荐 -->
      <section
          class="bg-white rounded-2xl shadow-sm border border-gray-100 p-6"
      >
        <div
            class="flex justify-between items-center mb-6"
        >
          <h2
              class="text-2xl font-bold text-gray-900 flex items-center gap-2"
          >
            <FireIcon class="w-7 h-7 text-red-500" />
            今日推荐
          </h2>
          <button
              @click="handleRecommendRefresh"
              :disabled="recommendRefreshing"
              class="text-gray-400 hover:text-gray-600 transition-colors"
          >
            <ArrowPathIcon class="w-5 h-5" />
          </button>
        </div>

        <div
            class="grid grid-cols-2 md:grid-cols-4 gap-6"
        >
          <div
              v-for="item in recommendList"
              :key="item.contentId || item.id"
              class="group cursor-pointer transform transition-transform duration-200 hover:scale-105"
              @click="goToContent(item)"
          >
            <div class="relative aspect-video rounded-lg overflow-hidden mb-3">
              <img
                  :src="item.cover || item.coverUrl"
                  class="w-full h-full object-cover"
              />
              <div
                  class="absolute top-2 left-2 bg-black/60 backdrop-blur-sm text-white text-[10px] px-2 py-0.5 rounded"
              >
                {{ formatContentType(item) }}
              </div>
            </div>
            <h3
                class="text-sm font-bold text-gray-800 truncate"
            >
              {{ item.title }}
            </h3>
          </div>
        </div>
      </section>

      <!-- 最新更新 / 热门动画 -->
      <section
          v-for="section in sectionConfigs"
          :key="section.title"
          class="bg-white rounded-2xl shadow-sm border border-gray-100 p-6"
      >
        <div
            class="flex justify-between items-center mb-6"
        >
          <h2
              class="text-2xl font-bold text-gray-900 flex items-center gap-2"
          >
            <component
                :is="section.icon"
                :class="['w-7 h-7', section.color]"
            />
            {{ section.title }}
          </h2>
          <button
              @click="goMore(section.link)"
              class="more-btn"
          >
            <span class="more-btn-icon">▷</span>
            <span>更多</span>
          </button>
        </div>

        <div
            class="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-6 gap-4"
        >
          <div
              v-for="item in section.list.slice(0, 6)"
              :key="item.contentId || item.id"
              class="group cursor-pointer transform transition-transform duration-200 hover:scale-105"
              @click="goToContent(item)"
          >
            <div class="aspect-video rounded-lg overflow-hidden mb-2 shadow-inner">
              <img
                  :src="item.cover || item.coverUrl"
                  class="w-full h-full object-cover"
              />
            </div>
            <p class="text-xs text-gray-500 mb-1">
              {{ formatContentType(item) }}
            </p>
            <h3
                class="text-sm font-bold text-gray-800 truncate"
            >
              {{ item.title }}
            </h3>
            <p v-if="section.link === '/latest' && item.updateLabel" class="text-xs text-blue-600 mt-0.5 truncate">
              {{ item.updateLabel }}
            </p>
          </div>

        </div>
      </section>

      <!-- 漫画 + 小说 -->
      <section
          class="grid grid-cols-1 md:grid-cols-2 gap-6"
      >
        <!-- 漫画 -->
        <div
            class="bg-white rounded-2xl shadow-sm border border-gray-100 p-6"
        >
          <div
              class="flex justify-between items-center mb-6"
          >
            <h2
                class="text-xl font-bold text-gray-900 flex items-center gap-2"
            >
              <BookOpenIcon class="w-6 h-6 text-indigo-500" />
              热门漫画
            </h2>
            <button @click="goToComics" class="more-btn">
              <span class="more-btn-icon">▷</span>
              <span>更多</span>
            </button>
          </div>
          <div class="grid grid-cols-4 gap-4">
            <div
                v-for="item in comicsList.slice(0, 4)"
                :key="item.contentId || item.id"
                class="group cursor-pointer transform transition-transform duration-200 hover:scale-105"
                @click="goToContent(item)"
            >
              <div class="aspect-[3/4] rounded-lg overflow-hidden mb-2">
                <img
                    :src="item.cover || item.coverUrl"
                    class="w-full h-full object-cover"
                />
              </div>
              <h3
                  class="text-xs font-bold text-center text-gray-800 truncate"
              >
                {{ item.title }}
              </h3>
            </div>
          </div>
        </div>

        <!-- 小说 -->
        <div
            class="bg-white rounded-2xl shadow-sm border border-gray-100 p-6"
        >
          <div
              class="flex justify-between items-center mb-6"
          >
            <h2
                class="text-xl font-bold text-gray-900 flex items-center gap-2"
            >
              <BookOpenIcon class="w-6 h-6 text-green-500" />
              热门小说
            </h2>
            <button @click="goToNovels" class="more-btn">
              <span class="more-btn-icon">▷</span>
              <span>更多</span>
            </button>
          </div>
          <div class="grid grid-cols-4 gap-4">
            <div
                v-for="item in novelsList.slice(0, 4)"
                :key="item.contentId || item.id"
                class="group cursor-pointer transform transition-transform duration-200 hover:scale-105"
                @click="goToContent(item)"
            >
              <div class="aspect-[3/4] rounded-lg overflow-hidden mb-2">
                <img
                    :src="item.cover || item.coverUrl"
                    class="w-full h-full object-cover"
                />
              </div>
              <h3
                  class="text-xs font-bold text-center text-gray-800 truncate"
              >
                {{ item.title }}
              </h3>
            </div>
          </div>
        </div>
      </section>

      <!-- 游戏中心 + 资讯 + 排行 -->
      <section class="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <!-- 游戏中心 -->
        <div
            class="lg:col-span-2 bg-white rounded-2xl shadow-sm border border-gray-100 p-6"
        >
          <div
              class="flex flex-wrap items-center gap-4 mb-6"
          >
            <h2
                class="text-xl font-bold text-gray-900 flex items-center gap-2 mr-4"
            >
              <RocketLaunchIcon class="w-6 h-6 text-blue-600" />
              游戏中心
            </h2>
            <button
                @click="goToGames"
                class="more-btn ml-auto"
            >
              <span class="more-btn-icon">▷</span>
              <span>更多</span>
            </button>
          </div>

          <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div
                v-for="game in showGames.slice(0, 6)"
                :key="game.contentId || game.id"
                class="flex gap-4 p-3 rounded-xl hover:bg-gray-50 transition-colors cursor-pointer border border-transparent hover:border-gray-200"
                @click="goToContent(game)"
            >
              <img
                  :src="game.cover || game.coverUrl"
                  class="w-16 h-20 object-cover rounded-lg shadow-sm flex-shrink-0"
              />
              <div
                  class="flex flex-col justify-center min-w-0"
              >
                <h3
                    class="font-bold text-gray-900 truncate"
                >
                  {{ game.title }}
                </h3>
                <p
                    class="text-xs text-gray-500 mt-1 line-clamp-2"
                >
                  {{ game.descrBrief || '暂无简介' }}
                </p>
                <span
                    class="text-xs text-blue-500 bg-blue-50 px-2 py-0.5 rounded w-fit mt-1"
                >
                  {{ game.type }}
                </span>
              </div>
            </div>
          </div>
        </div>

        <!-- 右侧资讯 + 排行 -->
        <div class="lg:col-span-1 space-y-6">
          <!-- 最新资讯 -->
          <div
              class="bg-white rounded-2xl shadow-sm border border-gray-100 p-6"
          >
            <div
                class="flex justify-between items-center mb-4"
            >
              <h3 class="font-bold text-gray-900">
                最新资讯
              </h3>
              <button @click="goToNews" class="more-btn">
                <span class="more-btn-icon">▷</span>
                <span>更多</span>
              </button>
            </div>
            <ul class="space-y-3">
              <li
                  v-for="news in gameNews.slice(0, 5)"
                  :key="news.id ?? news.contentId"
                  class="flex justify-between items-center text-sm group cursor-pointer"
                  @click="goToNewsDetail(news)"
              >
                <span
                    class="text-gray-600 truncate group-hover:text-blue-600 flex-1 mr-4"
                >
                  · {{ news.title }}
                </span>
                <span
                    class="text-xs text-gray-400 whitespace-nowrap"
                >
                  {{ formatNewsDate(news) }}
                </span>
              </li>
            </ul>
          </div>

          <!-- 热门排行 -->
          <div
              class="bg-gradient-to-br from-yellow-50 to-orange-50 rounded-2xl shadow-sm border border-orange-100 p-6"
          >
            <div class="flex items-center justify-between mb-4">
              <h2
                  class="text-xl font-bold text-gray-900 flex items-center gap-2"
              >
                <TrophyIcon class="w-6 h-6 text-yellow-500" />
                热门排行
              </h2>
              <button @click="goRankingPage" class="more-btn RankingPage-btn">
                <span class="more-btn-icon">▷</span>
                <span>更多</span>
              </button>
            </div>
            <ul class="space-y-3">
              <li
                  v-for="(item, index) in rankingList.slice(0, 3)"
                  :key="item.contentId || item.id"
                  class="flex items-center gap-3 cursor-pointer"
                  @click="goToContent(item)"
              >
                <span
                    :class="[
                    'w-6 h-6 flex items-center justify-center rounded-full text-xs font-bold',
                    index < 3
                      ? 'bg-yellow-400 text-white'
                      : 'bg-gray-200 text-gray-600',
                  ]"
                >
                  {{ index + 1 }}
                </span>
                <span
                    class="font-medium text-gray-700 truncate"
                >
                  {{ item.title }}
                </span>
              </li>
            </ul>
          </div>
        </div>
      </section>
    </main>

    <!-- 返回顶部 -->
    <button
        v-show="showBackToTop"
        @click="scrollToTop"
        class="fixed bottom-10 right-10 z-50 flex items-center justify-center w-10 h-10 bg-white hover:bg-gray-50 border border-gray-200 rounded-xl shadow-md transition-all duration-200 hover:-translate-y-0.5"
    >
      <ArrowUpIcon class="w-5 h-5 text-gray-600" />
    </button>
  </div>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { storeToRefs } from 'pinia'
import { useHomeStore } from '@/stores/home'
import { useWeather } from '@/js/useWeather'
import { ElMessage } from 'element-plus'

// Heroicons
import {
  PlayCircleIcon,
  SparklesIcon,
  FireIcon,
  BookOpenIcon,
  MusicalNoteIcon,
  TrophyIcon,
  CalendarDaysIcon,
  SunIcon,
  CloudIcon,
  BoltIcon,
  RocketLaunchIcon,
  ArrowPathIcon,
  ArrowUpIcon,
} from '@heroicons/vue/24/solid'

const router = useRouter()
const homeStore = useHomeStore()
const {
  temperature,
  weatherText,
  weatherIcon,
  city,
  loading: weatherLoading,
  error: weatherError
} = useWeather()

// 响应式状态
const {
  carouselItems,
  todayAlbum,
  todayAlbums,
  recommendList,
  latestList,
  animeList,
  comicsList,
  novelsList,
  gameNews,
  gameCenterEntryRoute,
  rankingList,
  fortune,
  date,
  showGames,
  loading,
  recommendRefreshing,
  error,
  loaded,
} = storeToRefs(homeStore)

// actions
const { drawFortune, loadHomeData, refreshHomeData, nextTodayAlbum, refreshRecommendSection } = homeStore
const weatherIconComponent = computed(() => {
  const iconMap = {
    sun: SunIcon,
    cloud: CloudIcon,
    rain: CloudIcon,
    snow: CloudIcon,
    thunder: BoltIcon
  }
  return iconMap[weatherIcon.value] || SunIcon
})
const displayTemperature = computed(() => (
  typeof temperature.value === 'number' ? temperature.value : '--'
))

onMounted(async () => {
  await loadHomeData(true)
  window.addEventListener('scroll', handleScroll, { passive: true })
})

watch(error, (newError) => {
  if (newError) {
    setTimeout(() => {
      if (error.value) {
        refreshHomeData()
      }
    }, 5000)
  }
})

// 「最新更新 / 热门动画」配置抽离
const sectionConfigs = computed(() => [
  {
    title: '最新更新',
    icon: SparklesIcon,
    color: 'text-yellow-500',
    list: latestList.value,
    link: '/latest',
  },
  {
    title: '热门动画',
    icon: PlayCircleIcon,
    color: 'text-pink-500',
    list: animeList.value,
    link: '/anime',
  },
])

// 路由跳转封装
const goToLink = (link) => {
  if (!link) return
  if (/^https?:\/\//i.test(link)) {
    window.open(link, '_blank')
    return
  }
  router.push(link)
}
const resolveContentId = (item) => item?.contentId ?? item?.id ?? item?.content_id
const resolveAlbumId = (item) => item?.albumId ?? item?.album_id
const hasIdValue = (value) => value !== null && value !== undefined && String(value).trim() !== ''
const resolveMusicAlbumId = (item) => {
  const contentId = item?.contentId ?? item?.content_id
  if (hasIdValue(contentId)) return contentId
  if (hasIdValue(item?.id)) return item.id
  const albumId = resolveAlbumId(item)
  if (hasIdValue(albumId)) return albumId
  return null
}
const resolveContentType = (item) => item?.contentType ?? item?.content_type ?? item?.type
const resolveEpisodeId = (item) => item?.episodeId ?? item?.episode_id
const resolveChapterId = (item) => item?.chapterId ?? item?.chapter_id
const normalizeContentType = (rawType) => {
  if (rawType == null || rawType === '') return null
  const numericType = Number(rawType)
  if (!Number.isNaN(numericType)) return numericType
  if (typeof rawType !== 'string') return null
  const textType = rawType.trim().toLowerCase()
  const typeAliasMap = {
    anime: 1,
    video: 2,
    comic: 3,
    novel: 4,
    game: 5,
    music: 6,
    album: 7,
    'music-album': 7,
    musicalbum: 7,
    '音乐': 6,
    '专辑': 7,
    '音乐专辑': 7,
  }
  return typeAliasMap[textType] ?? null
}

// 首页热门排行 - 跳转到完整排行榜页面
const goRankingPage = () => {
  router.push({ path: '/ranking' })
}
const formatContentType = (item) => {
  const contentType = normalizeContentType(resolveContentType(item))
  if (contentType == null) {
    return '未知'
  }
  if (contentType === 7) {
    return '音乐专辑'
  }
  const typeMap = {
    1: '番剧',
    2: '视频',
    3: '漫画',
    4: '轻小说',
    5: '游戏',
    6: '音乐'
  }
  return typeMap[contentType] || '未知'
}
const goToContent = (item) => {
  if (!item) return
  const contentId = resolveContentId(item)
  const contentType = normalizeContentType(resolveContentType(item))
  const chapterId = resolveChapterId(item)
  const episodeId = resolveEpisodeId(item)
  switch (contentType) {
    case 1: {
      if (!contentId) return
      // 番剧：优先跳转到指定分集播放页
      if (episodeId) {
        router.push({
          name: 'Player',
          params: { id: String(contentId) },
          query: { episodeId: String(episodeId) }
        })
      } else {
        router.push(`/anime/${contentId}`)
      }
      break
    }
    case 2:
      if (!contentId) return
      // 普通视频内容仍允许首页直接跳转到播放页
      router.push(`/player/${contentId}`)
      break
    case 3: {
      if (!contentId) return
      // 漫画：有章节时直接进入阅读器
      if (chapterId) {
        router.push({
          name: 'ReaderModule',
          params: { id: String(contentId) },
          query: { chapterId: String(chapterId) }
        })
      } else {
        router.push(`/comic/${contentId}`)
      }
      break
    }
    case 4:
      if (!contentId) return
      if (chapterId) {
        router.push({ name: 'NovelReader', params: { id: String(contentId) }, query: { chapterId: String(chapterId) } })
      } else {
        router.push(`/novel/${contentId}`)
      }
      break
    case 5:
      if (!contentId) return
      router.push(`/game/${contentId}`)
      break
    case 6:
    case 7: {
      const musicAlbumId = resolveMusicAlbumId(item)
      if (musicAlbumId) {
        router.push({ name: 'musicAlbumDetail', params: { id: String(musicAlbumId) } })
      } else {
        ElMessage.warning('专辑数据缺失，暂时无法打开')
      }
      break
    }
    default:
      if (contentId) {
        router.push({ name: 'musicAlbumDetail', params: { id: String(contentId) } })
      }
  }
}
const handleCarouselClick = (item) => {
  if (!item) return
  const link = item.link || item.linkTarget || item.resolvedLink
  if (link) {
    goToLink(link)
    return
  }
  goToContent(item)
}
const goToComics = () => router.push('/comic')
const goToNovels = () => router.push('/novel')
const goToGames = () => router.push('/game/list')
const goToNews = () => router.push('/game/news')
const goToNewsDetail = (news) => {
  const newsId = news?.id ?? news?.contentId
  if (!newsId) return
  router.push(`/game/news/${newsId}`)
}
const formatNewsDate = (news) => {
  const raw = news?.publishTime || news?.date
  if (!raw) return ''
  const d = new Date(raw)
  return Number.isNaN(d.getTime()) ? '' : d.toLocaleDateString('zh-CN')
}
const goMore = (path) => router.push(path)

// 返回顶部
const showBackToTop = ref(false)

const handleScroll = () => {
  showBackToTop.value = window.scrollY > 0
}

onUnmounted(() => {
  window.removeEventListener('scroll', handleScroll)
})

const handleRecommendRefresh = async () => {
  try {
    await refreshRecommendSection()
  } catch (e) {
    ElMessage.warning('刷新推荐失败，请稍后重试')
  }
}

const scrollToTop = () => {
  window.scrollTo({ top: 0, behavior: 'smooth' })
}
</script>

<style>
/* Element Plus 轮播指示点微调 */
.el-carousel__indicators--horizontal {
  bottom: 20px;
}
.el-carousel__indicator--horizontal .el-carousel__button {
  width: 30px;
  height: 4px;
  background-color: rgba(255, 255, 255, 0.6);
  border-radius: 2px;
}
.el-carousel__indicator--horizontal.is-active .el-carousel__button {
  background-color: #fff;
}

/* 通用“更多”按钮样式：胶囊 + 悬停变灰&放大 */
.more-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
  padding: 6px 18px;
  border-radius: 9999px;
  border: 1px solid #d4d4d4; /* 接近 Tailwind 的 gray-300 */
  background-color: #ffffff;
  color: #333333;
  font-size: 14px;
  line-height: 1;
  cursor: pointer;
  transition:
      background-color 0.15s ease,
      border-color 0.15s ease,
      transform 0.15s ease,
      box-shadow 0.15s ease;
}
.more-btn:hover {
  background-color: #f3f4f6; /* 略微变灰 */
  border-color: #a1a1aa;    /* 深一点的灰色边框 */
  transform: scale(1.05);   /* 轻微放大 */
}
.more-btn-icon {
  font-size: 14px;
}
.RankingPage-btn {
  background-color: #fff9e1;
}
.RankingPage-btn:hover {
  background-color: #f6e293;
}
</style>
