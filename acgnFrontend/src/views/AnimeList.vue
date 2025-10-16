<template>
  <div class="page">
    <div class="section-header">
      <h2 class="page-title">所有番剧</h2>
      <div class="right">
        <input v-model.trim="kw" class="search" placeholder="搜索番剧/原名" @keyup.enter="applyFilters" />
        <select v-model="order" @change="applyFilters">
          <option value="trending">热度</option>
          <option value="score">评分</option>
        </select>
        <button class="more-btn" type="button" @click="applyFilters">筛选</button>
      </div>
    </div>

    <div class="tags">
      <button
          v-for="t in allTags"
          :key="t"
          type="button"
          :class="{on: tag===t}"
          @click="toggleTag(t)">
        {{ t }}
      </button>
    </div>

    <div class="grid">
      <AnimeCard v-for="a in list" :key="a.id"
                 :cover="a.cover" :title="a.title" :date="a.date" :region="a.region"
                 :desc="a.desc" :tag="a.tag" :score="a.score"
                 @click="goDetail(a.id)"/>
    </div>

    <div class="pager" v-if="total>pageSize">
      <button :disabled="page<=1" @click="reload(page-1)">上一页</button>
      <span>{{ page }} / {{ Math.ceil(total/pageSize) }}</span>
      <button :disabled="page>=Math.ceil(total/pageSize)" @click="reload(page+1)">下一页</button>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue';
import { useRouter } from 'vue-router';
import AnimeCard from '@/components/anime/AnimeCard.vue';
import { getAnimeList } from '@/js/animeApi';

const router = useRouter();
const list = ref([]); const total = ref(0);
const page = ref(1); const pageSize = ref(12);

const kw = ref(''); const order = ref('trending'); const tag = ref('');
const allTags = ['冒险','校园','奇幻','恋爱','战斗','治愈','搞笑','日常'];

async function reload(p=1){
  page.value = p;
  const { items, total:tt } = await getAnimeList({ page:page.value, pageSize:pageSize.value, kw:kw.value, order:order.value, tag:tag.value });
  list.value = items.map(x => ({
    ...x,
    date: `${x.seasonYear} ${x.seasonQuarter}`,
    tag: Array.isArray(x.tags) ? x.tags[0] ?? '' : (x.tag ?? '')
  }));
  total.value = tt;
}
function goDetail(id){ router.push(`/anime/${id}`); }

function applyFilters(){
  reload(1);
}

function toggleTag(t){
  tag.value = tag.value === t ? '' : t;
  reload(1);
}

onMounted(() => reload(1));
</script>

<style scoped>
/* 页面与工具条 */
.page { max-width: 1200px; margin: 0 auto; padding: 16px; }
.section-header { display: flex; justify-content: space-between; align-items: center; }
.page-title { font-size: 22px; font-weight: 700; }
.right { display: flex; gap: 8px; align-items: center; }
.search {
  background: #fff;
  border: 1px solid #ccc;
  border-radius: 6px;
  padding: 6px 10px;
}
select {
  background: #fff;
  border: 1px solid #ccc;
  border-radius: 6px;
  padding: 6px 10px;
}
.more-btn {
  background: #fff;
  border: 1px solid #ccc;
  border-radius: 999px;
  padding: 6px 14px;
}

/* 标签筛选 */
.tags { display: flex; gap: 8px; flex-wrap: wrap; margin: 12px 0; }
.tags button {
  padding: 6px 12px;
  border: 1px solid #ccc;
  border-radius: 999px;
  background: #fff;
  cursor: pointer;
}
.tags .on { background: #ffcc00; border-color: #ffcc00; }

/* 网格 */
.grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 15px;
}
@media (max-width: 1000px) { .grid { grid-template-columns: repeat(3, 1fr); } }
@media (max-width: 820px)  { .grid { grid-template-columns: repeat(2, 1fr); } }

/* 翻页 */
.pager {
  display: flex;
  gap: 10px;
  align-items: center;
  justify-content: center;
  margin: 18px 0;
}
.pager button {
  background: #fff;
  border: 1px solid #ccc;
  border-radius: 8px;
  padding: 6px 12px;
}

</style>
