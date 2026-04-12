<!-- src/views/AnimeList.vue -->
<template>
  <div class="anime-page page-wrapper">
    <div class="center-container page-wrapper">
      <div class="module-box page-wrapper">
        <!-- 所有番剧模块 -->
        <section class="content-section">
          <div class="section-header">
            <h3 class="page-title">所有番剧</h3>
          </div>

          <!-- 筛选区 -->
          <div class="filter-section" ref="filterRef">
            <!-- 第一层：搜索框 -->
            <div class="search-row">
              <input
                  type="text"
                  v-model="keyword"
                  class="search-input"
                  placeholder="请输入关键词搜索..."
                  @keyup.enter="handleSearch"
              />
              <button class="confirm-btn" type="button" @click="handleSearch">搜索</button>
              <button class="reset-btn" type="button" @click="resetFilters">重置</button>
            </div>

            <!-- 第二层：筛选与排序 -->
            <div class="filter-row">
              <!-- 标签选择 -->
              <div class="tag-selector">
                <div class="selected-tags">
                  <button type="button" class="add-tag-btn" @click.stop="openTagMenu">标签 ▾</button>
                  <span class="tag" v-for="chip in selectedTagChips" :key="chip.key">
                    {{ chip.label }}
                    <span class="remove-tag" @click="removeTag(chip.key)">×</span>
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
                <button type="button" :class="{ active: sortOrder === 'asc' }"  @click="sortOrder = 'asc'">升序</button>
                <button type="button" :class="{ active: sortOrder === 'desc' }" @click="sortOrder = 'desc'">降序</button>
                <button type="button" class="reset-btn" @click="resetFilters">重置</button>
              </div>
            </div>

            <!-- 展开区域（根节点阻止冒泡，避免被外层“点外部关闭”误关） -->
            <div v-show="showTagMenu || showTypeMenu" class="expand-panel" @click.stop>
              <!-- 标签选择 -->
              <div v-show="showTagMenu" class="expand-section">
                <h4>选择标签</h4>
                <div class="options">
                  <button
                      v-for="tag in tagOptions"
                      :key="`tag-${tag.key || tagLabel(tag)}`"
                      type="button"
                      :class="{ active: tempSelectedTagKeySet.has(tag.key ?? createTagKey(tag)) }"
                      @click.stop="toggleTempTag(tag)"
                  >
                    {{ tagLabel(tag) }}
                  </button>
                </div>
                <div class="actions">
                  <button class="confirm-btn" type="button" @click.stop="confirmTags">确认</button>
                  <button class="cancel-btn"  type="button" @click.stop="cancelTags">取消</button>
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
                  <button class="cancel-btn"  type="button" @click.stop="cancelTypes">取消</button>
                </div>
              </div>
            </div>
          </div>

          <!-- 卡片区 -->
          <div v-if="isLoading" class="loading-tip">加载中...</div>
          <div v-else-if="loadError" class="error-tip">{{ loadError }}</div>
          <div v-else class="anime-list">
            <AnimeCard
                v-for="anime in pagedAnime"
                :key="anime.id"
                :cover="anime.cover"
                :title="anime.title"
                :date="anime.date"
                :region="anime.region"
                :desc="anime.desc"
                :tag="anime.tag"
                :score="anime.score"
                @click="goDetail(anime.id)"
            />
          </div>
          <div v-if="!loadError && displayTotal > pageSize" class="pagination-wrap">
            <el-pagination
              v-model:current-page="currentPage"
              :page-size="pageSize"
              :total="displayTotal"
              layout="prev, pager, next, jumper"
            />
          </div>
        </section>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, watch } from 'vue'
import { useRouter } from 'vue-router'
import AnimeCard from '@/components/anime/AnimeCard.vue'
import { getAnimeList } from '@/api/animeApi.js'
import { listTagsByContentType } from '@/api/tag.js'
import { ElMessage } from 'element-plus'

const router = useRouter()
const normalizeAnimeId = (value) => {
  const text = String(value ?? '').trim()
  return /^\d+$/.test(text) && text !== '0' ? text : ''
}

/* ---------------- 列表数据：用 animeApi.js 的 allAnimeData ---------------- */
const rawList = ref([])
const isLoading = ref(false)
const loadError = ref(null)
const currentPage = ref(1)
const pageSize = ref(20)


