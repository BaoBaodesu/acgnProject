<!-- src/views/ComicList.vue -->
<template>
  <div class="comic-page page-wrapper">
    <div class="center-container page-wrapper">
      <div class="module-box page-wrapper">
        <!-- 所有漫画模块 -->
        <section class="content-section">
          <div class="section-header">
            <h3 class="page-title">所有漫画</h3>
          </div>

          <!-- 筛选区 -->
          <div class="filter-section" ref="filterRef">
            <!-- 搜索框 -->
            <div class="search-row">
              <input
                  type="text"
                  v-model="keyword"
                  class="search-input"
                  placeholder="请输入漫画关键词搜索..."
                  @keyup.enter="handleSearch"
              />
              <button class="confirm-btn" type="button" @click="handleSearch">搜索</button>
              <button class="reset-btn" type="button" @click="resetFilters">重置</button>
            </div>

            <!-- 筛选与排序 -->
            <div class="filter-row">
              <!-- 标签选择 -->
              <div class="tag-selector">
                <div class="selected-tags">
                  <button type="button" class="add-tag-btn" @click.stop="openTagMenu">标签 ▾</button>
                  <span class="tag" v-for="tag in selectedTags" :key="tag">
                    {{ tag }}
                    <span class="remove-tag" @click="removeTag(tag)">×</span>
                  </span>
                </div>
              </div>

              <!-- 类型选择 -->
              <div class="type-selector">
                <div class="selected-types">
                  <button type="button" class="add-type-btn" @click.stop="openTypeMenu">类型 ▾</button>
                  <span class="tag" v-for="type in selectedTypes" :key="type">
                    {{ type }}
                    <span class="remove-tag" @click="removeType(type)">×</span>
                  </span>
                </div>
              </div>

              <!-- 排序 -->
              <div class="sort-buttons">
                <span>排序：</span>
                <button
                    v-for="field in sortFields"
                    :key="field.value"
                    type="button"
                    :class="{ active: sortBy === field.value }"
                    @click="sortBy = field.value"
                >
                  {{ field.label }}
                </button>
                <button type="button" :class="{ active: sortOrder === 'asc' }" @click="sortOrder = 'asc'">升序</button>
                <button type="button" :class="{ active: sortOrder === 'desc' }" @click="sortOrder = 'desc'">降序</button>
                <button type="button" class="reset-btn" @click="resetFilters">重置</button>
              </div>
            </div>

            <!-- 展开区域 -->
            <div v-show="showTagMenu || showTypeMenu" class="expand-panel" @click.stop>
              <!-- 标签选择 -->
              <div v-show="showTagMenu" class="expand-section">
                <h4>选择标签</h4>
                <div class="options">
                  <button
                      v-for="tag in tags"
                      :key="`tag-${tag}`"
                      type="button"
                      :class="{ active: tempSelectedTags.includes(tag) }"
                      @click.stop="toggleTempTag(tag)"
                  >
                    {{ tag }}
                  </button>
                </div>
                <div class="actions">
                  <button class="confirm-btn" type="button" @click.stop="confirmTags">确认</button>
                  <button class="cancel-btn" type="button" @click.stop="cancelTags">取消</button>
                </div>
              </div>

              <!-- 类型选择 -->
              <div v-show="showTypeMenu" class="expand-section">
                <h4>选择类型</h4>
                <div class="options">
                  <button
                      v-for="type in types"
                      :key="`type-${type}`"
                      type="button"
                      :class="{ active: tempSelectedTypes.includes(type) }"
                      @click.stop="toggleTempType(type)"
                  >
                    {{ type }}
                  </button>
                </div>
                <div class="actions">
                  <button class="confirm-btn" type="button" @click.stop="confirmTypes">确认</button>
                  <button class="cancel-btn" type="button" @click.stop="cancelTypes">取消</button>
                </div>
              </div>
            </div>
          </div>

          <!-- 卡片区 -->
          <div v-if="isLoading" class="loading-tip">加载中...</div>
          <div v-else-if="loadError" class="error-tip">{{ loadError }}</div>
          <div v-else>
            <div class="comic-list">
              <ComicCard
                  v-for="comic in pagedComics"
                  :key="comic.id"
                  :cover="comic.cover"
                  :title="comic.title"
                  :date="comic.date"
                  :desc="comic.desc"
                  :tag="comic.tag"
                  :score="comic.score"
                  @click="goDetail(comic)"
              />
            </div>
            <div v-if="displayTotal > pageSize" class="pagination-wrap">
              <el-pagination
                  v-model:current-page="currentPage"
                  :page-size="pageSize"
                  :total="displayTotal"
                  layout="prev, pager, next, jumper"
              />
            </div>
          </div>
        </section>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, watch } from 'vue'
