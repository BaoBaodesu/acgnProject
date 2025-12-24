<template>
  <div
    class="flex gap-4 bg-white border border-gray-200 rounded-xl p-4 hover:border-blue-500 hover:shadow transition-colors"
    :class="[
      highlight ? 'shadow-lg shadow-blue-900/30' : '',
      compact ? 'items-center' : 'items-start',
    ]"
  >
    <div class="w-40 h-24 flex-shrink-0 overflow-hidden rounded-lg bg-gray-100">
      <img
        v-if="item?.coverUrl"
        :src="item.coverUrl"
        alt="thumb"
        class="w-full h-full object-cover"
      />
    </div>
    <div class="flex-1 flex flex-col gap-2">
      <div class="text-base font-semibold text-gray-900 line-clamp-2">{{ item?.title }}</div>
      <div class="text-xs text-gray-600 flex flex-wrap items-center gap-3">
        <span>类型: {{ formatType(item?.contentType) }}</span>
        <span v-if="item?.viewCount">播放 {{ item.viewCount }}</span>
        <span v-if="item?.createTime">发布于 {{ (item.createTime as string)?.slice(0, 10) }}</span>
        <span v-if="item?.score">相关度 {{ formatScore(item.score) }}</span>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
const props = defineProps<{
  item: any;
  compact?: boolean;
  highlight?: boolean;
}>();

const formatType = (type?: number) => {
  const map: Record<number, string> = {
    1: "番剧",
    2: "视频",
    3: "漫画",
    4: "轻小说",
    5: "游戏",
    6: "音乐",
  };
  if (!type) return "未知";
  return map[type] || `类型 ${type}`;
};

const formatScore = (score: any) => {
  if (score == null) return "";
  const num = Number(score);
  if (Number.isNaN(num)) return score;
  return num.toFixed(2);
};
</script>