/* 工具：把“单值或分隔的字符串”转成数组 */
const splitMultiValue = (value = '') =>
    String(value)
        .split(/[\s,，、/]+/)
        .map(v => v.trim())
        .filter(Boolean)

const fallbackTypes = ['TV', 'OVA', '剧场版', '短篇']

/* ---------------- 标签：选项、选中项、名称映射 ---------------- */
const CONTENT_TYPE_ANIME = 1
const tagOptions = ref([])
const selectedTagItems = ref([])
const tempSelectedTagItems = ref([])
const tagNameMap = ref(new Map())

const createTagKey = (tag) => {
  if (!tag) return null
  const id = tag.id
  if (id !== undefined && id !== null && `${id}` !== '') {
    return `id:${String(id)}`
  }
  const name = typeof tag.name === 'string' ? tag.name.trim() : ''
  if (name) {
    return `name:${name.toLowerCase()}`
  }
  return null
}

const normalizeTagOption = (input) => {
  if (input == null) return null
  if (typeof input === 'string') {
    const name = input.trim()
    if (!name) return null
    const normalized = { id: null, name }
    const key = createTagKey(normalized)
    return key ? { ...normalized, key } : null
  }
  if (typeof input === 'number') {
    const normalized = { id: input, name: '' }
    const key = createTagKey(normalized)
    return key ? { ...normalized, key } : null
  }
  if (typeof input === 'object') {
    let idValue = input.id ?? input.tagId ?? input.value ?? null
    if (typeof idValue === 'string') {
      idValue = idValue.trim()
      if (!idValue) idValue = null
    }
    const rawName = input.name ?? input.tagName ?? input.label ?? input.title ?? input.text ?? ''
    const name = typeof rawName === 'string' ? rawName.trim() : ''
    const normalized = { id: idValue ?? null, name }
    const key = createTagKey(normalized)
    if (!key && name) {
      const nameOnly = { id: null, name }
      const nameKey = createTagKey(nameOnly)
      return nameKey ? { ...nameOnly, key: nameKey } : null
    }
    return key ? { ...normalized, key } : null
  }
  return null
}

const updateTagNameMap = (entries = []) => {
  if (!entries || entries.length === 0) return
  const next = new Map(tagNameMap.value)
  entries.forEach(entry => {
    const normalized = normalizeTagOption(entry)
    if (!normalized) return
    if (normalized.id !== null && normalized.id !== undefined && normalized.name) {
      next.set(String(normalized.id), normalized.name)
    }
  })
  tagNameMap.value = next
}

const syncSelectedTagNames = () => {
  if (!selectedTagItems.value.length) return
  const nameDict = tagNameMap.value
  let changed = false
  const updated = selectedTagItems.value.map(item => {
    if (item.id !== null && item.id !== undefined) {
      const mapped = nameDict.get(String(item.id))
      if (mapped && mapped !== item.name) {
        changed = true
        return { ...item, name: mapped }
      }
    }
    return item
  })
  if (changed) {
    selectedTagItems.value = updated
  }
}

const tagLabel = (tag) => {
  if (!tag) return ''
  if (tag.name) return tag.name
  if (tag.id !== null && tag.id !== undefined) {
    const mapped = tagNameMap.value.get(String(tag.id))
    if (mapped) return mapped
    return String(tag.id)
  }
  return ''
}

const selectedTagChips = computed(() => {
  return selectedTagItems.value
      .map(item => ({ key: item.key ?? createTagKey(item), label: tagLabel(item) }))
      .filter(chip => chip.key && chip.label)
})

const selectedTagIds = computed(() => {
  const ids = []
  const seen = new Set()
  selectedTagItems.value.forEach(item => {
    if (item.id === null || item.id === undefined || `${item.id}` === '') return
    const key = String(item.id)
    if (seen.has(key)) return
    seen.add(key)
    ids.push(item.id)
  })
  return ids
})

const selectedTagNames = computed(() => {
  const names = []
  const seen = new Set()
  selectedTagItems.value.forEach(item => {
    const label = tagLabel(item)
    if (!label) return
    const trimmed = label.trim()
    if (!trimmed || seen.has(trimmed)) return
    seen.add(trimmed)
    names.push(trimmed)
  })
  return names
})