import { useRouter } from 'vue-router'
import ComicCard from '@/components/comic/ComicCard.vue'
import { getComicList } from '@/api/comicApi.js'
import { listTagsByContentType } from '@/api/tag'
import { toIdString } from '@/js/id'

const router = useRouter()

const rawList = ref([])
const isLoading = ref(false)
const loadError = ref(null)
const currentPage = ref(1)
const pageSize = ref(16)

const fallbackTypes = ['连载', '短篇', '单行本', '完结']
const seriesTypeMap = {
  0: '单行本',
  1: '连载'
}

/* 搜索 */
const keyword = ref('')
const sortFields = [
  { label: '默认排序', value: 'default' },
  { label: '热度', value: 'hot' },
  { label: '浏览量', value: 'views' },
  { label: '发布时间', value: 'date' }
]
const sortBy = ref('default')
const sortOrder = ref('desc')

/* 筛选选项 */
const tags = ref([])
const types = ['连载', '短篇', '单行本', '完结']

const selectedTags = ref([])
const tempSelectedTags = ref([])
const selectedTypes = ref([])
const tempSelectedTypes = ref([])
const showTagMenu = ref(false)
const showTypeMenu = ref(false)

/* 菜单开关 */
const openTagMenu = () => {
  showTagMenu.value = true
  showTypeMenu.value = false
  tempSelectedTags.value = [...selectedTags.value]
}
const openTypeMenu = () => {
  showTypeMenu.value = true
  showTagMenu.value = false
  tempSelectedTypes.value = [...selectedTypes.value]
}

/* 标签操作 */
const toggleTempTag = (tag) => {
  tempSelectedTags.value = tempSelectedTags.value.includes(tag)
      ? tempSelectedTags.value.filter(t => t !== tag)
      : [...tempSelectedTags.value, tag]
}
const confirmTags = () => {
  selectedTags.value = [...tempSelectedTags.value]
  showTagMenu.value = false
  currentPage.value = 1
}
const cancelTags  = () => { tempSelectedTags.value = [...selectedTags.value]; showTagMenu.value = false }
const removeTag   = (tag) => {
  selectedTags.value = selectedTags.value.filter(t => t !== tag)
  currentPage.value = 1
}

/* 类型操作 */
const toggleTempType = (type) => {
  tempSelectedTypes.value = tempSelectedTypes.value.includes(type)
      ? tempSelectedTypes.value.filter(t => t !== type)
      : [...tempSelectedTypes.value, type]
}
const confirmTypes = () => {
  selectedTypes.value = [...tempSelectedTypes.value]
  showTypeMenu.value = false
  currentPage.value = 1
}
const cancelTypes  = () => { tempSelectedTypes.value = [...selectedTypes.value]; showTypeMenu.value = false }
const removeType   = (type) => {
  selectedTypes.value = selectedTypes.value.filter(t => t !== type)
  currentPage.value = 1
}

/* 外部点击关闭 */
const filterRef = ref(null)
const handleClickOutside = (e) => {
  const el = filterRef.value
  if (!el) return
  if (!el.contains(e.target)) {
    showTagMenu.value = false
    showTypeMenu.value = false
  }
}
onMounted(() => document.addEventListener('click', handleClickOutside))
onBeforeUnmount(() => document.removeEventListener('click', handleClickOutside))

/* 列表过滤与排序 */
const splitTags = (value) => {
  if (!value) return []
  if (Array.isArray(value)) return value.filter(Boolean)
  if (typeof value === 'string') {
    return value
        .split(/[,，、\s/]+/)
        .map(tag => tag.trim())
        .filter(Boolean)
  }
  return []
}

const formatDate = (value) => {
  if (!value) return ''
  if (typeof value === 'string') return value.split('T')[0]
  if (value instanceof Date) return value.toISOString().split('T')[0]
  return String(value)
}

