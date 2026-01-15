<template>
  <el-dialog v-model="visible" title="内容选择器" width="900px">
    <el-form :inline="true" :model="query" class="filter-form">
      <el-form-item label="类型">
        <el-select v-model="query.contentType" placeholder="全部">
          <el-option v-for="option in typeOptions" :key="option.value" :label="option.label" :value="option.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="关键词">
        <el-input v-model="query.keyword" placeholder="标题关键词" clearable />
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="query.status" style="width: 120px">
          <el-option label="已发布" :value="1" />
          <el-option label="全部" :value="''" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="fetchList">搜索</el-button>
        <el-button @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-table :data="items" highlight-current-row @current-change="handleSelect">
      <el-table-column label="封面" width="90">
        <template #default="scope">
          <el-image :src="scope.row.coverUrl" fit="cover" style="width: 60px; height: 60px; border-radius: 6px;" />
        </template>
      </el-table-column>
      <el-table-column prop="title" label="标题" min-width="200" />
      <el-table-column prop="typeLabel" label="类型" width="120" />
      <el-table-column prop="updateTime" label="更新时间" width="180" />
      <el-table-column prop="stats" label="热度" width="160">
        <template #default="scope">
          <span v-if="scope.row.stats">{{ scope.row.stats }}</span>
          <span v-else>-</span>
        </template>
      </el-table-column>
    </el-table>

    <div class="pager">
      <el-pagination
        v-model:current-page="query.page"
        v-model:page-size="query.size"
        :total="total"
        layout="prev, pager, next"
        @current-change="fetchList"
      />
    </div>

    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :disabled="!selectedItem" @click="confirmSelection">确认选择</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { searchContent, searchAlbum } from '@/api/admin/homeManage'

const props = defineProps({
  contentTypes: {
    type: Array,
    default: () => ['all', 'anime', 'comic', 'novel', 'game', 'music', 'video', 'album']
  }
})

const emit = defineEmits(['confirm'])

const visible = ref(false)
const selectedItem = ref(null)
const items = ref([])
const total = ref(0)

const query = reactive({
  keyword: '',
  contentType: 'all',
  status: 1,
  page: 1,
  size: 10
})

const typeOptionMap = [
  { label: '全部', value: 'all' },
  { label: '番剧', value: 1 },
  { label: '漫画', value: 3 },
  { label: '小说', value: 4 },
  { label: '游戏', value: 5 },
  { label: '音乐', value: 6 },
  { label: '视频', value: 2 },
  { label: '专辑', value: 'album' },
]

const typeOptions = computed(() => typeOptionMap.filter((option) => props.contentTypes.includes(option.value)))

const normalizeItem = (item) => ({
  ...item,
  typeLabel: item.contentTypeLabel || item.typeLabel || resolveTypeLabel(item.contentType),
  stats: item.statsText || item.stats
})

const resolveTypeLabel = (contentType) => {
  const map = {
    1: '番剧',
    2: '视频',
    3: '漫画',
    4: '小说',
    5: '游戏',
    6: '音乐',
  }
  return map[contentType] || '内容'
}

const fetchList = async () => {
  selectedItem.value = null
  if (query.contentType === 'album') {
    const res = await searchAlbum({ keyword: query.keyword, page: query.page, size: query.size })
    if (res?.code === 200) {
      items.value = (res.data?.items || []).map((item) => normalizeItem({
        ...item,
        type: 'album',
        contentTypeLabel: '专辑'
      }))
      total.value = res.data?.total || 0
    }
    return
  }
  const params = {
    keyword: query.keyword,
    status: query.status || undefined,
    page: query.page,
    size: query.size,
    contentType: query.contentType === 'all' ? undefined : query.contentType
  }
  const res = await searchContent(params)
  if (res?.code === 200) {
    items.value = (res.data?.items || []).map(normalizeItem)
    total.value = res.data?.total || 0
  }
}

const resetQuery = () => {
  query.keyword = ''
  query.contentType = 'all'
  query.status = 1
  query.page = 1
  fetchList()
}

const handleSelect = (row) => {
  selectedItem.value = row
}

const confirmSelection = () => {
  if (!selectedItem.value) return
  emit('confirm', {
    type: selectedItem.value.contentType || selectedItem.value.type,
    id: selectedItem.value.id,
    title: selectedItem.value.title,
    coverUrl: selectedItem.value.coverUrl,
  })
  visible.value = false
}

const open = () => {
  visible.value = true
  query.page = 1
  if (!props.contentTypes.includes(query.contentType)) {
    query.contentType = typeOptions.value.length ? typeOptions.value[0].value : 'all'
  }
  fetchList()
}

defineExpose({ open })
</script>

<style scoped>
.filter-form {
  margin-bottom: 12px;
}

.pager {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}
</style>
