<!-- src/components/novel/NovelReaderMain.vue -->
<template>
  <!-- 阅读区域 -->
  <div
      ref="readerRef"
      class="absolute inset-0 overflow-y-auto transition-all duration-300"
      :class="paddingClass"
      @scroll="handleScroll"
      @click="handleClick"
      @wheel="handleWheel"
      @mousemove="handleMouseMove"
  >
    <div class="flex justify-center px-2 sm:px-4 lg:px-8 xl:px-12">
      <!-- 文章主体 -->
      <article
          :class="[
          'w-full rounded-2xl shadow-lg border transition-colors duration-200',
          widthClass,
          themeClass
        ]"
          :style="textStyle"
      >
        <!-- 章节标题（居中显示） -->
        <header v-if="chapterTitle" class="mb-8 pb-6 border-b border-current/10">
          <h1 class="text-2xl font-bold leading-tight text-center mb-4">
            {{ chapterTitle }}
          </h1>
          <!-- 章节信息：更新时间、字数 -->
          <div class="flex items-center justify-center gap-6 text-xs text-gray-500">
            <div v-if="chapterInfo.publishTime" class="flex items-center gap-1">
              <svg class="w-4 h-4" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 8v4l3 3m6-3a9 9 0 1 1-18 0 9 9 0 0 1 18 0Z" />
              </svg>
              <span>更新时间：{{ chapterInfo.publishTime }}</span>
            </div>
            <div v-if="chapterInfo.wordCount" class="flex items-center gap-1">
              <svg class="w-4 h-4" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 6.042A8.967 8.967 0 0 0 6 3.75c-1.052 0-2.062.18-3 .512v14.25A8.987 8.987 0 0 1 6 18c2.305 0 4.408.867 6 2.292m0-14.25a8.966 8.966 0 0 1 6-2.292c1.052 0 2.062.18 3 .512v14.25A8.987 8.987 0 0 0 18 18a8.967 8.967 0 0 0-6 2.292m0-14.25v14.25" />
              </svg>
              <span>本章字数：{{ chapterInfo.wordCount }}</span>
            </div>
          </div>
        </header>

        <section v-if="props.renderType === 'EPUB_HTML'" class="mt-4 novel-content epub-inline">
          <div
            v-if="!props.resourceUrl"
            class="rounded-lg border border-amber-500/40 bg-amber-500/10 p-4 text-sm text-amber-200"
          >
            章节资源地址为空，无法加载 EPUB 内容。
          </div>
          <div v-else-if="epubLoading" class="py-12 text-center text-sm text-gray-500">
            正在加载章节…
          </div>
          <div
            v-else-if="epubLoadError"
            class="rounded-lg border border-red-500/40 bg-red-500/10 p-4 text-sm text-red-200"
          >
            {{ epubLoadError }}
          </div>
          <div
            v-else-if="epubHtmlContent"
            class="epub-inline-body"
            :style="textStyle"
            v-html="epubHtmlContent"
          />
          <div v-else class="py-8 text-center text-sm text-gray-500">本章暂无内容</div>

          <!-- EPUB 读完后的上一章/下一章按钮 -->
          <div v-if="hasReachedEnd" class="mt-16 mb-8 flex flex-col items-center gap-4">
            <div class="text-center text-sm text-gray-400">本章已读完</div>
            <div class="flex items-center gap-4">
              <button
                  v-if="hasPrevChapter"
                  class="px-5 py-3 rounded-full border border-white/15 bg-slate-900/90 text-gray-100 hover:bg-slate-800/90 transition text-sm font-medium min-w-[120px]"
                  @click.stop="$emit('prev-chapter')"
              >
                上一章
              </button>
              <button
                  v-if="hasNextChapter"
                  class="px-5 py-3 rounded-full border border-blue-500/70 bg-blue-500/90 text-white hover:bg-blue-600 transition text-sm font-medium min-w-[120px]"
                  @click.stop="$emit('next-chapter')"
              >
                下一章
              </button>
              <span v-if="!hasPrevChapter && !hasNextChapter" class="text-gray-400 text-sm">已经是最后一章了</span>
            </div>
          </div>
        </section>

        <!-- 正文段落（首行缩进） -->
        <section v-else class="novel-content space-y-6">
          <template v-if="paragraphs.length">
            <p
                v-for="(para, index) in paragraphs"
                :key="index"
                class="whitespace-pre-wrap leading-relaxed"
            >
              {{ para }}
            </p>
          </template>
          <div v-else class="py-8 text-center text-sm text-gray-500">本章暂无内容</div>

          <div v-if="hasReachedEnd" class="mt-16 mb-8 flex flex-col items-center gap-4">
            <div class="text-center text-sm text-gray-400">本章已读完</div>
            <div class="flex items-center gap-4">
              <button
                  v-if="hasPrevChapter"
                  class="px-5 py-3 rounded-full border border-white/15 bg-slate-900/90 text-gray-100 hover:bg-slate-800/90 transition text-sm font-medium min-w-[120px]"
                  @click.stop="$emit('prev-chapter')"
              >
                上一章
              </button>
              <button
                  v-if="hasNextChapter"
                  class="px-5 py-3 rounded-full border border-blue-500/70 bg-blue-500/90 text-white hover:bg-blue-600 transition text-sm font-medium min-w-[120px]"
                  @click.stop="$emit('next-chapter')"
              >
                下一章
              </button>
              <span v-if="!hasPrevChapter && !hasNextChapter" class="text-gray-400 text-sm">已经是最后一章了</span>
            </div>
          </div>
        </section>
      </article>
    </div>

    <!-- 滚动进度条（左侧） -->
    <div class="fixed left-0 top-0 bottom-0 w-1 bg-slate-800/50 z-20">
      <div
          class="bg-blue-500 transition-all duration-150 ease-out"
          :style="{ height: scrollProgress + '%' }"
      ></div>
    </div>
  </div>
