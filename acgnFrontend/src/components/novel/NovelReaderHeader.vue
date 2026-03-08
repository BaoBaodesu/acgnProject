<!-- src/components/novel/NovelReaderHeader.vue -->
<template>
  <div
      :class="[
      'fixed top-0 left-0 right-0 z-40',
      'bg-slate-950/95 backdrop-blur border-b border-slate-800',
      'transition-transform duration-300',
      showHeader ? 'translate-y-0' : '-translate-y-full'
    ]"
      @mouseenter="$emit('mouseenter')"
      @mouseleave="$emit('mouseleave')"
  >
    <div
        class="w-full max-w-6xl xl:max-w-7xl 2xl:max-w-[1400px] mx-auto
             flex flex-col gap-3 px-4 py-3 sm:flex-row sm:items-center sm:justify-between"
    >
      <!-- 左侧：LOGO + 面包屑 + 书名信息 -->
      <div class="flex flex-col gap-2 min-w-0 flex-1">
        <div class="flex flex-wrap items-center gap-3">
          <div class="flex items-center gap-2 text-white">
            <img
                src="@/assets/logo.png"
                alt="Logo"
                class="w-9 h-9 sm:w-10 sm:h-10"
            />
            <span class="text-sm font-medium text-gray-100">小说阅读</span>
          </div>

          <!-- 面包屑 -->
          <div class="text-[11px] sm:text-xs text-gray-400 truncate">
            <span class="hover:text-gray-200 cursor-pointer" @click="emitBack">
              小说
            </span>
            <span class="mx-1">›</span>
            <span class="text-gray-300">
              {{ bookTitle || '加载中…' }}
            </span>
            <template v-if="chapterTitle">
              <span class="mx-1">›</span>
              <span class="text-gray-300 truncate max-w-[160px] align-middle inline-block">
                {{ chapterTitle }}
              </span>
            </template>
          </div>
        </div>

        <!-- 书名 + 章节标题（大字号展示） -->
        <div class="space-y-0.5">
          <h1
              class="text-base sm:text-lg md:text-xl font-semibold leading-snug text-gray-50 truncate"
              :title="bookTitle"
          >
            {{ bookTitle || '葬送的芙莉莲（示例）' }}
          </h1>
          <p
              v-if="chapterTitle"
              class="text-xs sm:text-sm text-gray-300 truncate"
              :title="chapterTitle"
          >
            {{ chapterTitle }}
          </p>
        </div>
      </div>

      <!-- 右侧：按钮 + 用户信息 -->
      <div
          class="flex items-center justify-between sm:justify-end gap-3 sm:gap-4 text-xs"
      >
        <!-- 操作按钮 -->
        <div class="flex items-center gap-2 sm:gap-3">
          <button
              type="button"
              class="px-3 py-1.5 rounded-full border border-slate-600
                   bg-slate-900/80 text-gray-100 hover:bg-slate-800
                   transition text-[11px] sm:text-xs"
              @click="emitBack"
          >
            返回详情
          </button>

          <button
              type="button"
              class="px-3 py-1.5 rounded-full border border-blue-500/70
                   bg-blue-500/90 text-white hover:bg-blue-600
                   transition text-[11px] sm:text-xs"
              @click="emitToggleDirectory"
          >
            章节目录
          </button>
        </div>

        <NavbarMiniPlayer v-if="isLoggedIn && showNavbarPlayer && playerStore.currentTrack" />

        <!-- 用户信息（可点击跳转个人空间） -->
        <div
            class="flex items-center gap-2 pl-3 border-l border-slate-700/70 hover:opacity-90 transition"
            :class="{ 'cursor-pointer': userUid && String(userUid) !== '0' }"
            @click="emitProfile"
        >
          <img
              :src="displayAvatar"
              alt="avatar"
              class="w-7 h-7 rounded-full border border-slate-600 object-cover"
          />
          <div class="hidden sm:flex flex-col leading-tight">
            <span class="text-xs text-gray-100">
              {{ displayNickname }}
            </span>
            <span class="text-[11px] text-gray-400">
              {{ displayStatus }}
            </span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import defaultAvatar from '@/assets/avatar.png'
import { getToken } from '@/js/auth.js'
import { useMusicPlayerStore } from '@/stores/useMusicPlayerStore'
import { useUserSettingsStore } from '@/stores/useUserSettingsStore'
import NavbarMiniPlayer from '@/components/NavbarMiniPlayer.vue'

const props = defineProps({
  showHeader: {
    type: Boolean,
    default: true
  },
  bookTitle: {
    type: String,
    default: ''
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
  userUid: {
    type: [String, Number],
    default: ''
  }
})

const emit = defineEmits(['back', 'toggle-directory', 'profile', 'mouseenter', 'mouseleave'])

const playerStore = useMusicPlayerStore()
const settingsStore = useUserSettingsStore()
const isLoggedIn = computed(() => !!getToken())
const showNavbarPlayer = computed(() => settingsStore.showNavbarPlayer)

const displayAvatar = computed(() => props.userAvatar || defaultAvatar)
const displayNickname = computed(() => props.userNickname || '游客')
const displayStatus = computed(() => props.userStatus || '未登录')

const emitBack = () => {
  emit('back')
}

const emitToggleDirectory = () => {
  emit('toggle-directory')
}

const emitProfile = () => {
  const uid = props.userUid
  if (uid && String(uid) !== '0') {
    emit('profile')
  }
}
</script>