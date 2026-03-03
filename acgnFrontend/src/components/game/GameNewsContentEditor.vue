<template>
  <div class="editor-shell">
    <div class="editor-toolbar">
      <div class="toolbar-group">
        <button type="button" class="tool-btn" :class="{ active: mode === 'edit' }" @click="mode = 'edit'">
          编辑
        </button>
        <button type="button" class="tool-btn" :class="{ active: mode === 'preview' }" @click="openPreview">
          预览
        </button>
        <button type="button" class="tool-btn" :disabled="mode !== 'edit'" @click="exec('bold')">
          <BoldIcon class="tool-icon" />
          粗体
        </button>
        <button type="button" class="tool-btn" :disabled="mode !== 'edit'" @click="exec('italic')">
          <ItalicIcon class="tool-icon" />
          斜体
        </button>
        <button type="button" class="tool-btn" :disabled="mode !== 'edit'" @click="insertHeading('h1')">
          <HashtagIcon class="tool-icon" />
          H1
        </button>
        <button type="button" class="tool-btn" :disabled="mode !== 'edit'" @click="insertHeading('h2')">
          <HashtagIcon class="tool-icon" />
          H2
        </button>
        <button type="button" class="tool-btn" :disabled="mode !== 'edit'" @click="insertList('ul')">
          <ListBulletIcon class="tool-icon" />
          无序列表
        </button>
        <button type="button" class="tool-btn" :disabled="mode !== 'edit'" @click="insertList('ol')">
          <ListBulletIcon class="tool-icon ordered-icon" />
          有序列表
        </button>
        <button type="button" class="tool-btn" :disabled="mode !== 'edit'" @click="triggerInsertImage">
          <PhotoIcon class="tool-icon" />
          插入图片
        </button>
        <button type="button" class="tool-btn" :disabled="mode !== 'edit'" @click="triggerImportFile">
          <ArrowUpTrayIcon class="tool-icon" />
          导入 Word/文本
        </button>
        <button
          type="button"
          class="tool-btn tool-danger"
          :disabled="mode !== 'edit' || !selectedImage"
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

    <div v-if="mode === 'edit'" class="editor-stage">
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
      <div v-if="selectedImage" class="selection-tip">
        已选中图片，按 Delete / Backspace 或点击“删除图片”可移除
      </div>
    </div>

    <div v-else class="preview-area" v-html="previewHtml"></div>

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
import { uploadCover } from '@/api/animeApi.js'

const props = defineProps({
  modelValue: {
    type: String,
    default: '',
  },
  textValue: {
    type: String,
    default: '',
  },
})

const emit = defineEmits(['update:modelValue', 'update:textValue'])

const editorRef = ref(null)
const imageInputRef = ref(null)
const importInputRef = ref(null)
const mode = ref('edit')
const selectedImage = ref(null)

let savedRange = null
let isSyncingEditor = false

const textLength = computed(() => (props.textValue || '').length)
const imageCount = computed(() => (props.modelValue.match(/<img\s/gi) || []).length)
const previewHtml = computed(() => DOMPurify.sanitize(props.modelValue || ''))

onMounted(() => {
  syncEditorHtml(props.modelValue || '')
  document.addEventListener('selectionchange', handleSelectionChange)
})

onBeforeUnmount(() => {
  document.removeEventListener('selectionchange', handleSelectionChange)
})

watch(
  () => props.modelValue,
  async (value) => {
    if (isSyncingEditor) return
    await syncEditorHtml(value || '')
  }
)

function openPreview() {
  clearImageSelection()
  mode.value = 'preview'
}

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
  if (!editorRef.value) return
  mode.value = 'edit'
  editorRef.value.focus()
}

function isRangeInsideEditor(range) {
  if (!range || !editorRef.value) return false
  const container = range.commonAncestorContainer
  return editorRef.value.contains(container)
}

function saveCurrentRange(range) {
  if (!range || !isRangeInsideEditor(range)) return
  savedRange = range.cloneRange()
}

function restoreSavedRange() {
  if (!savedRange || !editorRef.value) {
    moveCaretToEnd()
    return
  }
  const selection = window.getSelection()
  if (!selection) return
  selection.removeAllRanges()
  selection.addRange(savedRange)
}

function moveCaretToEnd() {
  if (!editorRef.value) return
  const range = document.createRange()
  range.selectNodeContents(editorRef.value)
  range.collapse(false)
  const selection = window.getSelection()
  if (!selection) return
  selection.removeAllRanges()
  selection.addRange(range)
  saveCurrentRange(range)
}

function clearImageSelection() {
  if (selectedImage.value) {
    selectedImage.value.classList.remove('is-selected')
  }
  selectedImage.value = null
}

function selectImage(img) {
  if (!img) return
  clearImageSelection()
  selectedImage.value = img
  img.classList.add('is-selected')
}

