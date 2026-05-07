<template>
  <div class="interaction-bar">
    <!-- 点赞 -->
    <button type="button" class="btn" :class="{ active: liked }" @click="toggleLike">
      <img :src="liked ? icons.likeActive : icons.like" alt="like" class="icon" />
      <span class="txt">点赞</span>
      <span class="num">{{ likeCount }}</span>
    </button>

    <!-- 点踩 -->
    <button type="button" class="btn" :class="{ active: disliked }" @click="toggleDislike">
      <img :src="disliked ? icons.dislikeActive : icons.dislike" alt="dislike" class="icon" />
      <span class="txt">点踩</span>
      <span class="num">{{ dislikeCount }}</span>
    </button>

    <!-- 收藏 -->
    <button type="button" class="btn" :class="{ active: collected }" @click="toggleCollect">
      <img :src="collected ? icons.starActive : icons.star" alt="star" class="icon" />
      <span class="txt">收藏</span>
    </button>

    <!-- 订阅 -->
    <button type="button" class="btn" :class="{ active: subscribed }" @click="toggleSubscribe">
      <img :src="subscribed ? icons.bellActive : icons.bell" alt="bell" class="icon" />
      <span class="txt">订阅</span>
    </button>

    <!-- 分享 -->
    <button
      type="button"
      class="btn"
      aria-label="分享本页"
      :disabled="shareBusy"
      @click="handleShare"
    >
      <img :src="icons.share" alt="" class="icon" role="presentation" />
      <span class="txt">分享</span>
    </button>

    <!-- 下载 -->
    <button type="button" class="btn" @click="$emit('download')">
      <img :src="icons.download" alt="download" class="icon" />
      <span class="txt">下载</span>
    </button>

    <!-- 更多 -->
    <button type="button" class="btn">
      <img :src="icons.more" alt="more" class="icon" />
    </button>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'
import { ElMessage } from 'element-plus'

// 使用 import.meta.url 形式导入本地图片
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
  download: new URL('@/assets/icons/download.png', import.meta.url).href,
  more: new URL('@/assets/icons/more.png', import.meta.url).href,
}

const props = defineProps({
  like: { type: Number, default: 0 },
  dislike: { type: Number, default: 0 },
  liked: { type: Boolean, default: false },
  disliked: { type: Boolean, default: false },
  collected: { type: Boolean, default: false },
  subscribed: { type: Boolean, default: false },
  /** 系统分享/复制用的标题，缺省为 document.title */
  shareTitle: { type: String, default: '' },
  /** 可选摘要，传给 navigator.share 的 text */
  shareText: { type: String, default: '' },
  /** 分享链接，缺省为当前页 location.href */
  shareUrl: { type: String, default: '' },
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
  'download',
])

const likeCount = ref(props.like)
const dislikeCount = ref(props.dislike)
const liked = ref(props.liked)
const disliked = ref(props.disliked)
const collected = ref(props.collected)
const subscribed = ref(props.subscribed)
const shareBusy = ref(false)

watch(
  () => props.like,
  (val) => {
    const next = Number(val)
    likeCount.value = Number.isFinite(next) ? next : 0
  },
  { immediate: true }
)
watch(
  () => props.dislike,
  (val) => {
    const next = Number(val)
    dislikeCount.value = Number.isFinite(next) ? next : 0
  },
  { immediate: true }
)
watch(
  () => props.liked,
  (val) => {
    liked.value = !!val
  },
  { immediate: true }
)
watch(
  () => props.disliked,
  (val) => {
    disliked.value = !!val
  },
  { immediate: true }
)

watch(
  () => props.collected,
  (val) => {
    collected.value = !!val
  },
  { immediate: true }
)

watch(
  () => props.subscribed,
  (val) => {
    subscribed.value = !!val
  },
  { immediate: true }
)

function toggleLike() {
  const next = !liked.value
  liked.value = next
  if (next && disliked.value) {
    disliked.value = false
  }
  emit('update:liked', next)
  emit('like', next)
}

function toggleDislike() {
  const next = !disliked.value
  disliked.value = next
  if (next && liked.value) {
    liked.value = false
  }
  emit('update:disliked', next)
  emit('dislike', next)
}

function toggleCollect() {
  const next = !collected.value
  collected.value = next
  emit('update:collected', next)
  emit('collect', next)
}

function toggleSubscribe() {
  const next = !subscribed.value
  subscribed.value = next
  emit('update:subscribed', next)
  emit('subscribe', next)
}

function resolveSharePayload() {
  const url = (props.shareUrl && props.shareUrl.trim()) || (typeof window !== 'undefined' ? window.location.href : '')
  const title =
    (props.shareTitle && props.shareTitle.trim()) ||
    (typeof document !== 'undefined' ? document.title : '') ||
    '分享'
  const text = (props.shareText && props.shareText.trim()) || ''
  return { url, title, text }
}

function copyUrlFallback(url) {
  try {
    const ta = document.createElement('textarea')
    ta.value = url
    ta.setAttribute('readonly', '')
    ta.style.position = 'fixed'
    ta.style.left = '-9999px'
    document.body.appendChild(ta)
    ta.select()
    const ok = document.execCommand('copy')
    document.body.removeChild(ta)
    return ok
  } catch {
    return false
  }
}

async function handleShare() {
  if (shareBusy.value) return
  const { url, title, text } = resolveSharePayload()
  if (!url) {
    ElMessage.warning('当前无法获取页面链接')
    return
  }

  shareBusy.value = true
  emit('share', { url, title, text })

  try {
    if (typeof navigator !== 'undefined' && typeof navigator.share === 'function') {
      try {
        await navigator.share({ title, text: text || title, url })
        return
      } catch (e) {
        if (e && e.name === 'AbortError') return
      }
    }

    if (typeof navigator !== 'undefined' && navigator.clipboard?.writeText) {
      try {
        await navigator.clipboard.writeText(url)
        ElMessage.success('链接已复制到剪贴板')
        return
      } catch {
        /* fall through */
      }
    }

    if (copyUrlFallback(url)) {
      ElMessage.success('链接已复制到剪贴板')
    } else {
      ElMessage.info('请手动复制浏览器地址栏中的链接')
    }
  } finally {
    shareBusy.value = false
  }
}
</script>

<style scoped>
.interaction-bar {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  align-items: center;
}

/* 按钮样式（YouTube风格） */
.btn {
  background: #fff;
  color: #333;
  border: 1px solid #ccc;
  border-radius: 999px;
  padding: 6px 16px;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.2s ease;
  display: flex;
  align-items: center;
  gap: 6px;
}

.btn:hover:not(:disabled) {
  background: #f0f0f0;
  border-color: #999;
  transform: scale(1.05);
}

.btn:disabled {
  opacity: 0.65;
  cursor: not-allowed;
  transform: none;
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
