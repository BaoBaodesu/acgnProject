<template>
  <el-dialog
    :model-value="visible"
    title="关联内容管理"
    width="640px"
    class="content-relation-dialog"
    destroy-on-close
    @update:model-value="$emit('update:visible', $event)"
  >
    <el-tabs v-model="activeTab">
      <el-tab-pane
        v-for="t in linkableTypes"
        :key="t"
        :label="typeLabel[t]"
        :name="String(t)"
      >
        <div class="relation-section">
          <div class="relation-tip">
            每种类型最多关联 1 个，可同时关联多种类型。
          </div>

          <div v-if="currentRelations[t]" class="linked-item">
            <div class="linked-info">
              <el-image
                v-if="currentRelations[t].cover_url"
                :src="toAbsUrl(currentRelations[t].cover_url)"
                fit="cover"
                class="linked-cover"
              />
              <span class="linked-title">{{ currentRelations[t].title }}</span>
              <span class="linked-id">ID: {{ currentRelations[t].target_id }}</span>
            </div>
            <el-button type="danger" size="small" @click="handleRemove(t)">
              取消关联
            </el-button>
          </div>
          <div v-else class="no-link">暂无关联</div>

          <div class="search-area">
            <div class="search-bar">
              <el-input
                v-model="searchState[t].keyword"
                :placeholder="`搜索${typeLabel[t]}标题...`"
                size="small"
                clearable
                @keyup.enter.native="doSearch(t)"
                style="max-width: 260px"
              />
              <el-button size="small" type="primary" @click="doSearch(t)">搜索</el-button>
            </div>

            <div class="result-grid">
              <div
                v-for="item in searchState[t].items"
                :key="item.id"
                class="result-card"
                :class="{ 'is-selected': selectedTarget[t]?.id === item.id }"
                @click="selectedTarget[t] = item"
              >
                <el-image
                  :src="toAbsUrl(item.coverUrl)"
                  fit="cover"
                  class="result-cover"
                >
                  <template #error>
                    <div class="result-cover placeholder">无封面</div>
                  </template>
                </el-image>
                <div class="result-title" :title="item.title">{{ item.title }}</div>
                <div class="result-id">ID: {{ item.id }}</div>
              </div>
              <div v-if="!searchState[t].items.length && !searchState[t].loading" class="no-link">
                暂无数据，请输入关键词搜索
              </div>
            </div>

            <div class="actions">
              <el-button
                type="primary"
                size="default"
                :disabled="!selectedTarget[t]"
                @click="handleSet(t)"
              >
                确认关联
              </el-button>
            </div>

            <div v-if="searchState[t].total > searchState[t].pageSize" class="pager-wrap">
              <el-pagination
                background
                layout="prev, pager, next"
                :current-page="searchState[t].pageNo"
                :page-size="searchState[t].pageSize"
                :total="searchState[t].total"
                @current-change="(page) => handlePageChange(t, page)"
              />
            </div>
          </div>
        </div>
      </el-tab-pane>

      <el-tab-pane v-if="isAlbum" label="关联艺人" name="artists">
        <div class="relation-section">
          <div v-if="relatedArtists.length" class="artist-list">
            <div v-for="artist in relatedArtists" :key="artist.id" class="artist-item">
              <el-avatar :src="toAbsUrl(artist.avatar)" :size="36" />
              <span class="artist-name">{{ artist.name }}</span>
              <el-button type="danger" size="small" @click="handleRemoveArtist(artist.id)">
                移除
              </el-button>
            </div>
          </div>
          <div v-else class="no-link">暂无关联艺人</div>

          <div class="search-area">
            <el-select
              v-model="selectedArtist"
              filterable
              remote
              clearable
              :remote-method="handleSearchArtist"
              :loading="artistSearching"
              placeholder="搜索艺人名称..."
              style="width: 100%"
              value-key="id"
            >
              <el-option
                v-for="item in artistSearchResults"
                :key="item.id"
                :label="item.name"
                :value="item"
              >
                <div style="display: flex; align-items: center; gap: 8px">
                  <el-avatar :src="toAbsUrl(item.avatarUrl || item.avatar)" :size="24" />
                  <span>{{ item.name }}</span>
                </div>
              </el-option>
            </el-select>
            <el-button
              type="primary"
              size="default"
              :disabled="!selectedArtist"
              @click="handleAddArtist"
              style="margin-top: 8px"
            >
              添加艺人
            </el-button>
          </div>
        </div>
      </el-tab-pane>
    </el-tabs>
  </el-dialog>
