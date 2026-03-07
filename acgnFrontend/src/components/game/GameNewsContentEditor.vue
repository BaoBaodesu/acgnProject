<template>
  <div class="editor-shell">
    <div class="editor-toolbar">
      <div class="toolbar-group">
        <span class="tool-label">编辑正文</span>
        <button
            type="button"
            class="tool-btn"
            :class="{ active: activeFormats.bold }"
            @click="exec('bold')"
        >
          <BoldIcon class="tool-icon" />
          粗体
        </button>
        <button
            type="button"
            class="tool-btn"
            :class="{ active: activeFormats.italic }"
            @click="exec('italic')"
        >
          <ItalicIcon class="tool-icon" />
          斜体
        </button>
        <button
            type="button"
            class="tool-btn"
            :class="{ active: activeFormats.h1 }"
            @click="insertHeading('h1')"
        >
          <HashtagIcon class="tool-icon" />
          H1
        </button>
        <button
            type="button"
            class="tool-btn"
            :class="{ active: activeFormats.h2 }"
            @click="insertHeading('h2')"
        >
          <HashtagIcon class="tool-icon" />
          H2
        </button>
        <button
            type="button"
            class="tool-btn"
            :class="{ active: activeFormats.ul }"
            @click="insertList('ul')"
        >
          <ListBulletIcon class="tool-icon" />
          无序列表
        </button>
        <button
            type="button"
            class="tool-btn"
            :class="{ active: activeFormats.ol }"
            @click="insertList('ol')"
        >
          <ListBulletIcon class="tool-icon ordered-icon" />
          有序列表
        </button>
        <button type="button" class="tool-btn" @click="triggerInsertImage">
          <PhotoIcon class="tool-icon" />
          插入图片
        </button>
        <button type="button" class="tool-btn" @click="triggerImportFile">
          <ArrowUpTrayIcon class="tool-icon" />
          导入 Word/文本
        </button>
        <button
            type="button"
            class="tool-btn tool-danger"
            :disabled="!selectedImage"
            @click="removeSelectedImage"
        >
          <TrashIcon class="tool-icon" />
          删除图片
        </button>
      </div>
      <div class="toolbar-meta">
        字数：{{ textLength }} / 图片：{{ imageCount }}
      </div>
    </div>

    <!-- editor-stage 设为 position:relative，让 overlay 相对它定位 -->
    <div class="editor-stage">
      <div
          ref="editorRef"
          class="editor-area"
          contenteditable="true"
          @input="handleInput"
          @blur="syncTextFromHtml"
          @mouseup="captureSelection"
          @keyup="captureSelection"
          @click="handleEditorClick"
          @keydown="handleEditorKeydown"
      ></div>

      <!-- resize overlay：绝对定位在 editor-stage 内，跟随选中图片 -->
      <div
          v-show="isResizeOverlayVisible"
          ref="resizeOverlayRef"
          class="image-resize-overlay"
      >
        <!-- 四个角的拉伸句柄 -->
        <div class="resize-handle handle-se" @mousedown.prevent.stop="(e) => startImageResize(e, 'se')"></div>
        <div class="resize-handle handle-sw" @mousedown.prevent.stop="(e) => startImageResize(e, 'sw')"></div>
        <div class="resize-handle handle-ne" @mousedown.prevent.stop="(e) => startImageResize(e, 'ne')"></div>
        <div class="resize-handle handle-nw" @mousedown.prevent.stop="(e) => startImageResize(e, 'nw')"></div>
      </div>

      <div v-if="selectedImage" class="selection-tip">
        已选中图片，拖拽角点调整大小，按 Delete / Backspace 或点击"删除图片"可移除
      </div>
    </div>

    <input
        ref="imageInputRef"
        type="file"
        accept="image/*"
        multiple
        class="hidden"
        @change="handleImageChange"
    />
    <input
        ref="importInputRef"
        type="file"
        accept=".txt,.docx"
        class="hidden"
        @change="handleImportChange"
    />
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import {
  ArrowUpTrayIcon,
  BoldIcon,
  HashtagIcon,
  ItalicIcon,
  ListBulletIcon,
  PhotoIcon,
  TrashIcon,
} from '@heroicons/vue/24/outline'
import { ElMessage } from 'element-plus'
import DOMPurify from 'dompurify'
import { adminRequest } from '@/api/adminRequest.js'
import { toAbsoluteUrl, uploadCover } from '@/api/animeApi.js'