const tempSelectedTagKeySet = computed(() => new Set(tempSelectedTagItems.value.map(item => item.key ?? createTagKey(item)).filter(Boolean)))

/* 统一归一化，确保筛选字段完整可用 */
const normalizedList = computed(() =>
    (rawList.value || []).map((it, idx) => {
      // tags 归一化：tags[] + tag 合并去重
      const tagObjectNames = Array.isArray(it.tagObjects)
          ? it.tagObjects.map(tag => typeof tag?.name === 'string' ? tag.name.trim() : '').filter(Boolean)
          : []
      const tagsArr = [...new Set([
        ...tagObjectNames,
        ...(splitMultiValue(it.tags)),
        ...(splitMultiValue(it.tag)),
      ])]
      // type 归一化：取首个，否则兜底
      const typeArr = splitMultiValue(it.type)
      const typeVal = typeArr[0] ?? fallbackTypes[idx % fallbackTypes.length]
      // 日期排序值
      const dateValue = Number.isFinite(it._dateValue)
          ? it._dateValue
          : (Date.parse(it.date || '') || 0)

      return {
        ...it,
        tags: tagsArr,
        tag: tagsArr[0] ?? it.tag ?? '',
        type: typeVal,
        hot: Number(it.hot) || 0,
        views: Number(it.views) || 0,
        _dateValue: dateValue
      }
    })
)

/* ---------------- 搜索 + 排序 ---------------- */
const keyword = ref("")
const sortFields = [
  { label: "默认排序", value: "default" },
  { label: "热度", value: "hot" },
  { label: "播放量", value: "views" },
  { label: "首播时间", value: "date" }
]
const sortBy = ref("default")
const sortOrder = ref("desc")

/* ---------------- 筛选：标签 / 类型 ---------------- */
const types = ["TV", "OVA", "剧场版", "短篇"]

const selectedTypes = ref([])
const tempSelectedTypes = ref([])

const showTagMenu = ref(false)
const showTypeMenu = ref(false)

/* 仅打开，不切换，避免“刚打开就被点外部关闭” */
const openTagMenu = () => {
  showTagMenu.value = true
  showTypeMenu.value = false
  tempSelectedTagItems.value = selectedTagItems.value.map(item => ({ ...item }))
}
const openTypeMenu = () => {
  showTypeMenu.value = true
  showTagMenu.value = false
  tempSelectedTypes.value = [...selectedTypes.value]
}