const normalizeComic = (item) => {
  if (!item) return null
  const raw = item.raw || item
  const tags = splitTags(raw.tags ?? raw.tagNames ?? raw.tag)
  const typeLabel = seriesTypeMap[item.seriesType] || raw.seriesTypeName || raw.type || ''
  return {
    ...item,
    id: item.id ?? raw.comicId ?? raw.id,
    cover: item.cover || raw.cover || raw.coverUrl || '',
    title: item.title || raw.title || '',
    date: item.date || formatDate(raw.uploadTime ?? raw.updateTime ?? raw.publishTime),
    desc: item.desc || raw.summary || raw.description || '',
    tag: item.tag || (tags[0] || ''),
    tags,
    type: item.type || typeLabel,
    hot: item.hot ?? raw.hot ?? 0,
    views: item.views ?? raw.views ?? 0,
    score: item.score ?? raw.score ?? ''
  }
}

const normalizedList = computed(() =>
    (rawList.value || [])
        .map(normalizeComic)
        .filter(Boolean)
)

const filteredAllComics = computed(() => {
  let result = [...normalizedList.value]

  // 搜索
  if (keyword.value.trim()) {
    const kw = keyword.value.trim().toLowerCase()
    result = result.filter(item =>
        (item.title || '').toLowerCase().includes(kw) ||
        (item.desc || '').toLowerCase().includes(kw)
    )
  }

  // 标签筛选
  if (selectedTags.value.length > 0) {
    result = result.filter(item =>
        Array.isArray(item.tags) && item.tags.some(t => selectedTags.value.includes(t))
    )
  }

  // 类型筛选
  if (selectedTypes.value.length > 0) {
    result = result.filter(item => selectedTypes.value.includes(item.type))
  }

  // 排序
  result.sort((a, b) => {
    let va = 0, vb = 0
    switch (sortBy.value) {
      case 'hot':   va = a.hot || 0; vb = b.hot || 0; break
      case 'views': va = a.views || 0; vb = b.views || 0; break
      case 'date':  va = Date.parse(a.date || '') || 0; vb = Date.parse(b.date || '') || 0; break
      default:      va = a.hot || 0; vb = b.hot || 0; break
    }
    return sortOrder.value === 'asc' ? va - vb : vb - va
  })

  return result
})
const displayTotal = computed(() => filteredAllComics.value.length)
const pagedComics = computed(() => {
  const start = (currentPage.value - 1) * pageSize.value
  return filteredAllComics.value.slice(start, start + pageSize.value)
})

/* 加载数据 */
async function fetchAll() {
  isLoading.value = true
  loadError.value = null
  try {
    const query = { keyword: keyword.value.trim() || undefined }
    const all = []
    const requestPageSize = 100
    let page = 1
    let declaredTotal = 0
    while (true) {
      const { items, total } = await getComicList({
        page,
        pageSize: requestPageSize,
        ...query
      })
      const list = Array.isArray(items) ? items : []
      all.push(...list)
      declaredTotal = Number(total) || all.length
      const reachedEnd = list.length < requestPageSize || all.length >= declaredTotal
      if (reachedEnd || page >= 50) break
      page += 1
    }
    rawList.value = all
  } catch (error) {
    console.error('加载漫画列表失败', error)
    loadError.value = error?.message || '加载失败，请稍后重试'
    rawList.value = []
  } finally {
    isLoading.value = false
  }
}

const CONTENT_TYPE_COMIC = 3

async function fetchTags() {
  try {
    const res = await listTagsByContentType(CONTENT_TYPE_COMIC)
    const list = Array.isArray(res) ? res : []
    const names = []
    const seen = new Set()
    list.forEach((item) => {
      const name = (item && (item.name || item.tagName || item.label || item.code || item.id)) ? String(item.name || item.tagName || item.label || item.code || item.id).trim() : ''
      if (!name || seen.has(name)) return
      seen.add(name)
      names.push(name)
    })
    tags.value = names
  } catch (error) {
    console.warn('加载标签失败，使用默认标签', error)
    if (!tags.value.length) {
      tags.value = ['冒险', '恋爱', '校园', '奇幻', '搞笑', '日常', '热血', '治愈']
    }
  }
}

/* 搜索与重置 */
const handleSearch = () => {
  currentPage.value = 1
  fetchAll()
}
const resetFilters = () => {
  keyword.value = ''
  sortBy.value = 'default'
  sortOrder.value = 'desc'
  selectedTags.value = []
  selectedTypes.value = []
  tempSelectedTags.value = []
  tempSelectedTypes.value = []
  showTagMenu.value = false
  showTypeMenu.value = false
  fetchAll()
}