function decorateImages() {
  if (!editorRef.value) return
  const imgs = editorRef.value.querySelectorAll('img')
  imgs.forEach((img) => {
    img.classList.add('editor-image')
    img.setAttribute('contenteditable', 'false')
    if (img === selectedImage.value) {
      img.classList.add('is-selected')
    }
  })
}

function handleSelectionChange() {
  if (mode.value !== 'edit') return
  const selection = window.getSelection()
  if (!selection || selection.rangeCount === 0) return
  const range = selection.getRangeAt(0)
  if (!isRangeInsideEditor(range)) return
  saveCurrentRange(range)
}

function exec(command) {
  if (mode.value !== 'edit') return
  focusEditor()
  restoreSavedRange()
  document.execCommand(command, false)
  handleInput()
}

function insertHeading(tag) {
  if (mode.value !== 'edit' || !editorRef.value) return
  focusEditor()
  restoreSavedRange()
  const selection = window.getSelection()
  const range = selection && selection.rangeCount > 0 ? selection.getRangeAt(0) : null
  if (!range || !isRangeInsideEditor(range)) {
    editorRef.value.insertAdjacentHTML('beforeend', `<${tag}>标题</${tag}>`)
    handleInput()
    moveCaretToEnd()
    return
  }
  const element = document.createElement(tag)
  element.textContent = selection.toString() || '标题'
  range.deleteContents()
  range.insertNode(element)
  range.setStartAfter(element)
  range.collapse(true)
  selection.removeAllRanges()
  selection.addRange(range)
  saveCurrentRange(range)
  handleInput()
}

function insertList(type) {
  if (mode.value !== 'edit' || !editorRef.value) return
  focusEditor()
  restoreSavedRange()
  const list = document.createElement(type === 'ol' ? 'ol' : 'ul')
  const item = document.createElement('li')
  item.textContent = '列表项'
  list.appendChild(item)
  insertNodeAtRange(list, true)
}

function insertNodeAtRange(node, moveAfter = false) {
  if (!editorRef.value) return
  const selection = window.getSelection()
  let range = selection && selection.rangeCount > 0 ? selection.getRangeAt(0) : null
  if (!range || !isRangeInsideEditor(range)) {
    moveCaretToEnd()
    range = selection && selection.rangeCount > 0 ? selection.getRangeAt(0) : null
  }
  if (!range) return
  range.deleteContents()
  range.insertNode(node)
  if (moveAfter) {
    range.setStartAfter(node)
    range.collapse(true)
    selection.removeAllRanges()
    selection.addRange(range)
    saveCurrentRange(range)
  }
  handleInput()
}

function handleInput() {
  if (!editorRef.value) return
  decorateImages()
  emit('update:modelValue', editorRef.value.innerHTML || '')
  syncTextFromHtml()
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

function triggerInsertImage() {
  if (mode.value !== 'edit') {
    mode.value = 'edit'
  }
  imageInputRef.value?.click()
}

async function handleImageChange(event) {
  const files = Array.from(event.target.files || [])
  if (!files.length) return
  focusEditor()
  for (const file of files) {
    try {
      const res = await uploadCover({ file, type: 'game-news', title: file.name || 'image' })
      const url = res?.data || ''
      if (url) {
        insertImage(url)
      }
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
  img.src = url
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

function handleEditorClick(event) {
  if (event.target instanceof HTMLImageElement) {
    selectImage(event.target)
    return
  }
  clearImageSelection()
  captureSelection()
}

function captureSelection() {
  const selection = window.getSelection()
  if (!selection || selection.rangeCount === 0) return
  const range = selection.getRangeAt(0)
  if (isRangeInsideEditor(range)) {
    saveCurrentRange(range)
  }
}

function handleEditorKeydown(event) {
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

function triggerImportFile() {
  if (mode.value !== 'edit') {
    mode.value = 'edit'
  }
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
    nextTick(() => {
      focusEditor()
      moveCaretToEnd()
    })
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

.editor-stage {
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
}

.editor-area:focus {
  border-color: #409eff;
}

.editor-area :deep(img.editor-image) {
  cursor: pointer;
  border: 2px solid transparent;
  border-radius: 6px;
}

.editor-area :deep(img.editor-image.is-selected) {
  border-color: #409eff;
  box-shadow: 0 0 0 2px rgba(64, 158, 255, 0.18);
}

.selection-tip {
  font-size: 12px;
  color: #909399;
}

.preview-area {
  min-height: 260px;
  border: 1px solid #dcdfe6;
  border-radius: 8px;
  padding: 12px;
  background: #fff;
  line-height: 1.8;
  font-size: 14px;
}

.preview-area :deep(img) {
  max-width: 100%;
  height: auto;
  display: block;
  margin: 8px 0;
}
</style>