const props = defineProps({
  modelValue: { type: String, default: '' },
  textValue: { type: String, default: '' },
  newsId: { type: [String, Number], default: null },
  newsTitle: { type: String, default: '' },
})

const emit = defineEmits(['update:modelValue', 'update:textValue'])

const editorRef = ref(null)
const imageInputRef = ref(null)
const importInputRef = ref(null)
const selectedImage = ref(null)
const resizeOverlayRef = ref(null)
const isResizeOverlayVisible = ref(false)

const activeFormats = ref({
  bold: false, italic: false,
  h1: false, h2: false,
  ul: false, ol: false,
})

let savedRange = null
let isSyncingEditor = false

// 拉伸状态
const resizeState = {
  active: false,
  direction: 'se',   // 拖拽的角：se / sw / ne / nw
  startX: 0,
  startY: 0,
  startWidth: 0,
  startHeight: 0,
  aspectRatio: 1,
  // 图片左上角在编辑器内的初始偏移（用于 nw/ne/sw 方向）
  originLeft: 0,
  originTop: 0,
}

const textLength = computed(() => (props.textValue || '').length)
const imageCount = computed(() => (props.modelValue.match(/<img\s/gi) || []).length)
const previewHtml = computed(() => DOMPurify.sanitize(props.modelValue || ''))

onMounted(() => {
  syncEditorHtml(props.modelValue || '')
  document.addEventListener('selectionchange', handleSelectionChange)
})

onBeforeUnmount(() => {
  document.removeEventListener('selectionchange', handleSelectionChange)
  document.removeEventListener('mousemove', handleImageResizeMove)
  document.removeEventListener('mouseup', stopImageResize)
})

watch(
    () => props.modelValue,
    async (value) => {
      if (isSyncingEditor) return
      await syncEditorHtml(value || '')
    }
)

// ───────── editor 基础 ─────────

async function syncEditorHtml(value) {
  if (!editorRef.value) return
  const nextHtml = value || ''
  if (editorRef.value.innerHTML === nextHtml) return
  isSyncingEditor = true
  await nextTick()
  if (editorRef.value) {
    editorRef.value.innerHTML = nextHtml
    decorateImages()
  }
  isSyncingEditor = false
}

function focusEditor() {
  editorRef.value?.focus()
}

function isRangeInsideEditor(range) {
  if (!range || !editorRef.value) return false
  return editorRef.value.contains(range.commonAncestorContainer)
}

function saveCurrentRange(range) {
  if (!range || !isRangeInsideEditor(range)) return
  savedRange = range.cloneRange()
}

function restoreSavedRange() {
  if (!savedRange || !editorRef.value) { moveCaretToEnd(); return }
  const sel = window.getSelection()
  if (!sel) return
  sel.removeAllRanges()
  sel.addRange(savedRange)
}

function moveCaretToEnd() {
  if (!editorRef.value) return
  const range = document.createRange()
  range.selectNodeContents(editorRef.value)
  range.collapse(false)
  const sel = window.getSelection()
  if (!sel) return
  sel.removeAllRanges()
  sel.addRange(range)
  saveCurrentRange(range)
}

// ───────── 图片选中 ─────────

function clearImageSelection() {
  if (selectedImage.value) selectedImage.value.classList.remove('is-selected')
  selectedImage.value = null
  hideResizeOverlay()
}

function selectImage(img) {
  if (!img) return
  clearImageSelection()
  selectedImage.value = img
  img.classList.add('is-selected')
  showResizeOverlay()
}

function decorateImages() {
  if (!editorRef.value) return
  editorRef.value.querySelectorAll('img').forEach((img) => {
    img.classList.add('editor-image')
    img.setAttribute('contenteditable', 'false')
    if (img === selectedImage.value) img.classList.add('is-selected')
  })
}

// ───────── 格式激活检测 ─────────

function handleSelectionChange() {
  const sel = window.getSelection()
  if (!sel || sel.rangeCount === 0) return
  const range = sel.getRangeAt(0)
  if (!isRangeInsideEditor(range)) return
  saveCurrentRange(range)
  refreshActiveFormats()
}

function refreshActiveFormats() {
  try {
    const blockValue = (document.queryCommandValue('formatBlock') || '').toLowerCase()
    activeFormats.value = {
      bold: document.queryCommandState('bold'),
      italic: document.queryCommandState('italic'),
      h1: blockValue === 'h1',
      h2: blockValue === 'h2',
      ul: document.queryCommandState('insertUnorderedList'),
      ol: document.queryCommandState('insertOrderedList'),
    }
  } catch (_) { /* 无焦点时忽略 */ }
}

