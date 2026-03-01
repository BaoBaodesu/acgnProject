<template>
  <component
    :is="to ? 'RouterLink' : 'div'"
    :to="to || undefined"
    class="flex items-center gap-3 bg-white border border-gray-200 rounded-lg px-3 py-2 shadow-sm transition-colors"
    :class="to ? 'hover:border-blue-500 hover:shadow' : ''"
  >
    <img :src="resolvedAvatar" class="w-10 h-10 rounded-full object-cover bg-gray-100" />
    <div class="flex flex-col text-sm min-w-0">
      <span class="font-semibold text-gray-900 truncate">{{ item?.nickname || item?.username }}</span>
      <span v-if="isMusicArtist" class="text-gray-600 truncate">音乐艺人</span>
      <span v-else class="text-gray-600">UID: {{ item?.uid }}</span>
      <span v-if="item?.intro" class="text-xs text-gray-500 truncate">{{ item.intro }}</span>
    </div>
  </component>
</template>

<script setup lang="ts">
import { computed } from "vue";
import { toAbsoluteUrl } from "@/api/animeApi.js";

const props = defineProps<{
  item: any;
}>();

const isMusicArtist = computed(() => props.item?.userType === "music-artist" && props.item?.artistId != null);

const to = computed(() => {
  if (isMusicArtist.value) {
    return { name: "artist-detail", params: { id: String(props.item.artistId) } };
  }
  if (props.item?.uid == null) return "";
  return { name: "UserProfile", params: { uid: String(props.item.uid) } };
});

const resolvedAvatar = computed(() => toAbsoluteUrl(props.item?.avatar) || "/avatar/default.png");
</script>
