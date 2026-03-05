<template>
  <div class="album-select">
    <!-- 打开按钮 -->
    <el-button class="album-select-btn" type="primary" @click="openDialog">
      {{ buttonLabel }}
    </el-button>

    <!-- 弹窗 -->
    <el-dialog
        v-model="visible"
        width="880px"
        :show-close="false"
        :close-on-click-modal="true"
        @closed="resetSearch"
    >
      <!-- 头部 -->
      <template #header>
        <div class="dialog-header">
          <h3>关联专辑</h3>
        </div>
      </template>

      <!-- 搜索栏 -->
      <div class="search-bar">
        <el-input
            v-model="keyword"
            placeholder="搜索专辑标题/艺人"
            clearable
            :prefix-icon="Search"
            @keyup.enter="handleSearch"
        />
        <el-button type="primary" @click="handleSearch">搜索</el-button>
      </div>

      <!-- 卡片展示区 -->
      <div class="album-grid" v-loading="loading">
        <div
            v-for="album in albumList"
            :key="album.id"
            class="album-card"
            :class="{ selected: tempSelected?.id === album.id }"
            @click="selectAlbum(album)"
        >
          <div class="cover-wrap">
            <el-image
                v-if="album.coverUrl"
                :src="toAbsoluteUrl(album.coverUrl)"
                fit="cover"
                class="cover"
                @click.stop="selectAlbum(album)"
            />
            <div v-else class="cover placeholder">暂无封面</div>
          </div>
          <div class="meta">
            <div class="title" :title="album.title">{{ album.title || '-' }}</div>
            <div class="sub" :title="album.artistName">{{ album.artistName || '-' }}</div>
          </div>
        </div>

        <div v-if="!loading && albumList.length === 0" class="empty">
          暂无匹配专辑
        </div>
      </div>

      <!-- 分页 -->
      <div class="pagination" v-if="total > 0">
        <span class="pagination-label">Jump to</span>
        <el-pagination
            layout="prev, pager, next, jumper"
            background
            :total="total"
            :current-page="currentPage"
            :page-size="pageSize"
            @current-change="handlePageChange"
        />
      </div>

      <!-- 底部按钮 -->
      <template #footer>
        <el-button @click="cancelSelect">取消</el-button>
        <el-button type="primary" @click="confirmSelect">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import { toAbsoluteUrl } from '@/api/animeApi.js'
import { fetchAdminAlbums } from '@/api/adminMusicApi'

// 添加组件名声明，解决 MusicTrackManage.vue 中使用 <AlbumSelectDialog> 时组件未注册的问题
defineOptions({ name: 'AlbumSelectDialog' })

const props = defineProps({
  modelValue: { type: [Number, String, null], default: null }, // v-model = albumId
  selectedLabel: { type: String, default: '' },               // 父组件传入的已选标题（用于按钮显示）
  buttonText: { type: String, default: '选择专辑' },
  displaySelectedTitle: { type: Boolean, default: true },
})

const emit = defineEmits(['update:modelValue', 'selected'])

const visible = ref(false)
const keyword = ref('')
const albumList = ref([])
const loading = ref(false)

const selectedAlbum = ref(null)
const tempSelected = ref(null) // 临时选中，用于确认

// 分页
const currentPage = ref(1)
const pageSize = ref(8)
const total = ref(0)

const buttonLabel = computed(() => {
  if (!props.displaySelectedTitle) return props.buttonText
  if (selectedAlbum.value?.title) return selectedAlbum.value.title
  if (props.selectedLabel) return props.selectedLabel
  return props.buttonText
})

watch(
    () => props.modelValue,
    (val) => {
      // 当父组件切换 albumId 时，如果当前已缓存列表里能匹配，就同步 selectedAlbum
      if (!val) {
        selectedAlbum.value = null
        return
      }
      const hit = albumList.value.find(a => a.id === val)
      if (hit) selectedAlbum.value = hit
    },
)

// 打开弹窗
function openDialog() {
  visible.value = true
  currentPage.value = 1
  fetchAlbumList()
}