/* 标签操作 */
const toggleTempTag = (tag) => {
  const normalized = normalizeTagOption(tag)
  if (!normalized) return
  const key = normalized.key ?? createTagKey(normalized)
  if (!key) return
  if (tempSelectedTagKeySet.value.has(key)) {
    tempSelectedTagItems.value = tempSelectedTagItems.value.filter(item => (item.key ?? createTagKey(item)) !== key)
  } else {
    const withoutCurrent = tempSelectedTagItems.value.filter(item => (item.key ?? createTagKey(item)) !== key)
    tempSelectedTagItems.value = [...withoutCurrent, normalized]
  }
}
const confirmTags = () => {
  selectedTagItems.value = tempSelectedTagItems.value.map(item => ({ ...item }))
  showTagMenu.value = false
  updateTagNameMap(selectedTagItems.value)
  syncSelectedTagNames()
  handleSearch()
}
const cancelTags  = () => {
  tempSelectedTagItems.value = selectedTagItems.value.map(item => ({ ...item }))
  showTagMenu.value = false
}
const removeTag   = (key) => {
  const predicate = (item) => (item.key ?? createTagKey(item)) !== key
  selectedTagItems.value = selectedTagItems.value.filter(predicate)
  tempSelectedTagItems.value = tempSelectedTagItems.value.filter(predicate)
  handleSearch()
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

/* 点外部关闭（用冒泡阶段 click，更稳定） */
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

/* ---------------- 列表过滤 + 排序 ---------------- */
const filteredAllAnime = computed(() => {
  let result = [...normalizedList.value]

  // 搜索
  if (keyword.value.trim()) {
    const kw = keyword.value.trim().toLowerCase()
    result = result.filter(item => {
      const title = (item.title || '').toLowerCase()
      const originalTitle = (item.originalTitle || '').toLowerCase()
      const desc = (item.summary || '').toLowerCase()
      return title.includes(kw) || originalTitle.includes(kw) || desc.includes(kw)
    })
  }

  // 标签
  if (selectedTagNames.value.length > 0) {
    result = result.filter(item => {
      const nameSet = new Set()
      if (Array.isArray(item.tags)) {
        item.tags.forEach(name => {
          if (typeof name === 'string' && name.trim()) {
            nameSet.add(name.trim())
          }
        })
      }
      if (typeof item.tag === 'string' && item.tag.trim()) {
        nameSet.add(item.tag.trim())
      }
      if (Array.isArray(item.tagObjects)) {
        item.tagObjects.forEach(tag => {
          const name = typeof tag?.name === 'string' ? tag.name.trim() : ''
          if (name) nameSet.add(name)
        })
      }
      if (nameSet.size === 0) return false
      return selectedTagNames.value.some(name => nameSet.has(name))
    })
  }

  // 类型
  if (selectedTypes.value.length > 0) {
    result = result.filter(item => selectedTypes.value.includes(item.type))
  }

  // 排序
  result.sort((a, b) => {
    let va = 0, vb = 0
    switch (sortBy.value) {
      case 'hot':   va = a.hot;        vb = b.hot;        break
      case 'views': va = a.views;      vb = b.views;      break
      case 'date':  va = a._dateValue; vb = b._dateValue; break
      default:      va = a.hot;        vb = b.hot;        break
    }
    return sortOrder.value === 'asc' ? va - vb : vb - va
  })

  return result
})
const displayTotal = computed(() => filteredAllAnime.value.length)
const pagedAnime = computed(() => {
  const start = (currentPage.value - 1) * pageSize.value
  return filteredAllAnime.value.slice(start, start + pageSize.value)
})

/* 路由跳转 */
const goDetail = (id) => {
  const normalizedId = normalizeAnimeId(id)
  if (!normalizedId) {
    ElMessage.warning('番剧ID无效，无法跳转')
    return
  }
  router.push(`/anime/${normalizedId}`)
}

/* 重置 */
const resetFilters = () => {
  keyword.value = ""
  sortBy.value = "default"
  sortOrder.value = "desc"
  selectedTagItems.value = []
  selectedTypes.value = []
  tempSelectedTagItems.value = []
  tempSelectedTypes.value = []
  showTagMenu.value = false
  showTypeMenu.value = false
  handleSearch()
}
const handleSearch = () => {
  currentPage.value = 1
  fetchAll()
}
async function fetchAll() {
  isLoading.value = true
  loadError.value = null
  try {
    const query = {
      kw: keyword.value.trim() || undefined,
      tagIds: selectedTagIds.value,
      tagNames: selectedTagNames.value,
    }
    const all = []
    const requestPageSize = 100
    let page = 1
    let declaredTotal = 0

    while (true) {
      const res = await getAnimeList({
        ...query,
        page,
        pageSize: requestPageSize,
      })
      const list = Array.isArray(res?.items) ? res.items : []
      all.push(...list)
      declaredTotal = Number(res?.total) || all.length
      const reachedEnd = list.length < requestPageSize || all.length >= declaredTotal
      if (reachedEnd || page >= 50) break
      page += 1
    }

    rawList.value = all
    const tagEntries = []
    all.forEach(item => {
      if (Array.isArray(item?.tagObjects)) {
        tagEntries.push(...item.tagObjects)
      }
    })
    updateTagNameMap(tagEntries)
    syncSelectedTagNames()
  } catch (error) {
    console.error('Failed to load anime list', error)
    loadError.value = error?.message || '加载数据失败，请稍后重试'
    rawList.value = []
  } finally {
    isLoading.value = false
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

async function fetchTagOptions() {
  try {
    const list = await listTagsByContentType(CONTENT_TYPE_ANIME)
    const options = Array.isArray(list) ? list.map(normalizeTagOption).filter(Boolean) : []
    tagOptions.value = options
    updateTagNameMap(options)
    syncSelectedTagNames()
  } catch (error) {
    console.warn('加载标签列表失败', error)
    tagOptions.value = []
  }
}


onMounted(() => {
  fetchTagOptions()
  fetchAll()
})
</script>

<style scoped>
*{ margin:0; padding:0; }
h2{ margin:5px 0; color:#333; }

.anime-page { max-width:100%; margin:0 auto; padding:0 20px; }

/* 公共模块样式 */
.module-box { margin-top:10px; background:#fff; padding:10px; border-radius:8px; box-shadow:0 4px 12px rgba(0,0,0,.1); }

.content-section { margin-bottom:20px; }
.section-header { display:flex; justify-content:space-between; align-items:center; margin-bottom:10px; }
.page-title { font-size:22px; font-weight:700; }
.more-btn { background:#fff; color:#333; border:1px solid #ccc; border-radius:999px; padding:6px 16px; font-size:14px; cursor:pointer; transition:.2s; }
.more-btn:hover { background:#f0f0f0; border-color:#999; transform:scale(1.05); }

/* 筛选区整体 */
.filter-section { display:flex; flex-direction:column; gap:10px; margin-bottom:10px; }

/* 第一层：搜索框 */
.search-row { display:flex; gap:8px; align-items:center; }
.search-input { flex:1; padding:6px 10px; border:1px solid #ccc; border-radius:4px; max-width:260px; min-width:160px; }

/* 第二层：筛选行 */
.filter-row { display:flex; justify-content:space-between; align-items:center; gap:15px; }

/* 排序按钮 */
.sort-buttons { display:flex; align-items:center; gap:8px; }
.sort-buttons span { font-size:14px; margin-right:6px; }
.sort-buttons button { padding:4px 10px; border:1px solid #ccc; border-radius:6px; background:#fff; cursor:pointer; transition:transform .3s; }
.sort-buttons button:hover { transform:scale(1.05); background:#f0f0f0; }
.sort-buttons button.active {   background: #1f2933;
  color: #fff;
  border-color: #1f2933; }

/* 标签 / 类型选择器 */
.tag-selector, .type-selector { flex:1; }
.selected-tags, .selected-types { display:flex; align-items:center; gap:8px; }
.add-tag-btn, .add-type-btn { padding:4px 10px; border:1px solid #333; border-radius:6px; background:#fff; cursor:pointer; transition:transform .3s; }
.add-tag-btn:hover, .add-type-btn:hover { transform:scale(1.05); background:#f0f0f0; }

.tag { display:inline-flex; align-items:center; padding:4px 8px; border:1px solid #333; border-radius:6px; background:#fff; font-size:13px; }
.remove-tag { margin-left:4px; cursor:pointer; }

/* 展开区域 */
.expand-panel { margin:15px 0; padding:15px; background:#f5f5f5; border-radius:6px; }
.expand-section { margin-bottom:15px; }
.expand-section h4 { font-size:14px; margin-bottom:8px; }
.options { display:flex; flex-wrap:wrap; gap:10px; margin-bottom:10px; }
.options button { padding:4px 10px; border:1px solid #ccc; border-radius:6px; background:#fff; cursor:pointer; transition:transform .3s; }
.options button:hover{ transform:scale(1.05); background:#f0f0f0; }
.options button.active {
  background: #1f2933;
  color: #fff;
  border-color: #1f2933; }

.actions { display:flex; gap:10px; }
.confirm-btn, .cancel-btn, .reset-btn { padding:4px 12px; border:1px solid #999; border-radius:6px; background:#fff; cursor:pointer; transition:.2s; }
.confirm-btn:hover {
  background: #1f2933;
  color: #fff;
  border-color: #1f2933;
}
.cancel-btn:hover, .reset-btn:hover { background:#f0f0f0; }

/* 卡片区 */
.anime-list { display:grid; grid-template-columns:repeat(4, 1fr); gap:15px; }
@media (max-width:1200px){ .anime-list { grid-template-columns:repeat(3,1fr); } }
@media (max-width:820px){ .anime-list { grid-template-columns:repeat(2,1fr); } }

/* 容器宽度（可按需保留/删除） */
.center-container { margin-top:20px; margin:0 auto; max-width:1600px; min-width:1200px; }
@media (max-width:1200px){ .center-container { min-width:auto; } }

.pagination-wrap { margin-top:16px; display:flex; justify-content:center; }
</style>