// ───────── 工具栏命令 ─────────

function exec(command) {
  focusEditor()
  restoreSavedRange()
  document.execCommand(command, false)
  handleInput()
}

function insertHeading(tag) {
  if (!editorRef.value) return
  focusEditor()
  restoreSavedRange()
  const blockTag = String(tag || 'h1').toLowerCase()
  const current = (document.queryCommandValue('formatBlock') || '').toLowerCase()
  // 已经是该标题则切回普通段落，否则应用目标标题
  const target = current === blockTag ? 'p' : blockTag
  document.execCommand('formatBlock', false, target.toUpperCase())
  handleInput()
}

function insertList(type) {
  if (!editorRef.value) return
  focusEditor()
  restoreSavedRange()
  document.execCommand(type === 'ol' ? 'insertOrderedList' : 'insertUnorderedList', false)
  handleInput()
}

function insertNodeAtRange(node, moveAfter = false) {
  if (!editorRef.value) return
  const sel = window.getSelection()
  let range = sel && sel.rangeCount > 0 ? sel.getRangeAt(0) : null
  if (!range || !isRangeInsideEditor(range)) {
    moveCaretToEnd()
    range = sel && sel.rangeCount > 0 ? sel.getRangeAt(0) : null
  }
  if (!range) return
  range.deleteContents()
  range.insertNode(node)
  if (moveAfter) {
    range.setStartAfter(node)
    range.collapse(true)
    sel.removeAllRanges()
    sel.addRange(range)
    saveCurrentRange(range)
  }
  handleInput()
}

function handleInput() {
  if (!editorRef.value) return
  decorateImages()
  emit('update:modelValue', editorRef.value.innerHTML || '')
  syncTextFromHtml()
  refreshActiveFormats()
}

function syncTextFromHtml() {
  if (!editorRef.value) return
  const html = editorRef.value.innerHTML || ''
  const text = html
      .replace(/<br\s*\/?>/gi, '\n')
      .replace(/<\/(p|div|h1|h2|h3|li|ul|ol)>/gi, '\n')
      .replace(/<[^>]+>/g, '')
      .replace(/&nbsp;/g, ' ')
  emit('update:textValue', text.replace(/\n{3,}/g, '\n\n').trim())
}

// ───────── 图片插入 ─────────

function triggerInsertImage() {
  imageInputRef.value?.click()
}

async function handleImageChange(event) {
  const files = Array.from(event.target.files || [])
  if (!files.length) return
  focusEditor()
  for (const file of files) {
    try {
      const title = (props.newsTitle && props.newsTitle.trim()) || file.name || 'image'
      const res = await uploadCover({ file, type: 'game-news', refId: props.newsId || undefined, title })
      const url = res?.data || ''
      if (url) insertImage(url)
    } catch (_) {
      ElMessage.error('图片上传失败')
    }
  }
  event.target.value = ''
  handleInput()
}

function insertImage(url) {
  if (!editorRef.value || !url) return
  const img = document.createElement('img')
  img.src = toAbsoluteUrl(url)
  img.alt = 'news-image'
  img.className = 'editor-image'
  img.setAttribute('contenteditable', 'false')
  img.style.maxWidth = '100%'
  img.style.height = 'auto'
  img.style.display = 'block'
  img.style.margin = '0.5rem 0'
  insertNodeAtRange(img, true)
  selectImage(img)
}

// ───────── 键盘 / 鼠标事件 ─────────

function handleEditorClick(event) {
  if (event.target instanceof HTMLImageElement) {
    selectImage(event.target)
    return
  }
  clearImageSelection()
  captureSelection()
}

function captureSelection() {
  const sel = window.getSelection()
  if (!sel || sel.rangeCount === 0) return
  const range = sel.getRangeAt(0)
  if (isRangeInsideEditor(range)) saveCurrentRange(range)
}

function handleEditorKeydown(event) {
  if (event.ctrlKey || event.metaKey) {
    if (event.key === 'z' || event.key === 'Z') {
      event.preventDefault()
      document.execCommand('undo', false)
      handleInput()
      return
    }
    if (event.key === 'y' || event.key === 'Y') {
      event.preventDefault()
      document.execCommand('redo', false)
      handleInput()
      return
    }
  }
  if (!selectedImage.value) return
  if (event.key === 'Delete' || event.key === 'Backspace') {
    event.preventDefault()
    removeSelectedImage()
  }
}

