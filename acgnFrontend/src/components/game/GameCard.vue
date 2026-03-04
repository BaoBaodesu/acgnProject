<template>
  <div
      :class="[
      'group relative overflow-hidden rounded-xl bg-white shadow-sm transition duration-200 hover:-translate-y-1 hover:shadow-lg dark:bg-slate-800',
      layoutClass,
    ]"
      @click="handleClick"
  >
    <div class="relative w-full" :class="imageWrapperClass">
      <img
          :src="coverSrc"
          :alt="game.title"
          class="h-full w-full object-cover transition duration-200 group-hover:scale-105"
      />

      <!-- 状态角标 -->
      <div
          v-if="showStatus && statusLabel"
          class="absolute left-2 top-2 rounded-full bg-black/70 px-2 py-1 text-xs font-medium text-white"
      >
        {{ statusLabel }}
      </div>

      <!-- 收藏按钮（Heroicons） -->
      <button
          v-if="showFavorite"
          class="absolute right-2 top-2 flex items-center justify-center rounded-full bg-white/90 p-1.5 text-rose-500 shadow hover:bg-white"
          @click.stop="toggleFavorite"
          aria-label="收藏游戏"
      >
        <HeartSolidIcon
            v-if="favoriteActive"
            class="h-4 w-4"
        />
        <HeartOutlineIcon
            v-else
            class="h-4 w-4"
        />
      </button>
    </div>

    <div class="flex flex-col gap-2 p-3">
      <div class="space-y-1">
        <h3 class="text-base font-semibold text-slate-900 line-clamp-2 dark:text-white">
          {{ game.title }}
        </h3>
        <p v-if="game.releaseDate" class="text-xs text-slate-500">
          {{ formattedDate }}
        </p>
      </div>

      <!-- 平台标签 -->
      <div class="flex flex-wrap gap-2 text-xs text-slate-600 dark:text-slate-200">
        <span
            v-for="platform in game.platforms || []"
            :key="platform.code"
            class="rounded-full bg-slate-100 px-2 py-1 text-[11px] font-medium text-slate-700 dark:bg-slate-700 dark:text-white"
        >
          {{ platform.name || platform.code }}
        </span>
      </div>

      <!-- 列表模式下：标签 + 统计 -->
      <div
          v-if="isList"
          class="flex flex-wrap items-center gap-2 text-xs text-slate-500"
      >
        <span
            v-for="tag in game.tags || []"
            :key="tag"
            class="rounded-full bg-slate-100 px-2 py-1 text-[11px] text-slate-600 dark:bg-slate-700 dark:text-white"
        >
          {{ tag }}
        </span>

        <div class="ml-auto flex items-center gap-3">
          <span
              v-if="game.stats?.views"
              class="flex items-center gap-1"
          >
            <EyeIcon class="h-4 w-4" />
            {{ game.stats.views }}
          </span>

          <span
              v-if="game.stats?.favorites"
              class="flex items-center gap-1"
          >
            <HeartSolidIcon class="h-4 w-4" />
            {{ game.stats.favorites }}
          </span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { toAbsoluteUrl } from '@/api/animeApi'
import type { GameBrief, GameLayout } from '@/types/game'
import {
  HeartIcon as HeartOutlineIcon,
  EyeIcon,
} from '@heroicons/vue/24/outline'
import { HeartIcon as HeartSolidIcon } from '@heroicons/vue/24/solid'

interface Props {
  game: GameBrief
  layout?: GameLayout
  showFavorite?: boolean
  showStatus?: boolean
  statusLabel?: string
}

const props = defineProps<Props>()
const emit = defineEmits<{
  click: [id: number]
  'favorite-toggle': [id: number, value: boolean]
}>()

const isList = computed(() => props.layout === 'list')
const layoutClass = computed(() => (isList.value ? 'flex gap-3' : 'flex flex-col'))
const imageWrapperClass = computed(() =>
    isList.value ? 'w-40 shrink-0 aspect-[3/4]' : 'aspect-[3/4]',
)

const coverSrc = computed(() => {
  const url = props.game?.coverUrl || ''
  return toAbsoluteUrl(url)
})

// 默认未收藏；如果你后面在 GameBrief 里加 isFavorited，可以在这里同步
const favoriteActive = ref(false)

watch(
    () => props.game?.stats?.favorites,
    (val) => {
      if (typeof val === 'number' && val === 0) {
        favoriteActive.value = false
      }
    },
)

const formattedDate = computed(() => props.game.releaseDate || '')

const handleClick = () => emit('click', props.game.id)

const toggleFavorite = () => {
  favoriteActive.value = !favoriteActive.value
  emit('favorite-toggle', props.game.id, favoriteActive.value)
}
</script>
