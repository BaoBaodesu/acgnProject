<template>
  <div class="eps">
    <div class="head">
      <h3>选集</h3>
      <div class="filters">
        <button v-for="s in segs" :key="s" :class="{active:seg===s}" @click="seg=s">{{ s }}</button>
      </div>
    </div>
    <div class="grid">
      <component
          :is="hasMedia(ep) ? 'router-link' : 'div'"
          v-for="ep in view"
          :key="ep.id ?? ep.epNo"
          class="ep"
          :class="{ 'is-coming': !hasMedia(ep) }"
          :to="hasMedia(ep) ? buildLink(ep) : undefined"
      >
        <div class="num">#{{ ep.epNo }}</div>
        <div class="title">{{ ep.title || '未命名分集' }}</div>
        <div class="meta" v-if="hasMedia(ep)">{{ formatDuration(ep.duration) }}</div>
        <div class="meta coming" v-else>敬请期待</div>
      </component>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { toggleEpisodeFavorite } from '@/api/animeInteraction'
import { BookmarkIcon as BookmarkSolid } from '@heroicons/vue/24/solid'
import { BookmarkIcon as BookmarkOutline } from '@heroicons/vue/24/outline'
import { toIdString } from '@/js/id'
const props = defineProps({
  episodes: { type:Array, default:()=>[] },
  contentId: { type:[String, Number], default:null }
});
const seg = ref('1-12');
const episodeLoading = ref(false)
const maxEpisodeNo = computed(() => {
  return props.episodes.reduce((max, ep) => Math.max(max, ep?.epNo || 0), 0)
})
const segs = computed(() => {
  const max = maxEpisodeNo.value
  if (max === 0) return ['1-12']

  const segments = []
  const totalSegments = Math.ceil(max / 12)

  for (let i = 0; i < totalSegments; i++) {
    const start = i * 12 + 1
    const end = (i + 1) * 12
    segments.push(`${start}-${end}`)
  }

  return segments.length > 0 ? segments : ['1-12']
})
const view = computed(() => {
  if (!seg.value) return []

  const [start, end] = seg.value.split('-').map(Number)
  const result = []

  // 只显示到实际最大集数（避免过度补全）
  const actualEnd = Math.min(end, maxEpisodeNo.value)

  for (let epNo = start; epNo <= actualEnd; epNo++) {
    const existing = props.episodes.find(e => e.epNo === epNo)

    if (existing) {
      result.push(existing)
    } else {
      // 创建占位对象：无媒资时显示"敬请期待"
      result.push({
        epNo,
        title: `第 ${epNo} 集`,
        sources: [], // 空数组触发"敬请期待"
        placeholder: true // 标记为占位
      })
    }
  }

  return result
})
watch(segs, (list) => {
  if (!list.includes(seg.value)) {
    seg.value = list[0]
  }
}, { immediate: true })

const hasMedia = (ep) => Array.isArray(ep?.sources) && ep.sources.length > 0

const buildLink = (ep) => {
  const episodeId = ep?.id ? toIdString(ep.id) : '';
  const hasContent = props.contentId !== null && props.contentId !== undefined;
  const targetId = hasContent ? toIdString(props.contentId) : (episodeId || toIdString(props.contentId || ''));
  const query = hasContent && episodeId ? { episodeId } : {};
  return { name: 'Player', params: { id: targetId }, query };
};

const formatDuration = (duration) => {
  const value = Number(duration);
  const minutes = Number.isFinite(value) ? Math.max(Math.round(value / 60), 1) : null;
  return minutes ? `${minutes} 分钟` : '时长未知';
};

const onToggleEpisodeFavorite = async (ep) => {
  if (!props.contentId || episodeLoading.value) return
  episodeLoading.value = true
  try {
    const res = await toggleEpisodeFavorite(
      toIdString(props.contentId),
      toIdString(ep.id),
      ep.epNo
    )
    if (res.code === 200) {
      ep.favorited = res.data
    }
  } finally {
    episodeLoading.value = false
  }
}
</script>

<style scoped>
/* 头部与筛选 */
.head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: 10px 0;
}
h3 { margin: 0; }
.filters{
  display: flex;
  gap: 10px;
}
.filters button {
  left: 10%;
  padding: 4px 10px;
  border: 1px solid #ccc;
  border-radius: 6px;
  background: #fff;
  cursor: pointer;
  transition: all 0.2s ease;
}
.filters button:hover{
  transform: scale(1.05);
}
.filters .active {
  background: #ffcc00;
  border-color: #ffcc00;
}

/* 网格 */
.grid {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 10px;
  margin: 5px auto;
}

.ep {
  background: #fff;
  border: 1px solid #eee;
  border-radius: 12px;
  padding: 8px;
  color: #333;
  text-decoration: none;
  transition: all 0.2s ease;
}
.ep:hover{
  transform: scale(1.05);
}
.ep.is-coming {
  border-style: dashed;
  background: #f8fafc;
  cursor: default;
}
.ep.is-coming:hover {
  transform: none;
}
.num { font-weight: 700; color: #e9a100; }
.title {
  margin-top: 4px;
  color: #222;
  display: -webkit-box;
  -webkit-line-clamp: 1;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.meta { font-size: 12px; color: #888; margin-top: 4px; }
.meta.coming { color: #94a3b8; }

@media (max-width: 1024px) { .grid { grid-template-columns: repeat(3, 1fr); } }
@media (max-width: 600px)  { .grid { grid-template-columns: repeat(2, 1fr); } }

</style>