function removeSelectedImage() {
  if (!selectedImage.value) return
  const parent = selectedImage.value.parentNode
  selectedImage.value.remove()
  clearImageSelection()
  if (parent && editorRef.value?.contains(parent)) {
    focusEditor()
    moveCaretToEnd()
  }
  handleInput()
}

// ───────── resize overlay 定位（相对 editor-stage）─────────

/**
 * 计算图片相对于 editor-stage 容器的位置，
 * 而不是相对于视口（fixed），避免滚动时偏移。
 */
function updateResizeOverlayPosition() {
  const overlay = resizeOverlayRef.value
  const img = selectedImage.value
  const stage = editorRef.value?.parentElement  // editor-stage
  if (!overlay || !img || !stage) return

  const imgRect = img.getBoundingClientRect()
  const stageRect = stage.getBoundingClientRect()

  overlay.style.left   = `${imgRect.left - stageRect.left + stage.scrollLeft}px`
  overlay.style.top    = `${imgRect.top  - stageRect.top  + stage.scrollTop}px`
  overlay.style.width  = `${imgRect.width}px`
  overlay.style.height = `${imgRect.height}px`
}

function showResizeOverlay() {
  if (!selectedImage.value) return
  // 等图片渲染完再取尺寸
  nextTick(() => {
    updateResizeOverlayPosition()
    isResizeOverlayVisible.value = true
  })
}

function hideResizeOverlay() {
  isResizeOverlayVisible.value = false
}

// ───────── 拉伸逻辑 ─────────

/**
 * direction: 'se' | 'sw' | 'ne' | 'nw'
 * 四个角都保持宽高比，向右/下拖拽放大，向左/上拖拽缩小。
 */
function startImageResize(event, direction) {
  const img = selectedImage.value
  if (!img) return

  const rect = img.getBoundingClientRect()
  resizeState.active      = true
  resizeState.direction   = direction
  resizeState.startX      = event.clientX
  resizeState.startY      = event.clientY
  resizeState.startWidth  = rect.width
  resizeState.startHeight = rect.height
  resizeState.aspectRatio = rect.width / (rect.height || 1)

  document.addEventListener('mousemove', handleImageResizeMove)
  document.addEventListener('mouseup', stopImageResize)
}

function handleImageResizeMove(event) {
  if (!resizeState.active || !selectedImage.value) return
  const img = selectedImage.value

  const dx = event.clientX - resizeState.startX
  const dy = event.clientY - resizeState.startY

  // 根据拖拽方向决定用 dx 还是 dy 作为主轴，并决定正负方向
  let delta
  const dir = resizeState.direction
  if (dir === 'se') delta =  (dx + dy) / 2
  else if (dir === 'sw') delta = (-dx + dy) / 2
  else if (dir === 'ne') delta =  (dx - dy) / 2
  else                   delta = (-dx - dy) / 2   // nw

  let newWidth = resizeState.startWidth + delta
  // 最小 60px，最大不超过编辑器宽度
  const editorWidth = editorRef.value ? editorRef.value.getBoundingClientRect().width - 24 : Infinity
  newWidth = Math.max(60, Math.min(newWidth, editorWidth))
  const newHeight = newWidth / resizeState.aspectRatio

  img.style.width    = `${newWidth}px`
  img.style.height   = `${newHeight}px`
  img.style.maxWidth = '100%'

  // 同步 overlay 位置
  updateResizeOverlayPosition()
}

function stopImageResize() {
  if (!resizeState.active) return
  resizeState.active = false
  document.removeEventListener('mousemove', handleImageResizeMove)
  document.removeEventListener('mouseup', stopImageResize)
  handleInput()
}

// ───────── 导入 ─────────

function triggerImportFile() {
  importInputRef.value?.click()
}

async function handleImportChange(event) {
  const files = event.target.files
  if (!files || !files.length) return
  const formData = new FormData()
  formData.append('file', files[0])
  try {
    const res = await adminRequest.post('/game/news/content/import', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    })
    const body = res?.data ?? res ?? {}
    if (body?.contentHtml != null) {
      emit('update:modelValue', body.contentHtml || '')
      await syncEditorHtml(body.contentHtml || '')
    }
    if (body?.contentText != null) {
      emit('update:textValue', body.contentText || '')
    } else {
      syncTextFromHtml()
    }
    nextTick(() => { focusEditor(); moveCaretToEnd() })
  } catch (_) {
    ElMessage.error('导入失败')
  } finally {
    event.target.value = ''
  }
}
</script>

