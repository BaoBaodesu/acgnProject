<template>
  <el-dialog v-model="visible" title="选择内容" width="900px">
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

    <el-table :data="contentList" @row-click="handleRowClick">
      <el-table-column type="selection" width="55" />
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

    <div class="pagination">
      <el-pagination
        background
        layout="prev, pager, next"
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

const props = defineProps({
  modelValue: Boolean,
  selectedId: Number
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

const resolveCoverUrl = (url) => {
  if (!url) return ''
  if (url.startsWith('blob:') || url.startsWith('data:')) return url
  return toAbsoluteUrl(url)
}

watch(() => props.modelValue, (val) => {
  visible.value = val
  if (val) {
    handleSearch()
  }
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
    contentList.value = res.data?.items || []
    total.value = res.data?.total || 0
  }
}

const handlePageChange = (newPage) => {
  page.value = newPage
  handleSearch()
}

const handleRowClick = (row) => {
  selectedContent.value = row
}

const handleConfirm = () => {
  if (selectedContent.value) {
    emit('confirm', selectedContent.value)
    visible.value = false
  }
}

const getTypeText = (type) => {
  const map = { 1: '番剧', 2: '视频', 3: '漫画', 4: '轻小说', 5: '游戏', 6: '音乐' }
  return map[type] || ''
}
</script>

<style scoped>
.search-bar {
  display: flex;
  gap: 12px;
  margin-bottom: 16px;
}

.pagination {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}
</style>