</template>

<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import {
  adminAddAlbumArtist,
  adminGetAlbumArtists,
  adminRemoveAlbumArtist,
  CONTENT_TYPE,
  CONTENT_TYPE_LABEL,
  getContentRelations,
  LINKABLE_TYPES,
  removeContentRelation,
  searchContent,
  searchPerson,
  setContentRelation,
} from '@/api/contentRelationApi'
import { BASE_URL } from '@/api/request'

const props = defineProps({
  visible: { type: Boolean, default: false },
  contentId: { type: [String, Number], required: true },
  contentType: { type: Number, required: true },
})

defineEmits(['update:visible'])

const typeLabel = CONTENT_TYPE_LABEL
const isAlbum = computed(() => props.contentType === CONTENT_TYPE.ALBUM)
const linkableTypes = computed(() => LINKABLE_TYPES[props.contentType] || [])
const activeTab = ref('')

const currentRelations = reactive({})
const selectedTarget = reactive({})

// 每个目标类型的搜索分页状态
const searchState = reactive({})

const relatedArtists = ref([])
const selectedArtist = ref(null)
const artistSearchResults = ref([])
const artistSearching = ref(false)

function toAbsUrl(url) {
  if (!url) return ''
  if (/^https?:\/\//i.test(url)) return url
  return url.startsWith('/') ? `${BASE_URL}${url}` : `${BASE_URL}/${url}`
}

function extractErrorMessage(error) {
  const raw = error?.response?.data?.message || error?.message || ''
  if (!raw) return ''
  if (raw.includes('不允许建立该类型关联')) return '该类型之间不允许建立关联'
  if (raw.includes('源内容不存在')) return '源内容不存在，无法关联'
  if (raw.includes('目标内容不存在')) return '目标内容不存在，无法关联'
  if (raw.includes('源内容类型不匹配')) return '源内容类型与当前模块不匹配'
  if (raw.includes('目标内容类型不匹配')) return '目标内容类型不匹配'
  if (raw.includes('关联参数不能为空')) return '关联参数不完整'
  if (raw.includes('不允许关联自身内容')) return '不能关联自身内容'
  return raw
}

async function loadRelations() {
  if (!props.contentId) return
  try {
    const res = await getContentRelations(props.contentId)
    const list = res?.data || res || []
    Object.keys(currentRelations).forEach((key) => delete currentRelations[key])
    if (Array.isArray(list)) {
      list.forEach((item) => {
        currentRelations[item.target_type] = item
      })
    }
  } catch (e) {
    console.error('加载关联内容失败', e)
  }
}

async function loadArtists() {
  if (!isAlbum.value || !props.contentId) return
  try {
    const res = await adminGetAlbumArtists(props.contentId)
    relatedArtists.value = res?.data || res || []
  } catch (e) {
    console.error('加载关联艺人失败', e)
  }
}

function ensureSearchState(targetType) {
  if (!searchState[targetType]) {
    searchState[targetType] = {
      keyword: '',
      pageNo: 1,
      pageSize: 8,
      total: 0,
      items: [],
      loading: false,
    }
  }
  return searchState[targetType]
}

async function fetchPage(targetType, resetPage = false) {
  const state = ensureSearchState(targetType)
  if (resetPage) {
    state.pageNo = 1
  }
  state.loading = true
  try {
    const res = await searchContent(state.keyword || '', targetType, state.pageNo, state.pageSize)
    const data = res?.data || res || {}
    state.items = Array.isArray(data.items) ? data.items : (Array.isArray(data) ? data : [])
    state.total = Number(data.total || state.items.length || 0)
  } catch (e) {
    state.items = []
    state.total = 0
  } finally {
    state.loading = false
  }
}

function doSearch(targetType) {
  fetchPage(targetType, true)
}

function handlePageChange(targetType, page) {
  const state = ensureSearchState(targetType)
  state.pageNo = page
  fetchPage(targetType, false)
}

async function handleSet(targetType) {
  const target = selectedTarget[targetType]
  if (!target) return
  try {
    await setContentRelation(props.contentId, props.contentType, target.id, targetType)
    ElMessage.success('关联成功')
    selectedTarget[targetType] = null
    const state = ensureSearchState(targetType)
    state.items = []
    state.total = 0
    await loadRelations()
  } catch (e) {
    ElMessage.error(extractErrorMessage(e) || '关联失败')
  }
}

async function handleRemove(targetType) {
  try {
    await removeContentRelation(props.contentId, props.contentType, targetType)
    ElMessage.success('已取消关联')
    await loadRelations()
  } catch (e) {
    ElMessage.error(extractErrorMessage(e) || '取消关联失败')
  }
}

async function handleSearchArtist(query) {
  if (!query || query.length < 1) {
    artistSearchResults.value = []
    return
  }
  artistSearching.value = true
  try {
    const res = await searchPerson(query)
    const data = res?.data || res || {}
    artistSearchResults.value = data?.items || data || []
  } catch (e) {
    artistSearchResults.value = []
  } finally {
    artistSearching.value = false
  }
}

async function handleAddArtist() {
  if (!selectedArtist.value) return
  try {
    await adminAddAlbumArtist(props.contentId, selectedArtist.value.id)
    ElMessage.success('已添加关联艺人')
    selectedArtist.value = null
    artistSearchResults.value = []
    await loadArtists()
  } catch (e) {
    ElMessage.error(extractErrorMessage(e) || '添加艺人失败')
  }
}

async function handleRemoveArtist(personId) {
  try {
    await adminRemoveAlbumArtist(props.contentId, personId)
    ElMessage.success('已移除关联艺人')
    await loadArtists()
  } catch (e) {
    ElMessage.error(extractErrorMessage(e) || '移除艺人失败')
  }
}

watch(
  () => props.visible,
  (val) => {
    if (val) {
      const types = linkableTypes.value
      activeTab.value = types.length ? String(types[0]) : (isAlbum.value ? 'artists' : '')
      types.forEach((t) => ensureSearchState(t))
      loadRelations()
      if (isAlbum.value) loadArtists()
      if (types.length) {
        fetchPage(types[0], true)
      }
    }
  },
)

// 切换 Tab 时，如果当前类型还没有加载过数据，则自动加载第一页
watch(
  () => activeTab.value,
  (tab) => {
    if (!tab) return
    const type = Number(tab)
    if (!type || !linkableTypes.value.includes(type)) return
    const state = ensureSearchState(type)
    if (!state.items.length && !state.loading) {
      fetchPage(type, true)
    }
  },
)
</script>

<style scoped>
.relation-section {
  min-height: 120px;
}

.relation-tip {
  margin-bottom: 10px;
  padding: 8px 10px;
  border-radius: 8px;
  background: #f0f9ff;
  border: 1px solid #bae6fd;
  color: #0369a1;
  font-size: 12px;
}

.linked-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 12px;
  background: #f5f7fa;
  border-radius: 8px;
  margin-bottom: 12px;
}

