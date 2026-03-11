<!-- src/components/anime/NewSeasonAnime.vue -->
<template>
  <section class="content-section anime-section">
    <div class="section-header">
      <h3 class="page-title">{{ title }}</h3>
      <button
          v-if="showMoreButton"
          type="button"
          class="more-btn"
          @click="$emit('more')"
      >
        ▷ 更多
      </button>
    </div>

    <div class="anime-list">
      <div
          class="anime-card"
          v-for="anime in list.slice(0, 8)"
          :key="anime.id"
          @click="$emit('enter', anime.id)"
      >
        <div v-if="anime.tag" class="anime-tag" :class="anime.tagClass">{{ anime.tag }}</div>
        <div
            v-if="anime.badge"
            class="anime-badge"
            :class="anime.badgeClass"
        >
          {{ anime.badge }}
        </div>
        <img :src="anime.cover" alt="cover" class="anime-cover" />
        <div class="anime-info">
          <h3 class="anime-title">{{ anime.title }}</h3>
          <p class="anime-meta">
            <span v-if="anime.episodeText">{{ anime.episodeText }}</span>
            <span v-if="anime.region" class="dot-separator">·</span>
            <span v-if="anime.region">{{ anime.region }}</span>
            <span v-if="anime.date" class="dot-separator">·</span>
            <span v-if="anime.date">{{ anime.date }}</span>
          </p>
          <div class="anime-update-row">
            <p class="anime-desc anime-update-time">
              {{ anime.weekdayLabel || "放送待定" }}{{ anime.timeOfDay ? " " + anime.timeOfDay : "" }}
            </p>
            <span
                v-if="anime.broadcastStatusLabel"
                class="status-pill"
                :class="anime.broadcastStatusClass"
            >
              {{ anime.broadcastStatusLabel }}
            </span>
          </div>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup>
/**
 * Prop 说明：
 * - title：标题，支持父组件动态传入
 * - list：番剧数据，沿用你现有的 animeList / 新番卡片数据结构
 */
defineProps({
  title: { type: String, default: "本季新番" },
  list: { type: Array, default: () => [] },
  showMoreButton: { type: Boolean, default: true }
})

defineEmits(["more", "enter"])
</script>

<style scoped>
/* 仅包含新番模块自身样式，避免影响其他模块 */
.anime-section {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
}

.page-title {
  font-size: clamp(1.4rem, 1.2rem + 0.3vw, 1.8rem);
  font-weight: 700;
  color: #1f2933;
}

.more-btn {
  border-radius: 999px;
  border: 1px solid rgba(15, 23, 42, 0.15);
  background: transparent;
  color: #1f2933;
  padding: 6px 16px;
  cursor: pointer;
  transition: background var(--transition-default), border-color var(--transition-default);
}
.more-btn:hover {
  background: rgba(15, 23, 42, 0.08);
  border-color: rgba(15, 23, 42, 0.3);
}

.anime-list {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 15px;
}
@media (max-width: 1200px) {
  .anime-list { grid-template-columns: repeat(3, 1fr); }
}
@media (max-width: 1000px) {
  .anime-list { grid-template-columns: repeat(2, 1fr); }
}

.anime-card {
  position: relative;
  border: 1px solid #eee;
  border-radius: 6px;
  overflow: hidden;
  background: #fff;
  cursor: pointer;
  transition: transform var(--transition-default), box-shadow var(--transition-default);
}
.anime-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 4px 12px rgba(0,0,0,0.1);
}

.anime-cover { width: 100%; aspect-ratio: 16 / 9; object-fit: cover; }

.anime-info { padding: 10px; font-size: 12px; }
.anime-title { font-weight: bold; display: block; }

.anime-date { font-size: 13px; color: #666; margin: 5px 0; }
.anime-desc { font-size: 14px; color: #333; }
.anime-desc.anime-update-time { font-size: 13px; color: #64748b; margin-top: 6px; }

.anime-update-row {
  margin-top: 6px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.status-pill {
  font-size: 12px;
  padding: 2px 8px;
  border-radius: 999px;
  color: #fff;
  white-space: nowrap;
}

.status-upcoming {
  background: #2563eb;
}

.status-airing {
  background: #059669;
}

.status-completed {
  background: #6b7280;
}

.anime-tag,
.anime-badge {
  position: absolute;
  top: 8px;
  padding: 2px 6px;
  font-size: 12px;
  color: #fff;
  border-radius: 4px;
}

.anime-tag { left: 8px; }

.anime-badge {
  right: 8px;
  background: rgba(15, 23, 42, 0.85);
}
.tag-new { background: #e74c3c; }
.tag-continue { background: #3498db; }
</style>
