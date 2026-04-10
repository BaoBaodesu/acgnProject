<template>
  <component
    :is="detailPath ? RouterLink : 'div'"
    :to="detailPath || undefined"
    class="flex gap-4 bg-white border border-gray-200 rounded-xl p-4 transition-colors"
    :class="[
      highlight ? 'shadow-lg shadow-blue-900/30' : '',
      compact ? 'items-center' : 'items-start',
      detailPath ? 'hover:border-blue-500 hover:shadow' : '',
    ]"
  >
    <div class="w-40 h-24 flex-shrink-0 overflow-hidden rounded-lg bg-gray-100">
      <img
        v-if="resolvedCover"
        :src="resolvedCover"
        alt="thumb"
        class="w-full h-full object-cover"
      />
    </div>
    <div class="flex-1 flex flex-col gap-2">
      <div class="text-base font-semibold text-gray-900 line-clamp-2">{{ item?.title }}</div>
      <div v-if="item?.subTitle" class="text-sm text-gray-600 line-clamp-1">{{ item.subTitle }}</div>
      <div class="text-xs text-gray-600 flex flex-wrap items-center gap-3">
        <span>类型: {{ formatType(item?.contentType) }}</span>
        <span v-if="item?.viewCount !== null && item?.viewCount !== undefined">播放 {{ item.viewCount }}</span>
        <span v-if="item?.createTime">发布于 {{ (item.createTime as string)?.slice(0, 10) }}</span>
        <span v-if="item?.score !== null && item?.score !== undefined">相关度分 {{ formatScore(item.score) }}</span>
      </div>
    </div>
  </component>
</template>

<script setup lang="ts">
import { computed } from "vue";
import { RouterLink } from "vue-router";
import { toAbsoluteUrl } from "@/api/animeApi.js";

const props = defineProps<{
  item: any;
  compact?: boolean;
  highlight?: boolean;
}>();

const detailPath = computed(() => {
  const id = props.item?.id ?? props.item?.contentId;
  if (!id) return "";
  const rawType = props.item?.contentType;
  const type = Number(rawType);
  const typeKey = typeof rawType === "string" ? rawType.toLowerCase() : "";

  if (type === 6 || typeKey === "music") {
    const albumContentId =
      props.item?.albumRouteId ??
      props.item?.albumContentId ??
      props.item?.album_content_id ??
      props.item?.albumContent ??
      props.item?.albumId ??
      props.item?.album_id ??
      id;
    if (!albumContentId) return "";
    return { name: "musicAlbumDetail", params: { id: String(albumContentId) } };
  }

  // 专辑内容（content_type = 7）直接按专辑内容 ID 跳转
  if (type === 7 || typeKey === "album") {
    return { name: "musicAlbumDetail", params: { id: String(id) } };
  }

  const map: Record<number, { name: string; params: { id: string } }> = {
    1: { name: "AnimeDetail", params: { id: String(id) } },
    2: { name: "Player", params: { id: String(id) } },
    3: { name: "ComicDetail", params: { id: String(id) } },
    4: { name: "NovelDetail", params: { id: String(id) } },
    5: { name: "GameDetail", params: { id: String(id) } },
  };
  if (map[type]) {
    return map[type];
  }

  const mapByKey: Record<string, { name: string; params: { id: string } }> = {
    anime: { name: "AnimeDetail", params: { id: String(id) } },
    comic: { name: "ComicDetail", params: { id: String(id) } },
    novel: { name: "NovelDetail", params: { id: String(id) } },
    game: { name: "GameDetail", params: { id: String(id) } },
  };
  return mapByKey[typeKey] || "";
});

const resolvedCover = computed(() => {
  const cover = props.item?.coverUrl || props.item?.cover || props.item?.image || props.item?.pic;
  return toAbsoluteUrl(cover);
});

const formatType = (type?: number | string) => {
  const map: Record<number, string> = {
    1: "番剧",
    2: "视频",
    3: "漫画",
    4: "轻小说",
    5: "游戏",
    6: "音乐",
  };
  const num = Number(type);
  if (num) {
    return map[num] || `类型 ${type}`;
  }
  const key = typeof type === "string" ? type.toLowerCase() : "";
  const keyMap: Record<string, string> = {
    anime: "番剧",
    comic: "漫画",
    novel: "轻小说",
    game: "游戏",
    music: "音乐",
  };
  return keyMap[key] || "未知";
};

const formatScore = (score: any) => {
  if (score == null) return "";
  const num = Number(score);
  if (Number.isNaN(num)) return score;
  return num.toFixed(2);
};
</script>