/* 路由跳转 */
const goDetail = (comic) => {
  const normalizedId = toIdString(comic.id)
  const title = comic.title || ''
  if (normalizedId) {
    router.push({ name: 'ComicDetail', params: { id: normalizedId }, query: { title } })
  }
}

watch([sortBy, sortOrder], () => {
  currentPage.value = 1
})
watch(pageSize, () => {
  currentPage.value = 1
})
watch(displayTotal, (count) => {
  const maxPage = Math.max(1, Math.ceil(count / pageSize.value))
  if (currentPage.value > maxPage) currentPage.value = maxPage
})
onMounted(() => {
  fetchAll()
  fetchTags()
})
</script>

<style scoped>
* { margin: 0; padding: 0; }
h2 { margin: 5px 0; color: #333; }

.comic-page { max-width: 100%; margin: 0 auto; padding: 0 20px; }

/* 公共模块样式 */
.module-box {
  margin-top: 10px;
  background: #fff;
  padding: 10px;
  border-radius: 8px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, .1);
}

.content-section { margin-bottom: 20px; }
.section-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 10px; }
.page-title { font-size: 22px; font-weight: 700; }

/* 筛选区 */
.filter-section { display: flex; flex-direction: column; gap: 10px; margin-bottom: 10px; }
.search-row { display: flex; gap: 8px; align-items: center; }
.search-input { flex: 1; padding: 6px 10px; border: 1px solid #ccc; border-radius: 4px; max-width: 260px; min-width: 160px; }

.filter-row { display: flex; justify-content: space-between; align-items: center; gap: 15px; }

.sort-buttons { display: flex; align-items: center; gap: 8px; }
.sort-buttons span { font-size: 14px; margin-right: 6px; }
.sort-buttons button { padding: 4px 10px; border: 1px solid #ccc; border-radius: 6px; background: #fff; cursor: pointer; transition: transform .3s; }
.sort-buttons button:hover { transform: scale(1.05); background: #f0f0f0; }
.sort-buttons button.active { background: #1f2933; color: #fff; border-color: #1f2933; }

.tag-selector, .type-selector { flex: 1; }
.selected-tags, .selected-types { display: flex; align-items: center; gap: 8px; }
.add-tag-btn, .add-type-btn { padding: 4px 10px; border: 1px solid #333; border-radius: 6px; background: #fff; cursor: pointer; transition: transform .3s; }
.add-tag-btn:hover, .add-type-btn:hover { transform: scale(1.05); background: #f0f0f0; }

.tag { display: inline-flex; align-items: center; padding: 4px 8px; border: 1px solid #333; border-radius: 6px; background: #fff; font-size: 13px; }
.remove-tag { margin-left: 4px; cursor: pointer; }

.expand-panel { margin: 15px 0; padding: 15px; background: #f5f5f5; border-radius: 6px; }
.expand-section { margin-bottom: 15px; }
.expand-section h4 { font-size: 14px; margin-bottom: 8px; }
.options { display: flex; flex-wrap: wrap; gap: 10px; margin-bottom: 10px; }
.options button { padding: 4px 10px; border: 1px solid #ccc; border-radius: 6px; background: #fff; cursor: pointer; transition: transform .3s; }
.options button:hover { transform: scale(1.05); background: #f0f0f0; }
.options button.active { background: #1f2933; color: #fff; border-color: #1f2933; }

.actions { display: flex; gap: 10px; }
.confirm-btn, .cancel-btn, .reset-btn { padding: 4px 12px; border: 1px solid #999; border-radius: 6px; background: #fff; cursor: pointer; transition: .2s; }
.confirm-btn:hover { background: #1f2933; color: #fff; border-color: #1f2933; }
.cancel-btn:hover, .reset-btn:hover { background: #f0f0f0; }

/* 卡片区 */
.comic-list { display: grid; grid-template-columns: repeat(4, 1fr); gap: 15px; }
@media (max-width: 1200px) { .comic-list { grid-template-columns: repeat(3, 1fr); } }
@media (max-width: 820px) { .comic-list { grid-template-columns: repeat(2, 1fr); } }

.pagination-wrap { margin-top: 20px; display: flex; justify-content: center; }

.center-container { margin-top: 20px; margin: 0 auto; max-width: 1600px; min-width: 1200px; }
@media (max-width: 1200px) { .center-container { min-width: auto; } }
</style>
