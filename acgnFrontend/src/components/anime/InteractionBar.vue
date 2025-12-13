<template>
  <div class="interaction-bar flex flex-wrap items-center gap-3">
    <button
        class="i-btn"
        :class="{ 'i-active': liked }
        @click="toggleLike"
    >
      <img :src="liked ? icons.likeActive : icons.like" alt="like" class="icon" />
      <span class="txt">点赞</span>
      <span class="num" v-if="likeCount != null">{{ likeCount }}</span>
    </button>

    <button
        class="i-btn"
        :class="{ 'i-active': disliked }"
        @click="toggleDislike"
    >
      <img :src="disliked ? icons.dislikeActive : icons.dislike" alt="dislike" class="icon" />
      <span class="txt">不喜欢</span>
      <span class="num" v-if="dislikeCount != null">{{ dislikeCount }}</span>
    </button>

    <button
        class="i-btn"
        :class="{ 'i-active': collected }"
        @click="toggleCollect"
    >
      <img :src="collected ? icons.starActive : icons.star" alt="star" class="icon" />
      <span class="txt">收藏</span>
    </button>

    <button
        class="i-btn"
        :class="{ 'i-active': subscribed }"
        @click="toggleSubscribe"
    >
      <img :src="subscribed ? icons.bellActive : icons.bell" alt="bell" class="icon" />
      <span class="txt">追番</span>
    </button>

    <button class="i-btn" @click="$emit('share')">
      <img :src="icons.share" alt="share" class="icon" />
      <span class="txt">分享</span>
    </button>

    <button class="i-btn" @click="$emit('download')">
      <img :src="icons.download" alt="download" class="icon" />
      <span class="txt">下载</span>
    </button>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  like: { type: Number, default: null },
  dislike: { type: Number, default: null },
  liked: { type: Boolean, default: false },
  disliked: { type: Boolean, default: false },
  collected: { type: Boolean, default: false },
  subscribed: { type: Boolean, default: false }
})

const emit = defineEmits([
  'update:liked',
  'update:disliked',
  'update:collected',
  'update:subscribed',
  'like',
  'dislike',
  'collect',
  'subscribe',
  'share',
  'download'
])

const icons = {
  like: new URL('@/assets/icons/like.png', import.meta.url).href,
  likeActive: new URL('@/assets/icons/like_act.png', import.meta.url).href,
  dislike: new URL('@/assets/icons/dislike.png', import.meta.url).href,
  dislikeActive: new URL('@/assets/icons/dislike_act.png', import.meta.url).href,
  star: new URL('@/assets/icons/star.png', import.meta.url).href,
  starActive: new URL('@/assets/icons/star_act.png', import.meta.url).href,
  bell: new URL('@/assets/icons/bell.png', import.meta.url).href,
  bellActive: new URL('@/assets/icons/bell_act.png', import.meta.url).href,
  share: new URL('@/assets/icons/share.png', import.meta.url).href,
  download: new URL('@/assets/icons/download.png', import.meta.url).href
}

const liked = computed(() => props.liked)
const disliked = computed(() => props.disliked)
const collected = computed(() => props.collected)
const subscribed = computed(() => props.subscribed)
const likeCount = computed(() => props.like)
const dislikeCount = computed(() => props.dislike)

function toggleLike() {
  const next = !props.liked
  emit('update:liked', next)
  emit('like', next)
}

function toggleDislike() {
  const next = !props.disliked
  emit('update:disliked', next)
  emit('dislike', next)
}

function toggleCollect() {
  const next = !props.collected
  emit('update:collected', next)
  emit('collect', next)
}

function toggleSubscribe() {
  const next = !props.subscribed
  emit('update:subscribed', next)
  emit('subscribe', next)
}
</script>

<style scoped>
.i-btn {
  @apply flex items-center gap-2 rounded-full border border-slate-200 bg-white px-4 py-2 text-sm text-slate-700 shadow-sm transition hover:-translate-y-0.5 hover:border-slate-300 hover:shadow;
}

.i-active {
  @apply border-blue-500 bg-blue-50 text-blue-600;
}

.icon {
  width: 18px;
  height: 18px;
  object-fit: contain;
}

.txt {
  margin-left: 2px;
}

.num {
  margin-left: 4px;
  color: #606266;
}
</style>
