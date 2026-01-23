<template>
  <div class="eps">
    <div class="head">
      <h3>选集</h3>
      <div class="filters">
        <button v-for="s in segs" :key="s" :class="{active:seg===s}" @click="seg=s">{{ s }}</button>
      </div>
    </div>
    <div class="grid">
      <router-link
          v-for="ep in view"
          :key="ep.id ?? ep.epNo"
          class="ep"
          :to="buildLink(ep)"
      >
        <div class="num">#{{ ep.epNo }}</div>
        <div class="title">{{ ep.title }}</div>
        <div class="meta">{{ formatDuration(ep.duration) }}</div>
        <div class="mt-2 flex items-center justify-between text-xs text-slate-600">
          <span>第 {{ ep.epNo }} 话</span>
          <button
            class="inline-flex items-center gap-1 rounded-full border px-2 py-0.5 text-xs hover:bg-slate-100 disabled:opacity-60"
            @click.stop="onToggleEpisodeFavorite(ep)"
            :disabled="episodeLoading"
          >
            <component
              :is="ep.favorited ? BookmarkSolid : BookmarkOutline"
              class="h-4 w-4"
            />
            <span>{{ ep.favorited ? '已收藏' : '收藏本集' }}</span>
          </button>
        </div>
      </router-link>
    </div>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { toggleEpisodeFavorite } from '@/api/animeInteraction'
import { BookmarkIcon as BookmarkSolid } from '@heroicons/vue/24/solid'
import { BookmarkIcon as BookmarkOutline } from '@heroicons/vue/24/outline'
import { toIdString } from '@/js/id'
const props = defineProps({
  episodes: { type:Array, default:()=>[] },
  contentId: { type:[String, Number], default:null }
});
const segs = ['1-12','13-24','全部'];
const seg = ref('全部');
const episodeLoading = ref(false)
const view = computed(() => {
  if (seg.value==='全部') return props.episodes;
  const [a,b] = seg.value.split('-').map(Number);
  return props.episodes.filter(e => e.epNo>=a && e.epNo<=b);
});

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

@media (max-width: 1024px) { .grid { grid-template-columns: repeat(3, 1fr); } }
@media (max-width: 600px)  { .grid { grid-template-columns: repeat(2, 1fr); } }

</style>