</template>

<script setup>
import { computed, ref, watch, nextTick } from 'vue'
import DOMPurify from 'dompurify'

const props = defineProps({
  content: {
    type: [String, Array],
    default: () => []
  },
  chapterTitle: {
    type: String,
    default: ''
  },
  chapterInfo: {
    type: Object,
    default: () => ({
      publishTime: '',
      wordCount: 0
    })
  },
  settings: {
    type: Object,
    default: () => ({
      fontSize: 18,
      lineHeight: 1.8,
      theme: 'dark',
      widthMode: 'medium'
    })
  },
  showUi: {
    type: Boolean,
    default: true
  },
  hasNextChapter: {
    type: Boolean,
    default: false
  },
  hasPrevChapter: {
    type: Boolean,
    default: false
  },
  renderType: {
    type: String,
    default: 'TEXT'
  },
  resourceUrl: {
    type: String,
    default: ''
  },
  contentRootUrl: {
    type: String,
    default: ''
  }
})

const emit = defineEmits(['user-activity', 'scroll-progress', 'reach-end', 'next-chapter', 'prev-chapter'])

const readerRef = ref(null)
const scrollProgress = ref(0)
const hasReachedEnd = ref(false)

const epubHtmlContent = ref('')
const epubLoadError = ref('')
const epubLoading = ref(false)

function getResourceBaseUrl(resourceUrl) {
  if (!resourceUrl) return ''
  const u = String(resourceUrl).trim()
  const lastSlash = u.lastIndexOf('/')
  return lastSlash > 0 ? u.slice(0, lastSlash + 1) : u + '/'
}

function deriveContentRootFromChapter(baseChapter) {
  if (!baseChapter || !baseChapter.endsWith('/')) return ''
  const trimmed = baseChapter.replace(/\/+$/, '')
  const lastSlash = trimmed.lastIndexOf('/')
  return lastSlash > 0 ? trimmed.slice(0, lastSlash + 1) : trimmed + '/'
}

function extractBodyHtml(htmlString) {
  if (!htmlString || typeof htmlString !== 'string') return ''
  const doc = new DOMParser().parseFromString(htmlString, 'text/html')
  const body = doc.body
  return body ? body.innerHTML : htmlString
}

