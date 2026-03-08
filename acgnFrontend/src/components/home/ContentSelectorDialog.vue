<template>
  <el-dialog v-model="visible" title="选择内容" width="900px" class="content-selector-dialog">
    <div class="search-bar">
      <el-input
        v-model="searchKeyword"
        placeholder="搜索内容"
        @keyup.enter="handleSearch"
        clearable
      />
      <el-select v-model="contentType" placeholder="类型" clearable>
        <el-option label="全部" :value="null" />
        <el-option label="番剧" :value="1" />
        <el-option label="视频" :value="2" />
        <el-option label="漫画" :value="3" />
        <el-option label="轻小说" :value="4" />
        <el-option label="游戏" :value="5" />
        <el-option label="音乐" :value="6" />
      </el-select>
      <el-button type="primary" @click="handleSearch">搜索</el-button>
    </div>

    <div class="table-wrap">
      <el-table :data="contentList" @row-click="handleRowClick" highlight-current-row max-height="360">
      <el-table-column label="选择" width="80">
        <template #default="{ row }">
          <el-radio
            :label="toRadioValue(row.id)"
            v-model="selectedRadioId"
            @change="handleSelect(row)"
          >
            &nbsp;
          </el-radio>
        </template>
      </el-table-column>
      <el-table-column label="封面" width="100">
        <template #default="{ row }">
          <img :src="resolveCoverUrl(row.coverUrl)" class="w-16 h-16 object-cover rounded" />
        </template>
      </el-table-column>
      <el-table-column prop="title" label="标题" min-width="200" />
      <el-table-column label="类型" width="100">
        <template #default="{ row }">
          {{ getTypeText(row.contentType) }}
        </template>
      </el-table-column>
      <el-table-column prop="updateTime" label="更新时间" width="180" />
    </el-table>
    </div>

    <div class="pagination">
      <el-pagination
        background
        layout="total, prev, pager, next"
        :current-page="page"
        :page-size="pageSize"
        :total="total"
        @current-change="handlePageChange"
      />
    </div>

    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" @click="handleConfirm">确定</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, watch } from 'vue'
import { searchHomeContent } from '@/api/homeAdminApi'
import { toAbsoluteUrl } from '@/api/animeApi'
import { ElMessage } from 'element-plus'

const props = defineProps({
  modelValue: Boolean,
  selectedId: [Number, String]
})

const emit = defineEmits(['update:modelValue', 'confirm'])

const visible = ref(false)
const searchKeyword = ref('')
const contentType = ref(null)
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)
const contentList = ref([])
const selectedContent = ref(null)
const selectedRadioId = ref('')

const toRadioValue = (id) => (id == null ? '' : String(id))

const resolveCoverUrl = (url) => {
  if (!url) return ''
  if (url.startsWith('blob:') || url.startsWith('data:')) return url
  return toAbsoluteUrl(url)
}

const syncSelectionById = (id) => {
  const radioId = toRadioValue(id)
  selectedRadioId.value = radioId
  selectedContent.value = contentList.value.find((item) => toRadioValue(item?.id) === radioId) || null
}

watch(() => props.modelValue, (val) => {
  visible.value = val
  if (val) {
    page.value = 1
    syncSelectionById(props.selectedId)
    handleSearch()
  }
})

watch(() => props.selectedId, (id) => {
  syncSelectionById(id)
})

watch(visible, (val) => {
  emit('update:modelValue', val)
})

const handleSearch = async () => {
  const res = await searchHomeContent({
    type: contentType.value,
    keyword: searchKeyword.value,
    page: page.value,
    pageSize: pageSize.value
  })
  if (res.code === 200) {
    const data = res.data || {}
    const items = Array.isArray(data.items)
      ? data.items
      : Array.isArray(data.records)
        ? data.records
        : Array.isArray(data.list)
          ? data.list
          : []
    const totalCount = Number(data.total ?? data.count ?? items.length) || 0
    contentList.value = items
    total.value = totalCount
    const maxPage = Math.max(1, Math.ceil(totalCount / pageSize.value))
    if (page.value > maxPage) {
      page.value = maxPage
      return handleSearch()
    }
    syncSelectionById(selectedContent.value?.id ?? props.selectedId)
  }
}

const handlePageChange = (newPage) => {
  page.value = newPage
  handleSearch()
}

const handleSelect = (row) => {
  selectedContent.value = row
  selectedRadioId.value = toRadioValue(row?.id)
}

const handleRowClick = (row) => {
  handleSelect(row)
}

const handleConfirm = () => {
  if (!selectedContent.value) {
    ElMessage.warning('请选择一个内容')
    return
  }
  emit('confirm', selectedContent.value)
  visible.value = false
}

const getTypeText = (type) => {
  const map = { 1: '番剧', 2: '视频', 3: '漫画', 4: '轻小说', 5: '游戏', 6: '音乐' }
  return map[type] || ''
}

watch([searchKeyword, contentType], () => {
  page.value = 1
})
</script>

<style scoped>
.search-bar {
  display: flex;
  gap: 12px;
  margin-bottom: 16px;
}

.table-wrap {
  min-height: 200px;
}

.pagination {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
  flex-shrink: 0;
}

.content-selector-dialog :deep(.el-dialog__body) {
  display: flex;
  flex-direction: column;
  max-height: 70vh;
  overflow: hidden;
}

.content-selector-dialog :deep(.search-bar) {
  flex-shrink: 0;
}

.content-selector-dialog :deep(.table-wrap) {
  flex: 1;
  min-height: 0;
}

.content-selector-dialog :deep(.pagination) {
  flex-shrink: 0;
}
</style>