// 搜索
function handleSearch() {
  currentPage.value = 1
  fetchAlbumList()
}

// 翻页
function handlePageChange(page) {
  currentPage.value = page
  fetchAlbumList()
}

// 关闭时重置
function resetSearch() {
  keyword.value = ''
  albumList.value = []
  total.value = 0
  currentPage.value = 1
}

// 获取专辑数据
async function fetchAlbumList() {
  loading.value = true
  try {
    const { items, total: totalCount } = await fetchAdminAlbums({
      pageNo: currentPage.value,
      page: currentPage.value,
      pageSize: pageSize.value,
      keyword: keyword.value || undefined,
    })
    const rawItems = Array.isArray(items) ? items : []
    const mappedItems = rawItems.map(a => ({
      id: a.albumId != null ? String(a.albumId) : (a.id != null ? String(a.id) : ''),
      title: a.title || a.name || '',
      coverUrl: a.coverUrl || a.cover || '',
      artistName: a.artistName || a.artist || '',
      tags: Array.isArray(a.tags) ? a.tags : [],
    })).filter(a => a.id && a.title)
    albumList.value = mappedItems
    const safeTotal = Number(totalCount ?? mappedItems.length)
    total.value = Number.isFinite(safeTotal) && safeTotal > 0 ? safeTotal : mappedItems.length
  } catch (err) {
    console.error('加载专辑列表失败', err)
    ElMessage.error('加载专辑失败')
  } finally {
    loading.value = false
  }
}

// 选择专辑（仅暂存，不关闭弹窗）
function selectAlbum(album) {
  tempSelected.value = album
}

// 确认选择
function confirmSelect() {
  if (!tempSelected.value) return ElMessage.warning('请先选择一个专辑')
  selectedAlbum.value = tempSelected.value
  emit('update:modelValue', tempSelected.value.id)
  emit('selected', tempSelected.value)
  visible.value = false
  resetState()
}

// 取消选择
function cancelSelect() {
  visible.value = false
  resetState()
}

// 重置状态
function resetState() {
  tempSelected.value = null
}
</script>

<style scoped>
.album-select-btn {
  width: 100%;
  justify-content: flex-start;
  height: 32px;
  padding: 0 10px;
  line-height: 32px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.dialog-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 4px 8px 8px;
}
.dialog-header h3 {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
}
.search-bar {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 10px 0 20px;
}
.search-bar :deep(.el-input) {
  flex: 1 1 auto;
}

.album-grid {
  padding: 10px;
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  min-height: 360px;
  max-height: 520px;
  overflow-y: auto;
}

.album-card { cursor: pointer; border-radius: 10px; overflow: hidden; border: 1px solid #ebeef5; }
.album-card:hover { transform: translateY(-2px); transition: 0.2s; }
.album-card.selected { border-color: #409eff; box-shadow: 0 0 0 2px rgba(64, 158, 255, 0.3); }

.cover-wrap {
  width: 100%;
  aspect-ratio: 1 / 1;
  background: #f5f7fa;
  border-bottom: 1px solid #ebeef5;
  position: relative;
  overflow: hidden;
}

/* el-image 外层撑满 */
.cover-wrap :deep(.el-image) {
  width: 100%;
  height: 100%;
  display: block;
}

/* el-image 内部 img 撑满并裁切 */
.cover-wrap :deep(.el-image__inner) {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

/* 兜底：你原本 class="cover" 也保持 100% */
.cover {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
}
/* placeholder 也跟着正方形 */
.cover.placeholder {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #909399;
  font-size: 12px;
}

.meta { padding: 10px 10px 12px; }
.title { font-weight: 600; font-size: 14px; line-height: 18px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.sub { margin-top: 6px; color: #909399; font-size: 12px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }

.empty { grid-column: 1 / -1; text-align: center; color: #999; padding: 40px 0; }
.pagination {
  display: flex;
  justify-content: center;
  margin-top: 20px;
  padding-top: 16px;
  border-top: 1px solid #ebeef5;
  gap: 10px;
  align-items: center;
}
.pagination-label {
  font-size: 13px;
  color: #909399;
}
</style>
