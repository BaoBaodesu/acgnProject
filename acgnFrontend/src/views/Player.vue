<template>
  <div class="page" v-if="ep">
    <div class="video-wrap module-box">
      <!-- 原生 video 占位；可替换 video.js + hls.js -->
      <video ref="videoRef" controls :src="currentSource?.url" @timeupdate="onTime" @ended="onEnded"></video>
      <div class="toolbar">
        <label>清晰度：
          <select v-model="quality" @change="onQualityChange">
            <option v-for="s in ep.sources" :key="s.quality" :value="s.quality">{{ s.quality }}</option>
          </select>
        </label>
        <label>字幕：
          <select v-model="subtitle">
            <option value="">关闭</option>
            <option v-for="s in ep.subtitles" :key="s.lang" :value="s.url">{{ s.lang }}</option>
          </select>
        </label>
        <router-link class="back" :to="`/anime/${animeId}`">返回详情</router-link>
      </div>
    </div>

    <div class="ep-meta module-box">
      <h2>{{ ep.title }}</h2>
      <div class="sub">第 {{ ep.epNo }} 话 · {{ Math.round(ep.duration/60) }} 分钟</div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue';
import { useRoute } from 'vue-router';
import { getAnimeEpisodes, reportPlayProgress } from '@/js/animeApi';

const route = useRoute();
const epId = Number(route.params.id);
const animeId = Math.floor(epId / 1000); // 与 mock 规则保持一致

const ep = ref(null);
const quality = ref('1080P');
const subtitle = ref('');
const videoRef = ref();

const currentSource = computed(() => ep.value?.sources.find(s => s.quality === quality.value));

function onQualityChange(){
  const v = videoRef.value;
  if (!v) return;
  const cur = v.currentTime;
  v.src = currentSource.value?.url || '';
  v.addEventListener('loadedmetadata', () => { v.currentTime = cur; v.play().catch(()=>{}); }, { once:true });
}

let tick = 0;
async function onTime(e){
  tick++;
  if (tick % 30 === 0){
    await reportPlayProgress(epId, e.target.currentTime | 0);
  }
}
async function onEnded(){ await reportPlayProgress(epId, 0); }

onMounted(async () => {
  const all = await getAnimeEpisodes(animeId);
  ep.value = all.find(x => x.id === epId) || all[0];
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
