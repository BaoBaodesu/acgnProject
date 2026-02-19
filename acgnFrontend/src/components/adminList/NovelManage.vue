<template>
  <div class="novel-manage">
    <h3 class="novel-title">轻小说管理</h3>

    <div class="novel-toolbar">
      <el-input v-model="keyword" placeholder="书名/作者关键字" clearable class="novel-input" @keyup.enter="handleSearch" />
      <el-select v-model="statusFilter" placeholder="状态" clearable class="novel-input" @change="handleSearch">
        <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-select v-model="categoryFilter" placeholder="分类" clearable class="novel-input" @change="handleSearch">
        <el-option v-for="item in categoryOptions" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-button type="primary" @click="handleSearch">查询</el-button>
      <el-button @click="resetFilters">重置</el-button>
      <el-button type="success" @click="openEditDialog()">添加小说</el-button>
    </div>

    <div class="novel-info-panel" v-loading="isLoading">
      <div class="novel-info-header">小说信息</div>
      <div v-if="tableData.length" class="novel-info-list">
        <div v-for="row in tableData" :key="row.id" class="novel-item">
          <div class="novel-item-cover">
            <el-image :src="row.cover" fit="cover" :preview-src-list="row.cover ? [row.cover] : []" class="novel-item-cover-img">
              <template #error>
                <div class="novel-cover-placeholder">无封面</div>
              </template>
            </el-image>
          </div>

          <div class="novel-item-main">
            <div class="novel-item-title">{{ row.title || '-' }}</div>
            <div class="novel-item-meta">
              <span>小说 ID：{{ row.id ?? '-' }}</span>
              <span class="dot">·</span>
              <span>作者：{{ row.author || '-' }}</span>
            </div>
            <div class="novel-item-meta">
              <span>状态：{{ resolveStatusLabel(row.status) }}</span>
              <span class="dot">·</span>
              <span>总章节：{{ row.totalChapters ?? 0 }}</span>
              <span class="dot">·</span>
              <span>总字数：{{ row.totalWords ?? 0 }}</span>
            </div>
            <div class="novel-item-meta">
              <span>最近更新：{{ row.latestChapter || '-' }}</span>
              <span class="dot">·</span>
              <span>更新时间：{{ formatDate(row.latestUpdateTime) }}</span>
            </div>

            <div class="novel-item-actions admin-action-buttons">
              <el-button class="admin-action-btn" type="primary" @click="openChapterDrawer(row)">章节管理</el-button>
              <el-button class="admin-action-btn" type="primary" @click="openEditDialog(row)">编辑信息</el-button>
              <el-button class="admin-stats-btn" type="primary" @click="openStats(row)">查看统计</el-button>
              <el-dropdown :disabled="statusUpdatingId === row.id" @command="command => handleStatusCommand(row, command)">
                <el-button type="warning" plain :loading="statusUpdatingId === row.id">更改状态</el-button>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item
                      v-for="item in statusOptions"
                      :key="item.value"
                      :command="item.value"
                      :disabled="normalizeStatusValue(row.status) === item.value"
                    >
                      {{ item.label }}
                    </el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
              <el-button class="admin-delete-btn" type="danger" @click="handleDelete(row)">删除</el-button>
            </div>
          </div>

          <div class="novel-item-right">
            <el-tag :type="statusTagType(row.status)" effect="light">{{ resolveStatusLabel(row.status) }}</el-tag>
          </div>
        </div>
      </div>
      <div v-else class="novel-empty">
        <el-empty description="暂无数据" />
      </div>
    </div>

    <div class="novel-pagination">
      <el-pagination
        v-model:current-page="currentPage"
        v-model:page-size="pageSize"
        layout="prev, pager, next, jumper"
        :total="total"
        @current-change="fetchNovelList"
      />
    </div>

    <el-dialog v-model="dialogVisible" :title="dialogMode === 'create' ? '添加小说' : '编辑小说'" width="720px" destroy-on-close>
      <el-form :model="novelForm" label-width="100px" class="novel-form">
        <el-form-item label="书名"><el-input v-model="novelForm.title" /></el-form-item>
        <el-form-item label="作者"><el-input v-model="novelForm.author" /></el-form-item>
        <el-form-item label="分类">
          <el-select v-model="novelForm.categories" multiple filterable allow-create default-first-option>
            <el-option v-for="item in categoryOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="标签">
          <el-select v-model="novelForm.tags" multiple filterable allow-create default-first-option placeholder="输入或选择标签">
            <el-option v-for="tag in tagOptions" :key="tag" :label="tag" :value="tag" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="novelForm.status">
            <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="封面" class="novel-form-full">
          <div class="cover-line">
            <el-input v-model="novelForm.coverUrl" placeholder="封面 URL（可留空）" />
            <el-upload :auto-upload="false" :show-file-list="false" accept="image/*" :on-change="onCoverFileChange">
              <el-button>上传新封面</el-button>
            </el-upload>
          </div>
          <div class="cover-hint" v-if="coverFile">已选择：{{ coverFile.name }}</div>
        </el-form-item>
        <el-form-item label="简介" class="novel-form-full">
          <el-input v-model="novelForm.description" type="textarea" :rows="4" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveNovelInfo">保存</el-button>
      </template>
    </el-dialog>

    <ContentStatsDrawer
      v-model:visible="statsDrawerVisible"
      :content-id="statsTargetId"
      :content-type="4"
      :content-title="statsTargetTitle"
    />

    <el-drawer v-model="chapterDrawerVisible" title="章节管理" direction="rtl" size="680px" :destroy-on-close="true">
      <div class="drawer-header">
        <div class="drawer-title-text">共 {{ chapterList.length }} 章</div>
        <div class="drawer-actions">
          <el-button text type="primary" @click="toggleChapterOrder">{{ sortOrder === 'asc' ? '升序' : '降序' }}</el-button>
          <el-button type="primary" @click="openChapterDialog()">添加章节</el-button>
          <el-button type="success" @click="openImportDialog">上传小说文件导入章节</el-button>
        </div>
      </div>

      <NovelVolumePanel
        v-if="currentNovel?.id"
        :novel-id="currentNovel.id"
        @change="fetchNovelList"
      />

      <el-divider />

      <el-table :data="chapterList" size="small" v-loading="chapterLoading" class="chapter-table" height="100%">
        <el-table-column label="序号" width="70">
          <template #default="{ $index }">{{ $index + 1 }}</template>
        </el-table-column>
        <el-table-column prop="title" label="标题" min-width="210" show-overflow-tooltip />
        <el-table-column label="会员" width="80">
          <template #default="{ row }">
            <el-tag size="small" :type="row.isVip ? 'danger' : 'info'">{{ row.isVip ? 'VIP' : '免费' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="wordCount" label="字数" width="100" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.publishTime ? 'success' : 'info'" size="small">{{ row.publishTime ? '已上架' : '草稿' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="发布时间" width="160">
          <template #default="{ row }">{{ formatDate(row.publishTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="300">
          <template #default="{ row }">
            <el-button size="small" @click="openChapterDialog(row)">编辑</el-button>
            <el-button size="small" type="primary" text @click="openContentEditor(row)">内容</el-button>
            <el-button size="small" :type="row.publishTime ? 'warning' : 'success'" @click="toggleChapterPublish(row)">
              {{ row.publishTime ? '下架' : '上架' }}
            </el-button>
            <el-button size="small" type="danger" @click="handleDeleteChapter(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-drawer>

    <el-dialog v-model="chapterDialogVisible" :title="chapterDialogMode === 'create' ? '添加章节' : '编辑章节'" width="520px">
      <el-form :model="chapterForm" label-width="100px">
        <el-form-item label="标题"><el-input v-model="chapterForm.title" /></el-form-item>
        <el-form-item label="字数"><el-input-number v-model="chapterForm.wordCount" :min="0" :step="500" /></el-form-item>
        <el-form-item label="VIP 章节"><el-switch v-model="chapterForm.isVip" /></el-form-item>
        <el-form-item label="发布时间">
          <el-date-picker v-model="chapterForm.publishTime" type="datetime" placeholder="选择时间" value-format="YYYY-MM-DD HH:mm:ss" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="chapterDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveChapter">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="contentDialogVisible" title="章节内容" width="860px" destroy-on-close>
      <el-input v-model="contentText" type="textarea" :rows="20" resize="vertical" :disabled="contentLoading || contentSaving" placeholder="请输入章节正文" />
      <template #footer>
        <el-button @click="contentDialogVisible = false" :disabled="contentSaving">取消</el-button>
        <el-button type="primary" :loading="contentSaving" :disabled="contentLoading" @click="saveContent">保存内容</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="importDialogVisible" title="上传小说文件导入章节" width="640px">
      <el-form :model="importForm" label-width="140px">
        <el-form-item label="上传文件">
          <el-upload
            drag
            :auto-upload="false"
            :limit="1"
            accept=".txt,.epub,.zip"
            :file-list="importFileList"
            :on-change="handleImportFileChange"
            :on-remove="handleImportFileRemove"
            :disabled="importSubmitting"
          >
            <el-icon class="upload-icon"><UploadFilled /></el-icon>
            <div class="el-upload__text">将文件拖到此处，或<em>点击上传</em></div>
            <div class="el-upload__tip">支持 .txt / .epub / .zip</div>
          </el-upload>
        </el-form-item>
        <el-form-item label="文件编码">
          <el-select v-model="importForm.encoding" placeholder="UTF-8" :disabled="importSubmitting">
            <el-option label="UTF-8" value="UTF-8" />
            <el-option label="GBK" value="GBK" />
          </el-select>
        </el-form-item>
        <el-form-item label="分章策略">
          <el-select v-model="importForm.strategy" :disabled="importSubmitting">
            <el-option label="自动识别" value="auto" />
            <el-option label="正则分章" value="regex" />
          </el-select>
        </el-form-item>
        <el-form-item label="分章正则" v-if="importForm.strategy === 'regex'">
          <el-input v-model="importForm.regex" placeholder="例如：第(\\d+)章" :disabled="importSubmitting" />
        </el-form-item>
        <el-form-item label="导入模式">
          <el-select v-model="importForm.mode" :disabled="importSubmitting">
            <el-option label="仅追加" value="append" />
            <el-option label="覆盖同编号" value="overwrite" />
            <el-option label="清空后导入" value="reset" />
          </el-select>
        </el-form-item>
        <el-form-item label="起始章节序号"><el-input-number v-model="importForm.startIndex" :min="1" :disabled="importSubmitting" /></el-form-item>
        <el-form-item label="是否 VIP"><el-switch v-model="importForm.isVip" :disabled="importSubmitting" /></el-form-item>
        <el-form-item label="上传进度" v-if="importUploadProgress > 0 || importPolling">
          <el-progress :percentage="importUploadProgress" :status="importProgressStatusType" :stroke-width="14" class="pg" />
          <div class="upload-status-text">{{ importStatusText || '正在上传' }}</div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="importDialogVisible = false" :disabled="importSubmitting">取消</el-button>
        <el-button type="primary" :loading="importSubmitting" :disabled="importSubmitting" @click="submitImport">
          {{ importPolling ? '后台处理中' : '开始导入' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { UploadFilled } from '@element-plus/icons-vue'
import {
  deleteChapter,
  deleteNovel,
  getChapterContentAdmin,
  getNovelChaptersAdmin,
  getNovelImportTaskStatus,
  getNovelPageAdmin,
  saveChapterContentAdmin,
  saveNovel,
  saveNovelWeeklySchedule,
  startNovelImportTask,
  toAbsoluteUrl,
  updateChapter,
  updateNovel,
  uploadNovelCover,
  publishChapter,
  unpublishChapter,
} from '@/api/novelApi.js'
import { listTags } from '@/api/tag.js'
import ContentStatsDrawer from '@/components/admin/stats/ContentStatsDrawer.vue'
import NovelVolumePanel from '@/components/novel/NovelVolumePanel.vue'

const keyword = ref('')
const statusFilter = ref()
const categoryFilter = ref()
const tableData = ref([])
const total = ref(0)
const currentPage = ref(1)
const pageSize = ref(10)
const isLoading = ref(false)
const statusUpdatingId = ref(null)
const statsDrawerVisible = ref(false)
const statsTargetId = ref(null)
const statsTargetTitle = ref('')

const statusOptions = [
  { label: '连载', value: 0 },
  { label: '完结', value: 1 },
  { label: '下架', value: 2 },
]
const statusMap = { 0: '连载', 1: '完结', 2: '下架' }
const categoryOptions = [
  { label: '奇幻', value: '奇幻' },
  { label: '校园', value: '校园' },
  { label: '恋爱', value: '恋爱' },
  { label: '悬疑', value: '悬疑' },
  { label: '其他', value: '其他' },
]

const tagOptions = ref([])

const dialogVisible = ref(false)
const dialogMode = ref('create')
const coverFile = ref(null)
const novelForm = reactive({
  id: null,
  title: '',
  author: '',
  categories: [],
  tags: [],
  status: 0,
  description: '',
  coverUrl: '',
  weeklySchedules: [],
})

function normalizeStatusValue(status) {
  if (status === null || status === undefined || status === '') return 0
  const n = Number(status)
  return Number.isNaN(n) ? 0 : n
}

function resolveStatusLabel(status) {
  return statusMap[normalizeStatusValue(status)] || '未知'
}

function statusTagType(status) {
  const normalized = normalizeStatusValue(status)
  if (normalized === 0) return 'success'
  if (normalized === 1) return 'info'
  if (normalized === 2) return 'warning'
  return 'info'
}


function openStats(row) {
  statsTargetId.value = row.id
  statsTargetTitle.value = row.title ?? ''
  statsDrawerVisible.value = true
}
function formatDate(val) {
  if (!val) return '-'
  const date = new Date(val)
  if (Number.isNaN(date.getTime())) return String(val)
  return date.toLocaleString()
}

async function fetchTagOptions() {
  try {
    const tags = await listTags('novel')
    tagOptions.value = Array.from(new Set((Array.isArray(tags) ? tags : []).map(x => String(x || '').trim()).filter(Boolean)))
  } catch (error) {
    console.error('获取标签失败', error)
  }
}

async function fetchNovelList() {
  isLoading.value = true
  try {
    const { items, total: t } = await getNovelPageAdmin({
      page: currentPage.value,
      pageSize: pageSize.value,
      keyword: keyword.value,
      status: statusFilter.value,
      category: categoryFilter.value,
    })
    tableData.value = (items || []).map(item => ({
      ...item,
      cover: toAbsoluteUrl(item.coverUrl || item.cover),
    }))
    total.value = t || 0
  } catch (error) {
    console.error('获取小说列表失败', error)
    ElMessage.error(error?.message || '获取小说列表失败')
  } finally {
    isLoading.value = false
  }
}

function handleSearch() {
  currentPage.value = 1
  fetchNovelList()
}

function resetFilters() {
  keyword.value = ''
  statusFilter.value = undefined
  categoryFilter.value = undefined
  handleSearch()
}

function openEditDialog(row) {
  coverFile.value = null
  if (row) {
    dialogMode.value = 'edit'
    Object.assign(novelForm, {
      id: row.id,
      title: row.title || '',
      author: row.author || '',
      categories: Array.isArray(row.categories) ? row.categories : [],
      tags: Array.isArray(row.tags) ? row.tags : [],
      status: normalizeStatusValue(row.status),
      description: row.description || row.raw?.description || '',
      coverUrl: row.coverUrl || '',
      weeklySchedules: [],
    })
  } else {
    dialogMode.value = 'create'
    Object.assign(novelForm, {
      id: null,
      title: '',
      author: '',
      categories: [],
      tags: [],
      status: 0,
      description: '',
      coverUrl: '',
      weeklySchedules: [],
    })
  }
  dialogVisible.value = true
}

function onCoverFileChange(file) {
  coverFile.value = file?.raw || null
}

async function saveNovelInfo() {
  if (!novelForm.title) {
    ElMessage.warning('请填写书名')
    return
  }
  try {
    let targetId = novelForm.id
    const payload = {
      title: novelForm.title,
      author: novelForm.author,
      categories: novelForm.categories,
      tags: novelForm.tags,
      status: normalizeStatusValue(novelForm.status),
      description: novelForm.description,
      coverUrl: novelForm.coverUrl,
    }

    if (dialogMode.value === 'create') {
      const res = await saveNovel(payload)
      targetId = res?.data?.id ?? res?.data ?? res
      if (!targetId) throw new Error('创建小说失败：未返回小说ID')
      ElMessage.success('添加成功')
    } else {
      const res = await updateNovel(novelForm.id, payload)
      if (res?.data === false) throw new Error('更新失败：未写入数据')
      ElMessage.success('更新成功')
    }

    if (coverFile.value && targetId) {
      const coverRes = await uploadNovelCover(targetId, coverFile.value)
      if (coverRes?.code !== 200 && !coverRes?.data) {
        throw new Error(coverRes?.message || '封面上传失败')
      }
    }

    await saveNovelWeeklySchedule(targetId, { items: [] })
    dialogVisible.value = false
    fetchNovelList()
  } catch (error) {
    console.error('保存小说失败', error)
    ElMessage.error(error?.message || '保存失败')
  }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(`确定删除《${row.title}》吗？此操作会同步删除文件与记录。`, '提示', { type: 'warning' })
    const res = await deleteNovel(row.id)
    if (res?.code === 200) {
      ElMessage.success('删除成功')
      fetchNovelList()
      return
    }
    ElMessage.error(res?.message || '删除失败')
  } catch (error) {
    if (error !== 'cancel') ElMessage.error(error?.message || '删除失败')
  }
}

async function handleStatusCommand(row, status) {
  const nextStatus = normalizeStatusValue(status)
  const currentStatus = normalizeStatusValue(row?.status)
  if (nextStatus === currentStatus) return
  try {
    await ElMessageBox.confirm(`确定将《${row.title}》状态调整为“${resolveStatusLabel(nextStatus)}”吗？`, '提示', { type: 'warning' })
    statusUpdatingId.value = row.id
    const res = await updateNovel(row.id, { status: nextStatus })
    if (res?.data === false) throw new Error('状态更新失败')
    row.status = nextStatus
    ElMessage.success('状态已更新')
  } catch (error) {
    if (error !== 'cancel') ElMessage.error(error?.message || '状态更新失败')
  } finally {
    statusUpdatingId.value = null
  }
}

const chapterDrawerVisible = ref(false)
const chapterList = ref([])
const chapterLoading = ref(false)
const currentNovel = ref(null)
const sortOrder = ref('asc')

function openChapterDrawer(row) {
  currentNovel.value = row
  chapterDrawerVisible.value = true
  fetchChapters()
}

async function fetchChapters() {
  if (!currentNovel.value?.id) return
  chapterLoading.value = true
  try {
    const { items } = await getNovelChaptersAdmin(currentNovel.value.id)
    const sorted = (items || []).slice().sort((a, b) => (a.orderNo || 0) - (b.orderNo || 0))
    chapterList.value = sortOrder.value === 'asc' ? sorted : sorted.reverse()
  } catch (error) {
    console.error('获取章节失败', error)
    ElMessage.error(error?.message || '获取章节失败')
  } finally {
    chapterLoading.value = false
  }
}

function toggleChapterOrder() {
  sortOrder.value = sortOrder.value === 'asc' ? 'desc' : 'asc'
  chapterList.value = chapterList.value.slice().reverse()
}

const chapterDialogVisible = ref(false)
const chapterDialogMode = ref('create')
const chapterForm = reactive({
  id: null,
  title: '',
  isVip: false,
  wordCount: 0,
  publishTime: '',
})

function openChapterDialog(row) {
  if (row) {
    chapterDialogMode.value = 'edit'
    Object.assign(chapterForm, {
      id: row.id,
      title: row.title,
      isVip: !!row.isVip,
      wordCount: row.wordCount || 0,
      publishTime: row.publishTime || '',
    })
  } else {
    chapterDialogMode.value = 'create'
    Object.assign(chapterForm, {
      id: null,
      title: '',
      isVip: false,
      wordCount: 0,
      publishTime: '',
    })
  }
  chapterDialogVisible.value = true
}

async function saveChapter() {
  if (!chapterForm.title) {
    ElMessage.warning('请填写章节标题')
    return
  }
  if (!currentNovel.value?.id) return
  try {
    const payload = {
      title: chapterForm.title,
      isVip: chapterForm.isVip,
      wordCount: chapterForm.wordCount,
      publishTime: chapterForm.publishTime,
    }
    const res = await updateChapter(currentNovel.value.id, chapterForm.id, payload)
    if (chapterForm.id && res?.data === false) throw new Error('保存章节失败')
    if (!chapterForm.id && !res?.data) throw new Error('创建章节失败')
    ElMessage.success('章节已保存')
    chapterDialogVisible.value = false
    fetchChapters()
  } catch (error) {
    console.error('保存章节失败', error)
    ElMessage.error(error?.message || '保存章节失败')
  }
}

async function handleDeleteChapter(row) {
  try {
    await ElMessageBox.confirm(`确定删除章节「${row.title}」吗？此操作不可恢复。`, '提示', { type: 'warning' })
    await deleteChapter(row.id)
    ElMessage.success('删除成功')
    fetchChapters()
  } catch (error) {
    if (error !== 'cancel') ElMessage.error(error?.message || '删除失败')
  }
}

async function toggleChapterPublish(row) {
  const action = row.publishTime ? '下架' : '上架'
  try {
    await ElMessageBox.confirm(`确定${action}章节「${row.title}」吗？`, '提示', { type: 'warning' })
    if (row.publishTime) {
      const res = await unpublishChapter(row.id)
      if (res?.data === false) throw new Error('下架失败')
      row.publishTime = null
    } else {
      const res = await publishChapter(row.id)
      if (res?.data === false) throw new Error('上架失败')
      row.publishTime = new Date().toISOString()
    }
    ElMessage.success(`${action}成功`)
  } catch (error) {
    if (error !== 'cancel') ElMessage.error(error?.message || `${action}失败`)
  }
}

const contentDialogVisible = ref(false)
const contentLoading = ref(false)
const contentSaving = ref(false)
const contentChapterId = ref(null)
const contentText = ref('')

async function openContentEditor(row) {
  const chapterId = row?.id
  if (!chapterId) {
    ElMessage.warning('章节ID无效')
    return
  }
  contentChapterId.value = chapterId
  contentText.value = ''
  contentDialogVisible.value = true
  contentLoading.value = true
  try {
    const { contentText: text } = await getChapterContentAdmin(chapterId)
    contentText.value = text || ''
  } catch (error) {
    console.error('获取章节内容失败', error)
    ElMessage.error(error?.message || '获取章节内容失败')
  } finally {
    contentLoading.value = false
  }
}

async function saveContent() {
  if (!contentChapterId.value) return
  contentSaving.value = true
  try {
    const res = await saveChapterContentAdmin(contentChapterId.value, contentText.value)
    if (res?.data === false) throw new Error('保存章节内容失败')
    ElMessage.success('章节内容已保存')
    contentDialogVisible.value = false
    fetchChapters()
  } catch (error) {
    console.error('保存章节内容失败', error)
    ElMessage.error(error?.message || '保存章节内容失败')
  } finally {
    contentSaving.value = false
  }
}

const importDialogVisible = ref(false)
const importForm = reactive({
  encoding: 'UTF-8',
  strategy: 'auto',
  regex: '',
  mode: 'append',
  startIndex: 1,
  isVip: false,
})
const importFileList = ref([])
const importFile = ref(null)
const importSubmitting = ref(false)
const importPolling = ref(false)
const importUploadProgress = ref(0)
const importStatusText = ref('')
let importCancelled = false

const importProgressStatusType = computed(() => {
  if (importStatusText.value && /失败|错误/i.test(importStatusText.value)) return 'exception'
  if (importUploadProgress.value >= 100 && !importPolling.value) return 'success'
  return undefined
})

function openImportDialog() {
  importCancelled = false
  importSubmitting.value = false
  importPolling.value = false
  importUploadProgress.value = 0
  importStatusText.value = ''
  importDialogVisible.value = true
}

function handleImportFileChange(file) {
  importFile.value = file.raw
  importFileList.value = [file]
}

function handleImportFileRemove() {
  importFile.value = null
  importFileList.value = []
}

async function pollNovelImportTask(taskId) {
  if (!taskId) return 'UNKNOWN'
  importPolling.value = true
  try {
    for (let i = 0; i < 80; i += 1) {
      if (importCancelled) return 'CANCELLED'
      const status = await getNovelImportTaskStatus(taskId)
      if (status?.progress != null) {
        importUploadProgress.value = Math.max(importUploadProgress.value, status.progress)
      }
      if (status?.status === 'COMPLETED') {
        importUploadProgress.value = 100
        importStatusText.value = '处理完成'
        return 'COMPLETED'
      }
      if (status?.status === 'FAILED') {
        throw new Error(status?.error || '导入失败')
      }
      importStatusText.value = '后台处理中，请稍候...'
      await new Promise(resolve => setTimeout(resolve, 1200))
    }
    importStatusText.value = '后台处理中，请稍后刷新查看结果'
    return 'TIMEOUT'
  } finally {
    importPolling.value = false
  }
}

async function submitImport() {
  if (!currentNovel.value?.id) return
  if (!importFile.value) {
    ElMessage.warning('请上传文件')
    return
  }
  importSubmitting.value = true
  importUploadProgress.value = 0
  importStatusText.value = ''
  importCancelled = false
  try {
    const resp = await startNovelImportTask(currentNovel.value.id, {
      file: importFile.value,
      encoding: importForm.encoding,
      strategy: importForm.strategy,
      regex: importForm.regex,
      mode: importForm.mode,
      startIndex: importForm.startIndex,
      isVip: importForm.isVip,
      onProgress: (progress) => {
        importUploadProgress.value = progress
      },
    })
    importStatusText.value = '上传完成，后台处理中...'
    const taskId = resp?.data?.taskId || resp?.taskId
    let taskState = 'COMPLETED'
    if (taskId) {
      taskState = await pollNovelImportTask(taskId)
    } else {
      importUploadProgress.value = 100
      importStatusText.value = '处理完成'
    }
    if (taskState === 'COMPLETED') {
      ElMessage.success('导入任务完成')
      importDialogVisible.value = false
      handleImportFileRemove()
      fetchChapters()
    } else if (taskState === 'TIMEOUT') {
      ElMessage.warning('导入任务仍在后台处理中，请稍后刷新章节列表')
    }
  } catch (error) {
    console.error('导入章节失败', error)
    importStatusText.value = error?.message || '导入失败'
    ElMessage.error(error?.message || '导入失败')
  } finally {
    importSubmitting.value = false
    importPolling.value = false
  }
}

onMounted(() => {
  fetchNovelList()
  fetchTagOptions()
})
</script>

<style scoped>
@import '@/styles/admin-action-btn.css';
.novel-manage { min-height: 100vh; padding: 16px 24px; background: #fff; }
.novel-title { font-size: 22px; font-weight: 700; margin: 0 0 14px; color: #1f2d3d; }
.novel-toolbar { display: flex; flex-wrap: wrap; gap: 12px; align-items: center; margin-bottom: 12px; }
.novel-input { width: 220px; }
.novel-info-panel { background: #fff; border: 1px solid #ebeef5; border-radius: 4px; overflow: hidden; }
.novel-info-header { padding: 10px 14px; font-size: 14px; color: #303133; border-bottom: 1px solid #ebeef5; background: #fff; }
.novel-info-list { padding: 14px; }
.novel-item { display: flex; align-items: flex-start; justify-content: space-between; gap: 16px; padding: 14px; border: 1px solid #ebeef5; border-radius: 4px; background: #fff; }
.novel-item + .novel-item { margin-top: 14px; }
.novel-item-cover { width: 120px; flex: 0 0 120px; }
.novel-item-cover-img { width: 120px; height: 160px; border-radius: 6px; overflow: hidden; background: #f2f2f2; }
.novel-item-cover-img :deep(img), .novel-item-cover-img :deep(.el-image__inner) { width: 100%; height: 100%; object-fit: cover; }
.novel-cover-placeholder { width: 120px; height: 160px; display: flex; align-items: center; justify-content: center; color: #999; font-size: 12px; background: #f2f2f2; border-radius: 6px; }
.novel-item-main { flex: 1; min-width: 0; }
.novel-item-title { font-size: 18px; font-weight: 700; color: #303133; margin-bottom: 6px; }
.novel-item-meta { font-size: 13px; color: #606266; line-height: 22px; display: flex; flex-wrap: wrap; gap: 6px; min-width: 0; }
.dot { color: #c0c4cc; }
.novel-item-actions { margin-top: 10px; display: flex; gap: 10px; flex-wrap: wrap; }
.novel-item-right { flex: 0 0 auto; padding-top: 2px; }
.novel-empty { padding: 28px 0; }
.novel-pagination { margin-top: 12px; display: flex; justify-content: flex-end; }
.novel-form { display: grid; grid-template-columns: repeat(2, 1fr); gap: 12px 16px; }
.novel-form .el-form-item { margin-bottom: 12px; }
.novel-form-full { grid-column: span 2; }
.cover-line { display: flex; gap: 10px; align-items: center; }
.cover-hint { margin-top: 6px; font-size: 12px; color: #909399; }
.drawer-header { display: flex; align-items: center; justify-content: space-between; gap: 8px; margin-bottom: 12px; }
.drawer-actions { display: flex; gap: 8px; }
.upload-icon { font-size: 32px; color: #409eff; }
.pg { margin-top: 8px; }
.upload-status-text { margin-top: 6px; font-size: 12px; color: #909399; }
</style>