function rewriteOneUrl(rel, baseChapter, baseRoot) {
  if (!rel || /^(https?:|\/\/|data:|#|mailto:)/i.test(rel)) return rel
  const trimmed = rel.replace(/^\.\//, '')
  const base = (trimmed.startsWith('../') && baseChapter) ? baseChapter : (baseRoot || baseChapter)
  return (base.endsWith('/') ? base : base + '/') + trimmed
}

function rewriteSrcset(srcsetVal, baseChapter, baseRoot) {
  if (!srcsetVal || (!baseChapter && !baseRoot)) return srcsetVal
  return srcsetVal.split(',').map((part) => {
    const t = part.trim()
    const i = t.search(/\s/)
    const url = i >= 0 ? t.slice(0, i).trim() : t
    const rest = i >= 0 ? t.slice(i) : ''
    if (!url) return part
    return rewriteOneUrl(url, baseChapter, baseRoot) + rest
  }).join(', ')
}

function rewriteRelativeUrls(html, baseChapter, baseRoot) {
  if ((!baseChapter && !baseRoot) || !html) return html
  const baseChapterNorm = baseChapter ? (baseChapter.endsWith('/') ? baseChapter : baseChapter + '/') : ''
  const baseRootNorm = baseRoot ? (baseRoot.endsWith('/') ? baseRoot : baseRoot.replace(/\/$/, '') + '/') : ''
  return html
    .replace(/(\s)(href)=["'](?!https?:|\/\/|#|mailto:)([^"']*)["']/gi, (_, ws, attr, rel) => `${ws}${attr}="${rewriteOneUrl(rel, baseChapterNorm, baseRootNorm)}"`)
    .replace(/(\s)(xlink:href)=["'](?!https?:|\/\/|#|mailto:|data:)([^"']*)["']/gi, (_, ws, attr, rel) => `${ws}${attr}="${rewriteOneUrl(rel, baseChapterNorm, baseRootNorm)}"`)
    .replace(/(\s)(src)=["'](?!https?:|\/\/|data:)([^"']*)["']/gi, (_, ws, attr, rel) => `${ws}${attr}="${rewriteOneUrl(rel, baseChapterNorm, baseRootNorm)}"`)
    .replace(/(\s)(srcset)=["']([^"']*)["']/gi, (_, ws, attr, val) => `${ws}${attr}="${rewriteSrcset(val, baseChapterNorm, baseRootNorm)}"`)
}

function sanitizeHtml(html) {
  return DOMPurify.sanitize(html, {
    ALLOWED_TAGS: ['p', 'div', 'span', 'h1', 'h2', 'h3', 'h4', 'h5', 'h6', 'br', 'a', 'img', 'strong', 'em', 'b', 'i', 'ul', 'ol', 'li', 'blockquote', 'hr', 'section', 'article', 'header', 'footer', 'figure', 'figcaption'],
    ALLOWED_ATTR: ['href', 'src', 'alt', 'title', 'class', 'id', 'srcset', 'sizes', 'xlink:href'],
    ADD_ATTR: ['src'],
    ADD_URI_SAFE_ATTR: ['src'],
    ALLOWED_URI_REGEXP: /^(?:(?:(?:f|ht)tps?|mailto|tel|callto|sms|cid|xmpp|data):|[^a-z]|[a-z+.\-]+(?:[^a-z+.\-:]|$))/i
  })
}

async function loadEpubHtml() {
  const url = props.resourceUrl
  if (!url || props.renderType !== 'EPUB_HTML') {
    epubHtmlContent.value = ''
    epubLoadError.value = ''
    return
  }
  epubLoading.value = true
  epubLoadError.value = ''
  epubHtmlContent.value = ''
  try {
    const res = await fetch(url, { credentials: 'include' })
    if (!res.ok) throw new Error(`加载失败: ${res.status}`)
    const raw = await res.text()
    const bodyHtml = extractBodyHtml(raw)
    const baseChapter = getResourceBaseUrl(url)
    let baseRoot = (props.contentRootUrl && props.contentRootUrl.trim())
      ? props.contentRootUrl.replace(/\/$/, '') + '/'
      : ''
    if (!baseRoot && baseChapter) {
      const derived = deriveContentRootFromChapter(baseChapter)
      if (derived && !/\/res\/?$/.test(derived.replace(/\/$/, ''))) {
        baseRoot = derived
      } else {
        baseRoot = baseChapter
      }
    }
    const rewritten = rewriteRelativeUrls(bodyHtml, baseChapter, baseRoot)
    // 临时 bypass DOMPurify 以排查 img 被过滤问题；确认插图显示后可恢复 sanitizeHtml(rewritten)
    epubHtmlContent.value = rewritten
  } catch (e) {
    epubLoadError.value = e?.message || '章节加载失败'
  } finally {
    epubLoading.value = false
  }
}

watch(
  () => [props.renderType, props.resourceUrl, props.contentRootUrl],
  () => {
    if (props.renderType === 'EPUB_HTML' && props.resourceUrl) {
      loadEpubHtml()
    } else {
      epubHtmlContent.value = ''
      epubLoadError.value = ''
    }
  },
  { immediate: true }
)

// 将内容统一转换为段落数组
const paragraphs = computed(() => {
  if (Array.isArray(props.content)) {
    return props.content.filter((p) => p != null && String(p).trim() !== '')
  }
  if (!props.content) return []
  return String(props.content)
      .split(/\r?\n\s*\r?\n/)
      .map((s) => s.replace(/\r?\n/g, '').trim())
      .filter(Boolean)
})

// 版心宽度样式
const widthClass = computed(() => {
  const mode = props.settings.widthMode || 'medium'
  if (mode === 'narrow') return 'max-w-[640px]'
  if (mode === 'wide') return 'max-w-[1000px]'
  return 'max-w-[800px]'
})

// 主题样式
const themeClass = computed(() => {
  const theme = props.settings.theme || 'dark'
  if (theme === 'light') {
    return 'bg-white border-gray-200 text-gray-900 px-12 py-10'
  }
  if (theme === 'eye') {
    return 'bg-[#f5f1dd] border-[#e2d7b0] text-[#3f3a2f] px-12 py-10'
  }
  return 'bg-slate-900/95 border-slate-800 text-gray-100 px-12 py-10'
})

// 文本样式
const textStyle = computed(() => {
  const size = Number(props.settings.fontSize) || 18
  const lh = Number(props.settings.lineHeight) || 1.8
  return {
    fontSize: `${size}px`,
    lineHeight: lh
  }
})

// 根据 UI 显示状态调整上下 padding
const paddingClass = computed(() =>
    props.showUi ? 'pt-24 pb-32' : 'pt-8 pb-12'
)

// 滚动处理
let scrollThrottle = null
function handleScroll() {
  notifyActivity()

  // 节流计算滚动进度
  if (scrollThrottle) return
  scrollThrottle = setTimeout(() => {
    scrollThrottle = null
    calculateScrollProgress()
  }, 100)
}

function calculateScrollProgress() {
  const el = readerRef.value
  if (!el) return
  const scrollTop = el.scrollTop
  const scrollHeight = el.scrollHeight - el.clientHeight
  if (scrollHeight <= 0) {
    scrollProgress.value = 0
    return
  }
  const percent = Math.min(Math.max((scrollTop / scrollHeight) * 100, 0), 100)
  scrollProgress.value = percent
  emit('scroll-progress', percent)

  // 检测是否到达末尾（90%以上算末尾）
  if (percent >= 90 && !hasReachedEnd.value) {
    hasReachedEnd.value = true
    emit('reach-end')
  }
}

// 统一触发用户活动事件
function notifyActivity() {
  emit('user-activity')
}

function handleClick() {
  notifyActivity()
}

function handleWheel() {
  notifyActivity()
}

let mouseMoveThrottle = null
function handleMouseMove() {
  if (mouseMoveThrottle) return
  mouseMoveThrottle = setTimeout(() => {
    mouseMoveThrottle = null
    notifyActivity()
  }, 100)
}

function scrollUp() {
  const el = readerRef.value
  if (!el) return
  el.scrollBy({ top: -el.clientHeight * 0.8, behavior: 'smooth' })
}

function scrollDown() {
  const el = readerRef.value
  if (!el) return
  el.scrollBy({ top: el.clientHeight * 0.8, behavior: 'smooth' })
}

defineExpose({ scrollUp, scrollDown })

// 内容变化时重置状态并回到顶部
watch(() => [props.content, props.resourceUrl], () => {
  hasReachedEnd.value = false
  scrollProgress.value = 0
  nextTick(() => {
    if (readerRef.value) {
      readerRef.value.scrollTop = 0
    }
  })
})
</script>

<style scoped>
/* 确保段落首行缩进在所有主题下都生效 */
.novel-content p {
  text-indent: 2em;
}
.novel-content {
  text-align: justify;
  text-justify: inter-ideograph;
}
.epub-inline :deep(.epub-inline-body) {
  text-align: justify;
  text-justify: inter-ideograph;
}
.epub-inline :deep(.epub-inline-body p) {
  text-indent: 2em;
  margin-bottom: 0.5em;
}
.epub-inline :deep(.epub-inline-body img) {
  display: block;
  max-width: 100%;
  height: auto;
  margin: 1em auto;
}
.epub-inline :deep(.epub-inline-body div.calibre7),
.epub-inline :deep(.epub-inline-body div[class*="calibre"] img) {
  display: block;
  max-width: 100%;
  height: auto;
  margin: 1em auto;
}
.epub-inline :deep(.epub-inline-body figure) {
  margin: 1.5em 0;
  text-align: center;
}
.epub-inline :deep(.epub-inline-body figure img) {
  display: block;
  max-width: 100%;
  height: auto;
  margin: 0.5em auto;
}
.epub-inline :deep(.epub-inline-body figcaption) {
  margin-top: 0.5em;
  font-size: 0.9em;
  color: inherit;
  opacity: 0.85;
}
.epub-inline :deep(.epub-inline-body a) {
  color: inherit;
  text-decoration: underline;
}
</style>