<style scoped>
.editor-shell {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.editor-toolbar {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  background: #f9fafb;
  padding: 12px;
}

.toolbar-group {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.tool-label {
  font-size: 12px;
  font-weight: 600;
  color: #4b5563;
  margin-right: 4px;
}

.tool-btn {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  border: none;
  border-radius: 6px;
  background: transparent;
  padding: 6px 8px;
  font-size: 12px;
  color: #374151;
  cursor: pointer;
}

.tool-btn:hover:not(:disabled) {
  background: #f3f4f6;
}

.tool-btn:disabled {
  color: #9ca3af;
  cursor: not-allowed;
}

.tool-btn.active {
  background: #e0ecff;
  color: #2563eb;
}

.tool-danger:not(:disabled) {
  color: #b91c1c;
}

.tool-icon {
  width: 16px;
  height: 16px;
}

.ordered-icon {
  transform: rotate(180deg);
}

.toolbar-meta {
  flex-shrink: 0;
  color: #6b7280;
  font-size: 12px;
  line-height: 28px;
}

/* editor-stage 必须是 position:relative，overlay 才能绝对定位在图片上 */
.editor-stage {
  position: relative;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.editor-area {
  min-height: 260px;
  width: 100%;
  border: 1px solid #dcdfe6;
  border-radius: 8px;
  padding: 12px;
  outline: none;
  line-height: 1.8;
  font-size: 14px;
  box-sizing: border-box;
}

.editor-area:focus {
  border-color: #409eff;
}

.editor-area :deep(img.editor-image) {
  cursor: pointer;
  border: 2px solid transparent;
  border-radius: 6px;
  display: block;
  max-width: 100%;
}

.editor-area :deep(img.editor-image.is-selected) {
  border-color: #409eff;
  box-shadow: 0 0 0 2px rgba(64, 158, 255, 0.18);
}

/* ── resize overlay ── */
/* 用 position:absolute 相对于 editor-stage 定位，不受页面滚动影响 */
.image-resize-overlay {
  position: absolute;
  pointer-events: none;
  border: 1px dashed #409eff;
  border-radius: 4px;
  box-sizing: border-box;
  /* z-index 高于编辑器内容但低于弹窗 */
  z-index: 10;
}

/* 四个角的句柄基础样式 */
.resize-handle {
  position: absolute;
  width: 10px;
  height: 10px;
  background: #409eff;
  border: 2px solid #ffffff;
  border-radius: 50%;
  box-sizing: border-box;
  pointer-events: auto;  /* 句柄本身响应鼠标 */
}

/* 右下角 */
.handle-se {
  right: -5px;
  bottom: -5px;
  cursor: se-resize;
}

/* 左下角 */
.handle-sw {
  left: -5px;
  bottom: -5px;
  cursor: sw-resize;
}

/* 右上角 */
.handle-ne {
  right: -5px;
  top: -5px;
  cursor: ne-resize;
}

/* 左上角 */
.handle-nw {
  left: -5px;
  top: -5px;
  cursor: nw-resize;
}

.selection-tip {
  font-size: 12px;
  color: #909399;
}

/* ── 编辑器内标题 / 列表实时样式 ── */
.editor-area :deep(h1) {
  font-size: 24px;
  font-weight: 700;
  line-height: 1.3;
  margin: 0.6em 0 0.3em;
  color: #111827;
}

.editor-area :deep(h2) {
  font-size: 19px;
  font-weight: 700;
  line-height: 1.35;
  margin: 0.5em 0 0.25em;
  color: #1f2937;
}

.editor-area :deep(ul) {
  list-style: disc;
  padding-left: 1.6em;
  margin: 0.4em 0;
}

.editor-area :deep(ol) {
  list-style: decimal;
  padding-left: 1.6em;
  margin: 0.4em 0;
}

.editor-area :deep(li) {
  margin: 0.2em 0;
  line-height: 1.7;
}

.editor-area :deep(strong),
.editor-area :deep(b) {
  font-weight: 700;
}

.editor-area :deep(em),
.editor-area :deep(i) {
  font-style: italic;
}
</style>