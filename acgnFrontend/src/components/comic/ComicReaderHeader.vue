<template>
  <div
      :class="`fixed top-0 left-0 right-0 bg-black/90 backdrop-blur-sm z-50 transition-transform duration-300 ${showToolbar ? 'translate-y-0' : '-translate-y-full'}`"
  >
    <div
        class="w-full max-w-6xl xl:max-w-7xl 2xl:max-w-[1400px] mx-auto
           flex flex-col gap-3 px-4 py-3 sm:flex-row sm:items-center sm:justify-between"
    >
      <div class="flex flex-col gap-2 min-w-0 flex-1">
        <div class="flex flex-wrap items-center gap-3">
          <div class="flex items-center gap-2 text-white">
            <img
                src="@/assets/logo.png"
                alt="Logo"
                class="w-10 h-10"
            />
            <span class="text-sm font-medium">漫画</span>
          </div>
          <div class="flex flex-wrap items-center gap-2 text-xs sm:text-sm text-gray-200">
            <template v-if="breadcrumbs.length">
              <template v-for="(crumb, index) in breadcrumbs" :key="`${crumb.label}-${index}`">
                <component
                    :is="crumb.to ? RouterLink : 'span'"
                    :to="crumb.to"
                    class="px-3 py-1 rounded-full bg-white/10 hover:bg-white/20 transition text-white/90 truncate"
                >
                  {{ crumb.label }}
                </component>
              </template>
            </template>
          </div>
        </div>
        <div class="text-xs sm:text-sm text-gray-400 truncate">
          当前章节：{{ chapterTitle || '未知章节' }}
        </div>
      </div>

      <div class="flex flex-wrap items-center gap-3 justify-between sm:justify-end w-full sm:w-auto">
        <div class="flex items-center gap-3 min-w-0">
          <img
              :src="displayAvatar"
              alt="User avatar"
              class="w-10 h-10 rounded-full object-cover border border-white/20"
          />
          <div class="flex flex-col leading-tight">
            <span class="font-medium text-sm sm:text-base text-white truncate max-w-[8rem] sm:max-w-[10rem]">
              {{ displayNickname }}
            </span>
            <span class="text-xs text-gray-400">{{ displayStatus }}</span>
          </div>
        </div>
        <div class="flex items-center gap-2">
          <component
              :is="detailTo ? RouterLink : 'button'"
              :to="detailTo"
              class="px-3 py-1.5 text-xs sm:text-sm rounded-full border border-white/20 text-white/90 hover:border-white"
          >
            返回详情
          </component>
          <button class="px-3 py-1.5 text-xs sm:text-sm rounded-full border border-white/20 text-white/90 hover:border-white">
            历史
          </button>
          <button class="px-3 py-1.5 text-xs sm:text-sm rounded-full bg-purple-500 hover:bg-purple-400 text-white shadow">
            追漫
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, defineProps } from 'vue'
import { RouterLink } from 'vue-router'
import defaultAvatar from '@/assets/avatar.png'

const props = defineProps({
  showToolbar: {
    type: Boolean,
    required: true
  },
  breadcrumbs: {
    type: Array,
    default: () => []
  },
  chapterTitle: {
    type: String,
    default: ''
  },
  userAvatar: {
    type: String,
    default: ''
  },
  userNickname: {
    type: String,
    default: ''
  },
  userStatus: {
    type: String,
    default: ''
  },
  detailTo: {
    type: [Object, String],
    default: null
  }
})

const displayAvatar = computed(() => props.userAvatar || defaultAvatar)
const displayNickname = computed(() => props.userNickname || '游客')
const displayStatus = computed(() => props.userStatus || '未登录')
</script>
