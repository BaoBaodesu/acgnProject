<template>
  <div>
    <el-button type="primary" @click="openDialog">
      {{ (props.displaySelectedTitle && !props.multiSelect && selectedAnime) ? selectedAnime.title : props.buttonText }}
    </el-button>

    <el-dialog
      v-model="visible"
      width="880px"
      :show-close="false"
      :close-on-click-modal="true"
      :before-close="handleBeforeClose"
      @closed="onClosed"
    >
      <template #header>
        <div class="dialog-header">
          <h3>关联番剧</h3>
          <el-button type="text" @click="requestClose">关闭</el-button>
        </div>
      </template>

      <div class="search-bar">
        <el-input
          v-model="keyword"
          placeholder="搜索番剧标题"
          clearable
          @keyup.enter="handleSearch"
        />
        <el-button style="margin-left: 8px" type="primary" @click="handleSearch">搜索</el-button>
      </div>

      <div class="anime-grid anime-grid-contain" v-loading="loading">
        <div
          v-for="anime in animeList"
          :key="anime.id"
          class="anime-card"
          :class="{ selected: isSelected(anime.id), disabled: isExisting(anime.id) }"
          @click="toggleAnime(anime)"
        >
          <AnimeCard
            :cover="anime.cover"
            :title="anime.title"
            :date="anime.releaseDate"
            :region="anime.region"
            :desc="anime.summary"
          />
          <span v-if="props.multiSelect && isSelected(anime.id)" class="card-check">✓</span>
          <span v-if="props.multiSelect && isExisting(anime.id)" class="card-existing">已在列表</span>
        </div>
        <div v-if="!loading && animeList.length === 0" class="empty">
          暂无匹配番剧
        </div>
      </div>

      <template #footer>
        <div v-if="props.multiSelect" class="footer-row">
          <span class="footer-tip">已选 {{ selectedList.length }} 部</span>
          <div class="pagination-in-footer" v-if="totalNum > pageSize">
            <el-pagination
              :current-page="currentPage"
              :page-size="pageSize"
              :total="totalNum"
              layout="prev, pager, next, jumper"
              background
              small
              @current-change="handlePageChange"
            />
          </div>
          <div class="footer-actions">
            <el-button @click="requestClose">取消</el-button>
            <el-button type="primary" @click="confirmSelect">确定</el-button>
          </div>
        </div>
      </template>

      <div class="pagination" v-if="!props.multiSelect && totalNum > pageSize">
        <el-pagination
          :current-page="currentPage"
          :page-size="pageSize"
          :total="totalNum"
          layout="prev, pager, next, jumper"
          background
          @current-change="handlePageChange"
        />
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getAnimeList } from '@/api/animeApi.js'
import AnimeCard from '@/components/anime/AnimeCard.vue'

const emit = defineEmits(['selected'])
const props = defineProps({
  buttonText: {
    type: String,
    default: '选择关联番剧',
  },
  displaySelectedTitle: {
    type: Boolean,
    default: true,
  },
  multiSelect: {
    type: Boolean,
    default: false,
  },
  existingIds: {
    type: Array,
    default: () => [],
  },
})

const visible = ref(false)
const keyword = ref('')
const animeList = ref([])
const animeMap = ref(new Map())
const selectedAnime = ref(null)
const loading = ref(false)
const selectedIds = ref(new Set())

const currentPage = ref(1)
const pageSize = 8
const total = ref(0)

const totalNum = computed(() => {
  const n = Number(total.value)
  return Number.isFinite(n) ? n : 0
})

const selectedList = computed(() => {
  const ids = Array.from(selectedIds.value)
  const map = animeMap.value
  return ids.map(id => map.get(id)).filter(Boolean)
})

function isSelected(id) {
  return selectedIds.value.has(id)
}

function isExisting(id) {
  return (props.existingIds || []).includes(id)
}

function toggleAnime(anime) {
  if (props.multiSelect) {
    if (isExisting(anime.id)) return
    const next = new Set(selectedIds.value)
    if (next.has(anime.id)) next.delete(anime.id)
    else next.add(anime.id)
    selectedIds.value = next
    return
  }
  selectedAnime.value = anime
  emit('selected', anime)
  visible.value = false
}

