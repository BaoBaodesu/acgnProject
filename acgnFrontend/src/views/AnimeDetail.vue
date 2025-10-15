<template>
  <div class="page" v-if="detail">
    <div class="top module-box">
      <img class="cover" :src="detail.cover" :alt="detail.title" />
      <div class="info">
        <h1>{{ detail.title }}</h1>
        <div class="sub">{{ detail.originalTitle }} · {{ detail.seasonYear }} {{ detail.seasonQuarter }} · {{ detail.region }}</div>

        <div class="chips">
          <span class="chip" v-for="t in detail.tags" :key="t">{{ t }}</span>
          <span class="chip type">{{ detail.status }}</span>
          <span class="chip score">评分 {{ detail.score }}</span>
        </div>

        <div class="ops">
          <button class="btn primary" @click="goPlay">从第 1 话开始播放</button>
        </div>

        <div class="sum">
          <p :class="{clip: clipSummary}">{{ detail.summary }}</p>
          <button class="link" @click="clipSummary = !clipSummary">{{ clipSummary? '展开' : '收起' }}</button>
        </div>
      </div>
    </div>

    <div class="module-box" v-if="episodes.length">
      <EpisodeList :episodes="episodes" />
    </div>

    <div class="module-box" v-if="detail.staff?.length">
      <h3 class="module-title">制作/主创</h3>
      <ul class="staff">
        <li v-for="s in detail.staff" :key="s.role+s.name">{{ s.role }}：{{ s.name }}</li>
      </ul>
    </div>

    <div class="module-box" v-if="related.length">
      <h3 class="module-title">相关作品</h3>
      <div class="grid">
        <AnimeCard v-for="a in related" :key="a.id"
                   :cover="a.cover" :title="a.title" :date="`${a.seasonYear} ${a.seasonQuarter}`"
                   :desc="a.desc" :tag="a.tag" :score="a.score"
                   @click="enter(a.id)"/>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { getAnimeDetail, getAnimeEpisodes, getRelatedAnimes } from '@/js/animeApi';
import EpisodeList from '@/components/anime/EpisodeList.vue';
import AnimeCard from '@/components/anime/AnimeCard.vue';

const route = useRoute(); const router = useRouter();
const id = Number(route.params.id);
const detail = ref(null); const episodes = ref([]); const related = ref([]);
const clipSummary = ref(true);

const firstEpId = computed(() => episodes.value.length ? episodes.value[0].id : null);
function goPlay(){ if(firstEpId.value) router.push(`/player/${firstEpId.value}`); }
function enter(animeId){ router.push(`/anime/${animeId}`); }

onMounted(async () => {
  detail.value = await getAnimeDetail(id);
  episodes.value = await getAnimeEpisodes(id);
  related.value = await getRelatedAnimes(id);
});
</script>

<style scoped>
/* 页面与模块 */
.page { max-width: 1200px; margin: 0 auto; padding: 16px; }
.module-box {
  margin-top: 10px;
  background: #fff;
  padding: 12px;
  border-radius: 8px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, .06);
}

/* 顶部信息 */
.top { display: flex; gap: 16px; }
.cover {
  width: 260px;
  height: 160px;
  object-fit: cover;
  border-radius: 6px;
  border: 1px solid #eee;
}
.info { flex: 1; }
h1 { margin: .1em 0; }
.sub { color: #666; }

/* 芯片 */
.chips { display: flex; gap: 8px; flex-wrap: wrap; margin: 8px 0; }
.chip {
  background: #fff;
  border: 1px solid #ddd;
  border-radius: 999px;
  padding: 4px 10px;
  font-size: 12px;
}
.chip.type { background: #e6f0ff; border-color: #99b9ff; color: #2b4ca1; }
.chip.score { background: #ffcc00; border-color: #ffcc00; color: #222; }

/* 操作与简介 */
.ops { margin: 8px 0; }
.btn.primary {
  background: #2ee59d;
  color: #111;
  border: none;
  border-radius: 10px;
  padding: 8px 14px;
  font-weight: 700;
  cursor: pointer;
}
.sum p { color: #444; line-height: 1.7; margin-top: 6px; }
.clip {
  display: -webkit-box;
  -webkit-line-clamp: 4;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.link {
  background: #fff;
  border: 1px solid #ddd;
  border-radius: 6px;
  padding: 2px 10px;
  cursor: pointer;
  margin-top: 6px;
}

/* 相关列表 */
.module-title { margin: 4px 0 10px; }
.staff { color: #333; line-height: 1.8; padding-left: 18px; }
.grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 15px;
}

@media (max-width: 1024px) {
  .top { flex-direction: column; }
  .grid { grid-template-columns: repeat(2, 1fr); }
}

</style>

