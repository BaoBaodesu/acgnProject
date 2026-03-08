<template>
  <div class="home-section-panel">
    <div class="panel-header">
      <div>
        <h2 class="panel-title">{{ title }}</h2>
        <p class="panel-subtitle">仅管理首页展示位配置，内容均来自已有资源。</p>
      </div>
      <div class="panel-actions">
        <el-button @click="handleSaveDraft">保存</el-button>
        <el-button type="primary" @click="handlePublish">发布</el-button>
        <el-button type="info" @click="handleRefresh">刷新预览</el-button>
      </div>
    </div>

    <el-table :data="items" style="width: 100%" empty-text="暂无内容">
      <el-table-column prop="contentId" label="ID" width="200" />
      <el-table-column prop="title" label="标题" min-width="200" />
      <el-table-column label="类型" width="120">
        <template #default="scope">
          {{ formatType(scope.row.contentType) }}
        </template>
      </el-table-column>
      <el-table-column label="状态" width="120">
        <template #default="scope">
          <el-tag :type="isEnabled(scope.row) ? 'success' : 'info'">
            {{ isEnabled(scope.row) ? '上架' : '下架' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="sort" label="排序" width="90" />
      <el-table-column v-if="isTodayAlbum" label="开始时间" width="190">
        <template #default="scope">
          <el-date-picker
            v-model="scope.row.startTime"
            type="datetime"
            placeholder="可选"
            format="yyyy-MM-dd HH:mm"
            value-format="yyyy-MM-dd HH:mm:ss"
            style="width: 170px"
          />
        </template>
      </el-table-column>
      <el-table-column v-if="isTodayAlbum" label="结束时间" width="190">
        <template #default="scope">
          <el-date-picker
            v-model="scope.row.endTime"
            type="datetime"
            placeholder="可选"
            format="yyyy-MM-dd HH:mm"
            value-format="yyyy-MM-dd HH:mm:ss"
            style="width: 170px"
          />
        </template>
      </el-table-column>
      <el-table-column prop="updatedAt" label="更新时间" width="180" />
      <el-table-column label="操作" width="250">
        <template #default="scope">
          <el-button size="small" type="warning" @click="toggleEnabled(scope.$index)">
            {{ isEnabled(scope.row) ? '下架' : '上架' }}
          </el-button>
          <el-button size="small" @click="moveItem(scope.$index, -1)">上移</el-button>
          <el-button size="small" @click="moveItem(scope.$index, 1)">下移</el-button>
          <el-button size="small" type="danger" @click="removeItem(scope.$index)">移除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="panel-footer">
      <el-button type="primary" @click="openDialog">选择内容</el-button>
    </div>

    <el-dialog
      v-model="dialogVisible"
      title="选择内容"
      width="900px"
      class="content-dialog"
    >
      <div class="dialog-toolbar">
        <el-input
          v-model="searchForm.keyword"
          placeholder="输入关键字"
          clearable
          @keyup.enter="fetchSearch"
        />
        <el-select v-model="searchForm.type" placeholder="类型" clearable>
          <el-option v-for="option in typeOptions" :key="option.value" :label="option.label" :value="option.value" />
        </el-select>
        <el-button type="primary" @click="fetchSearch">搜索</el-button>
      </div>
      <div class="dialog-table-wrap">
        <el-table :data="searchResults" style="width: 100%" empty-text="暂无内容" max-height="360">
          <el-table-column prop="id" label="ID" width="120" />
          <el-table-column prop="title" label="标题" min-width="240" />
          <el-table-column label="类型" width="120">
            <template #default="scope">
              {{ formatType(scope.row.contentType) }}
            </template>
          </el-table-column>
          <el-table-column label="更新时间" width="180">
            <template #default="scope">
              {{ scope.row.updateTime || '-' }}
            </template>
          </el-table-column>
          <el-table-column label="操作" width="120">
            <template #default="scope">
              <el-button
                size="small"
                type="primary"
                :disabled="isAdded(scope.row)"
                @click="addItem(scope.row)"
              >
                {{ isAdded(scope.row) ? '已添加' : '添加' }}
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
      <div class="dialog-footer">
        <el-pagination
          background
          layout="prev, pager, next"
          :current-page="searchForm.page"
          :page-size="searchForm.pageSize"
          :total="searchTotal"
          @current-change="handlePageChange"
        />
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { getHomeConfig, publishHomeConfig, saveHomeConfig, searchHomeContent, toggleHomeSectionItem } from '@/api/homeAdminApi.js'
import { toIdString } from '@/js/id'

const props = defineProps({
  title: {
    type: String,
    required: true
  },
  sectionKey: {
    type: String,
    required: true
  }
})

const dialogVisible = ref(false)
const items = ref([])
const configPayload = ref({ sections: {} })
const configId = ref(null)

const searchForm = reactive({
  keyword: '',
  type: '',
  page: 1,
  pageSize: 10
})
const searchResults = ref([])
const searchTotal = ref(0)

const allTypeOptions = [
  { label: '音乐专辑', value: 7 },
  { label: '动画', value: 1 },
  { label: '视频', value: 2 },
  { label: '漫画', value: 3 },
  { label: '小说', value: 4 },
  { label: '游戏', value: 5 },
  { label: '音乐', value: 6 }
]

const sectionTypeMap = {
  'today-album': [7],
  'hot-anime': [1],
  'hot-comic': [3],
  'hot-novel': [4],
  'game-center': [5]
}
const isTodayAlbum = computed(() => props.sectionKey === 'today-album')

const allowedTypes = computed(() => sectionTypeMap[props.sectionKey] || null)
const typeOptions = computed(() => {
  const allowed = allowedTypes.value
  if (!allowed) return allTypeOptions
  return allTypeOptions.filter((option) => allowed.includes(option.value))
})

const sectionItems = computed(() => {
  const section = configPayload.value.sections?.[props.sectionKey] || {}
  return Array.isArray(section.items) ? section.items : []
})

const normalizeItems = (source) => {
  const normalized = source.map((item, index) => {
    const normalizedItem = {
      ...item,
      contentId: toIdString(item?.contentId ?? item?.id),
      sort: item.sort ?? index + 1,
      enabled: Number(item?.enabled ?? 1) === 1 ? 1 : 0,
      sourceType: item?.sourceType || 'manual'
    }
    if (isTodayAlbum.value) {
      delete normalizedItem.albumId
      delete normalizedItem.album_id
    }
    return normalizedItem
  })
  items.value = normalized
}

const parsePayload = (payload) => {
  if (!payload) return { sections: {} }
  if (typeof payload === 'string') {
    try {
      return JSON.parse(payload)
    } catch (error) {
      return { sections: {} }
    }
  }
  return payload
}

const formatType = (value) => {
  const matched = allTypeOptions.find((option) => option.value === value)
  return matched ? matched.label : '未知'
}

const syncSearchType = () => {
  const allowed = allowedTypes.value
  if (!allowed) {
    return
  }
  if (allowed.length === 1) {
    searchForm.type = allowed[0]
    return
  }
  if (searchForm.type && !allowed.includes(searchForm.type)) {
    searchForm.type = ''
  }
}

const updatePayload = () => {
  const sections = configPayload.value.sections || {}
  sections[props.sectionKey] = {
    items: items.value.map((item, index) => ({
      ...item,
      ...(isTodayAlbum.value ? { albumId: undefined, album_id: undefined } : {}),
      sort: index + 1
    }))
  }
  configPayload.value.sections = sections
}

const loadConfig = async () => {
  try {
    const res = await getHomeConfig()
    if (res.code === 200) {
      configId.value = res.data?.id ?? null
      configPayload.value = parsePayload(res.data?.payload)
      normalizeItems(sectionItems.value)
    } else {
      ElMessage.error(res.message || '获取首页配置失败')
    }
  } catch (error) {
    console.warn('获取首页配置失败', error)
    ElMessage.error('获取首页配置失败')
  }
}

const handleSaveDraft = async () => {
  if (!validateSectionRules()) return
  updatePayload()
  try {
    const res = await saveHomeConfig({ payload: configPayload.value })
    if (res.code === 200) {
      ElMessage.success('草稿已保存')
      configId.value = res.data?.id ?? configId.value
      configPayload.value = parsePayload(res.data?.payload) || configPayload.value
    } else {
      ElMessage.error(res.message || '保存草稿失败')
    }
  } catch (error) {
    ElMessage.error('保存草稿失败')
  }
}

const handlePublish = async () => {
  if (!validateSectionRules()) return
  updatePayload()
  try {
    const res = await publishHomeConfig({ payload: configPayload.value })
    if (res.code === 200) {
      ElMessage.success('已发布')
      configId.value = res.data?.id ?? configId.value
      configPayload.value = parsePayload(res.data?.payload) || configPayload.value
    } else {
      ElMessage.error(res.message || '发布失败')
    }
  } catch (error) {
    ElMessage.error('发布失败')
  }
}

const handleRefresh = async () => {
  await loadConfig()
  ElMessage.success('已刷新预览数据')
}

const moveItem = (index, offset) => {
  const targetIndex = index + offset
  if (targetIndex < 0 || targetIndex >= items.value.length) return
  const updated = [...items.value]
  const temp = updated[index]
  updated[index] = updated[targetIndex]
  updated[targetIndex] = temp
  items.value = updated.map((item, idx) => ({
    ...item,
    sort: idx + 1
  }))
}

const removeItem = (index) => {
  items.value = items.value.filter((_, idx) => idx !== index).map((item, idx) => ({
    ...item,
    sort: idx + 1
  }))
}

const enabledCount = () => items.value.filter((item) => Number(item?.enabled ?? 1) === 1).length
const isEnabled = (item) => Number(item?.enabled ?? 1) === 1

const validateSectionRules = () => {
  if (isTodayAlbum.value && enabledCount() > 3) {
    ElMessage.warning('今日推荐专辑最多上架 3 条')
    return false
  }
  return true
}

const toggleEnabled = async (index) => {
  const target = items.value[index]
  if (!target) return
  const nextEnabled = isEnabled(target) ? 0 : 1
  if (isTodayAlbum.value && nextEnabled === 1 && enabledCount() >= 3) {
    ElMessage.warning('今日推荐专辑最多上架 3 条')
    return
  }
  let cid = configId.value
  if (cid == null) {
    await loadConfig()
    cid = configId.value
  }
  if (cid == null) {
    ElMessage.warning('请先初始化首页配置')
    return
  }
  const contentId = target.contentId != null ? String(target.contentId).trim() : ''
  if (!contentId) {
    ElMessage.error('内容 ID 无效')
    return
  }
  try {
    const res = await toggleHomeSectionItem({
      configId: cid,
      sectionKey: props.sectionKey,
      contentId,
      enabled: nextEnabled
    })
    if (res.code === 200) {
      target.enabled = nextEnabled
      ElMessage.success(nextEnabled ? '已上架' : '已下架')
    } else {
      ElMessage.error(res.message || '操作失败')
    }
  } catch (error) {
    ElMessage.error('操作失败')
  }
}

const openDialog = async () => {
  syncSearchType()
  dialogVisible.value = true
  await fetchSearch()
}

const handlePageChange = (page) => {
  searchForm.page = page
  fetchSearch()
}

const fetchSearch = async () => {
  try {
    const res = await searchHomeContent({
      type: searchForm.type || undefined,
      keyword: searchForm.keyword,
      page: searchForm.page,
      pageSize: searchForm.pageSize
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
      searchResults.value = items
      searchTotal.value = totalCount
      const maxPage = Math.max(1, Math.ceil(totalCount / searchForm.pageSize))
      if (searchForm.page > maxPage) {
        searchForm.page = maxPage
        return fetchSearch()
      }
    }
  } catch (error) {
    ElMessage.error('搜索内容失败')
  }
}

const addItem = (row) => {
  const targetId = toIdString(row?.contentId ?? row?.id)
  if (!targetId) {
    ElMessage.warning('内容 ID 无效，无法添加')
    return
  }
  if (items.value.some((item) => toIdString(item?.contentId) === targetId)) {
    ElMessage.warning('该内容已存在于列表中')
    return
  }
  const nextSort = items.value.length + 1
  const canEnable = !(isTodayAlbum.value && enabledCount() >= 3)
  const itemToAdd = {
    contentId: targetId,
    title: row.title,
    coverUrl: row.coverUrl,
    contentType: row.contentType,
    sourceType: 'manual',
    status: row.status,
    sort: nextSort,
    updatedAt: row.updateTime,
    enabled: canEnable ? 1 : 0,
    startTime: null,
    endTime: null
  }
  if (!isTodayAlbum.value) {
    itemToAdd.albumId = row.albumId
  }
  items.value.push(itemToAdd)
  if (!canEnable) {
    ElMessage.info('已添加为下架状态（今日推荐专辑最多上架 3 条）')
  }
}

const isAdded = (row) => {
  const targetId = toIdString(row?.contentId ?? row?.id)
  if (!targetId) return false
  return items.value.some((item) => toIdString(item?.contentId) === targetId)
}

onMounted(() => {
  loadConfig()
})

watch(() => props.sectionKey, () => {
  syncSearchType()
})

watch(
  () => [searchForm.keyword, searchForm.type],
  () => {
    searchForm.page = 1
  }
)
</script>

<style scoped>
.home-section-panel {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 12px;
}

.panel-title {
  font-size: 20px;
  margin: 0 0 4px;
}

.panel-subtitle {
  color: #8c8c8c;
  margin: 0;
  font-size: 13px;
}

.panel-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.panel-footer {
  display: flex;
  justify-content: flex-start;
}

.dialog-toolbar {
  display: flex;
  gap: 12px;
  margin-bottom: 12px;
  flex-wrap: wrap;
}

.dialog-table-wrap {
  min-height: 200px;
}

.dialog-footer {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
  flex-shrink: 0;
}

.content-dialog :deep(.el-dialog__body) {
  display: flex;
  flex-direction: column;
  max-height: 70vh;
  overflow: hidden;
}

.content-dialog :deep(.dialog-toolbar) {
  flex-shrink: 0;
}

.content-dialog :deep(.dialog-table-wrap) {
  flex: 1;
  min-height: 0;
  overflow: auto;
}

.content-dialog :deep(.dialog-footer) {
  flex-shrink: 0;
}
</style>