function confirmSelect() {
  if (!props.multiSelect) return
  const list = selectedList.value
  if (list.length === 0) {
    ElMessage.warning('请至少选择一部番剧')
    return
  }
  emit('selected', list)
  doClose()
}

function requestClose() {
  if (props.multiSelect && selectedIds.value.size > 0) {
    ElMessageBox.confirm('当前内容未保存，是否退出？', '提示', {
      confirmButtonText: '退出',
      cancelButtonText: '取消',
      type: 'warning',
    }).then(() => doClose()).catch(() => {})
    return
  }
  doClose()
}

function doClose() {
  visible.value = false
}

function handleBeforeClose(done) {
  if (props.multiSelect && selectedIds.value.size > 0) {
    ElMessageBox.confirm('当前内容未保存，是否退出？', '提示', {
      confirmButtonText: '退出',
      cancelButtonText: '取消',
      type: 'warning',
    }).then(() => {
      resetSearch()
      done()
    }).catch(() => {})
    return
  }
  resetSearch()
  done()
}

function onClosed() {
  resetSearch()
}

function openDialog() {
  visible.value = true
  currentPage.value = 1
  selectedIds.value = new Set()
  fetchAnimeList()
}

defineExpose({
  openDialog,
})

function handleSearch() {
  currentPage.value = 1
  fetchAnimeList()
}

function handlePageChange(page) {
  currentPage.value = page
  fetchAnimeList()
}

function resetSearch() {
  keyword.value = ''
  animeList.value = []
  animeMap.value = new Map()
  total.value = 0
  currentPage.value = 1
  selectedIds.value = new Set()
}

async function fetchAnimeList() {
  loading.value = true
  try {
    const res = await getAnimeList({
      page: currentPage.value,
      pageSize,
      keyword: keyword.value || undefined,
    })
    const items = res?.items || []
    const mapped = items.map(a => ({
      id: a.id,
      title: a.title,
      cover: a.cover,
      releaseDate: a.releaseDate,
      region: a.region,
      summary: a.summary,
    }))
    animeList.value = mapped

    const map = new Map(animeMap.value)
    mapped.forEach(anime => {
      if (!anime || anime.id == null) return
      map.set(anime.id, anime)
    })
    animeMap.value = map

    const rawTotal = res?.total ?? res?.totalCount ?? items.length
    const n = Number(rawTotal)
    total.value = Number.isFinite(n) ? n : items.length
  } catch (err) {
    console.error('获取番剧列表失败', err)
    ElMessage.error('获取番剧列表失败')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.dialog-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 8px;
}

.search-bar {
  display: flex;
  align-items: center;
  margin: 10px 0 20px;
}

.anime-grid {
  padding: 10px;
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  min-height: 320px;
  max-height: 520px;
  overflow-y: auto;
}

.anime-card {
  cursor: pointer;
  position: relative;
}

.anime-card.disabled {
  cursor: not-allowed;
  opacity: 0.7;
}

.anime-card.selected {
  outline: 2px solid var(--el-color-primary);
  outline-offset: 2px;
  border-radius: 8px;
}

.anime-card:hover:not(.disabled) {
  transform: translateY(-2px);
  transition: 0.2s;
}

.anime-grid-contain :deep(.cover) {
  object-fit: contain;
  background: #f0f0f0;
}

.card-check {
  position: absolute;
  top: 8px;
  right: 8px;
  width: 22px;
  height: 22px;
  background: var(--el-color-primary);
  color: #fff;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: bold;
}

.card-existing {
  position: absolute;
  bottom: 8px;
  left: 0;
  right: 0;
  text-align: center;
  background: rgba(0, 0, 0, 0.6);
  color: #fff;
  font-size: 12px;
  padding: 2px 0;
}

.footer-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
  width: 100%;
}

.pagination-in-footer {
  flex: 1;
  display: flex;
  justify-content: center;
  min-width: 200px;
}

.footer-actions {
  display: flex;
  gap: 8px;
}

.footer-tip {
  font-size: 13px;
  color: #666;
}

.empty {
  text-align: center;
  color: #999;
  padding: 40px 0;
}

.pagination {
  display: flex;
  justify-content: center;
  margin-top: 16px;
}
</style>