.linked-info {
  display: flex;
  align-items: center;
  gap: 10px;
}

.linked-cover {
  width: 48px;
  height: 48px;
  border-radius: 6px;
  object-fit: cover;
}

.linked-title {
  font-weight: 600;
  font-size: 14px;
}

.linked-id {
  color: #999;
  font-size: 12px;
}

.no-link {
  color: #999;
  font-size: 13px;
  padding: 12px 0;
}

.search-area {
  margin-top: 8px;
}

.search-bar {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
}

.result-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(120px, 1fr));
  gap: 12px;
}

.result-card {
  border-radius: 8px;
  border: 1px solid #e5e7eb;
  padding: 8px;
  cursor: pointer;
  transition: all 0.15s ease;
  background: #fff;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.result-card:hover {
  box-shadow: 0 4px 12px rgba(15, 23, 42, 0.08);
  border-color: #93c5fd;
}

.result-card.is-selected {
  border-color: #3b82f6;
  box-shadow: 0 0 0 1px rgba(59, 130, 246, 0.4);
}

.result-cover {
  width: 100%;
  aspect-ratio: 1 / 1;
  border-radius: 6px;
  object-fit: cover;
  background: #f3f4f6;
}

.result-cover.placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  color: #9ca3af;
  font-size: 12px;
}

.result-title {
  font-size: 13px;
  font-weight: 500;
  color: #111827;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.result-id {
  font-size: 12px;
  color: #9ca3af;
}

.actions {
  margin-top: 10px;
}

.pager-wrap {
  margin-top: 8px;
  text-align: right;
}

.artist-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-bottom: 12px;
}

.artist-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 6px 12px;
  background: #f5f7fa;
  border-radius: 8px;
}

.artist-name {
  flex: 1;
  font-size: 14px;
  font-weight: 500;
}

.content-relation-dialog :deep(.el-dialog__body) {
  max-height: 70vh;
  overflow-y: auto;
  overflow-x: hidden;
}
</style>
