<template>
  <div class="game-manage">
    <h3 class="game-title">游戏列表管理</h3>

    <div class="toolbar">
      <el-input
        v-model="filters.keyword"
        placeholder="搜索游戏名称"
        clearable
        class="toolbar-input"
        @keyup.enter="handleSearch"
      />
      <el-select v-model="filters.status" placeholder="选择状态" clearable class="toolbar-select">
        <el-option label="草稿" :value="0" />
        <el-option label="上架" :value="1" />
        <el-option label="下架" :value="2" />
      </el-select>
      <el-select
        v-model="filters.platformCode"
        placeholder="平台筛选"
        clearable
        class="toolbar-select"
      >
        <el-option
          v-for="p in platformOptions"
          :key="p.code"
          :label="p.name"
          :value="p.code"
        />
      </el-select>
      <el-button type="primary" @click="handleSearch">查询</el-button>
      <el-button @click="resetFilters">重置</el-button>
      <el-button type="success" @click="openCreateDialog">新增游戏</el-button>
    </div>

    <el-table :data="tableData" v-loading="loading" border row-key="id" style="width: 100%">
      <el-table-column label="游戏信息" min-width="640">
        <template #default="{ row }">
          <div
            class="admin-card-row"
            :class="{ 'is-hover': hoverRowId === row.id }"
            @mouseenter="hoverRowId = row.id"
            @mouseleave="hoverRowId = null"
          >
            <div :class="['admin-card-thumb', getCoverThumbClass(row)]">
              <el-image
                :src="resolveGameCover(row)"
                fit="cover"
                :preview-src-list="resolveGameCover(row) ? [resolveGameCover(row)] : []"
                :preview-teleported="true"
                @load="(e) => onCoverLoad(row.id, e)"
              >
                <template #error>
                  <div class="admin-thumb-placeholder">无封面</div>
                </template>
              </el-image>
              <span v-if="getCoverRatioLabel(row)" class="cover-ratio-label">{{ getCoverRatioLabel(row) }}</span>
            </div>

            <div class="admin-card-info">
              <div class="admin-card-title-row">
                <div class="admin-card-title" :title="row.title">
                  {{ row.title || '未命名游戏' }}
                </div>
                <el-tag size="small" :type="statusTagType(row.status)">
                  {{ statusLabelMap[row.status] || '未知' }}
                </el-tag>
              </div>

              <div class="admin-card-meta">
                <span>游戏 ID：{{ row.id }}</span>
              </div>
              <div class="admin-card-meta">
                <span>平台：{{ Array.isArray(row.platformNames) ? row.platformNames.join(' / ') : '-' }}</span>
              </div>
              <div class="admin-card-meta">
                <span>发售日期：{{ row.releaseDate || '-' }}</span>
                <span>浏览：{{ row.viewCount ?? 0 }}</span>
              </div>
              <div class="admin-card-meta">
                <span>创建时间：{{ row.uploadTime || '-' }}</span>
              </div>

              <div
                class="admin-card-action-bar"
                :class="{
                  'is-visible': adminSettings.actionButtonMode === 'always' || hoverRowId === row.id,
                }"
              >
                <div class="admin-card-action-buttons">
                  <el-button
                    class="admin-card-action-btn"
                    type="primary"
                    size="small"
                    @click="openEditDialog(row)"
                  >
                    编辑信息
                  </el-button>
                  <el-button
                    class="admin-card-action-btn"
                    size="small"
                    @click="openRelationDialog(row)"
                  >
                    关联内容
                  </el-button>
                  <el-button
                    class="admin-card-action-btn"
                    type="warning"
                    size="small"
                    @click="toggleStatus(row)"
                  >
                    {{ Number(row.status) === 1 ? '下架' : '上架' }}
                  </el-button>
                  <el-button
                    class="admin-card-delete-btn"
                    type="danger"
                    size="small"
                    @click="deleteRow(row)"
                  >
                    删除
                  </el-button>
                </div>
              </div>
            </div>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <div class="pagination">
      <el-pagination
        v-model:page-size="pagination.pageSize"
        v-model:current-page="pagination.pageNum"
        layout="prev, pager, next, sizes, jumper"
        :total="pagination.total"
        @current-change="fetchList"
        @size-change="fetchList"
      />
    </div>

    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑游戏' : '新增游戏'"
      width="720px"
      destroy-on-close
      :before-close="handleDialogBeforeClose"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px" class="game-form">
        <el-form-item label="游戏名称" prop="title">
          <el-input v-model="form.title" placeholder="请输入游戏名称" />
        </el-form-item>

        <el-form-item label="简介">
          <el-input v-model="form.descrBrief" type="textarea" :rows="2" placeholder="游戏简介" />
        </el-form-item>

        <el-form-item label="封面" prop="coverUrl">
          <CoverUploadCropper
            v-model="coverModel"
            :pending-file="form.pendingCoverFile"
            :uploader="uploadGameCover"
            :aspect-ratios="coverAspectRatios"
            defer-upload
            @update:pending-file="val => form.pendingCoverFile = val"
          />
        </el-form-item>

        <el-form-item label="是否显示到横幅">
          <el-switch v-model="form.showBanner" />
        </el-form-item>

        <el-form-item v-if="form.showBanner" label="横幅封面">
          <CoverUploadCropper
            v-model="bannerModel"
            :pending-file="form.pendingBannerFile"
            :uploader="uploadGameBanner"
            :aspect-ratios="bannerAspectRatios"
            defer-upload
            @update:pending-file="val => form.pendingBannerFile = val"
          />
        </el-form-item>

        <el-form-item label="官网地址">
          <el-input v-model="form.officialUrl" placeholder="游戏官网链接" />
        </el-form-item>

        <el-form-item label="游戏介绍">
          <el-input v-model="form.description" type="textarea" :rows="6" placeholder="游戏详细介绍" />
        </el-form-item>

        <el-form-item label="开发商">
          <el-input v-model="form.developer" placeholder="开发商名称" />
        </el-form-item>

        <el-form-item label="发行商">
          <el-input v-model="form.publisher" placeholder="发行商名称" />
        </el-form-item>

        <el-form-item label="发售日期">
          <el-date-picker
            v-model="form.releaseDate"
            type="date"
            placeholder="选择发售日期"
            style="width: 100%"
            value-format="YYYY-MM-DD"
          />
        </el-form-item>

        <el-form-item label="支持平台">
          <el-button type="primary" plain @click="openPlatformDialog">选择平台</el-button>
          <span v-if="form.platformCodes.length" class="selected-tags-text">{{ platformDisplayNames }}</span>
        </el-form-item>

        <el-form-item label="标签">
          <el-button type="primary" plain @click="openTagDialog">选择标签</el-button>
          <span v-if="form.tagIds.length" class="selected-tags-text">{{ tagDisplayNames }}（已选 {{ form.tagIds.length }} 个，最多 4 个）</span>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="requestDialogClose">取消</el-button>
        <el-button type="primary" @click="submitForm">确认</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="tagDialogVisible" title="选择标签" width="560px" destroy-on-close>
      <el-input v-model="tagSearchKeyword" placeholder="搜索标签名称" clearable class="dialog-search" />
      <el-checkbox-group v-model="tagDialogSelectedIds" class="tag-grid">
        <el-checkbox
          v-for="item in filteredTagOptions"
          :key="item.id"
          :label="item.id"
        >
          {{ item.name }}
        </el-checkbox>
      </el-checkbox-group>
      <template #footer>
        <span class="dialog-footer-hint">最多选择 4 个标签</span>
        <el-button @click="tagDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmTagDialog">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="platformDialogVisible" title="选择平台" width="560px" destroy-on-close>
      <el-input v-model="platformSearchKeyword" placeholder="搜索平台" clearable class="dialog-search" />
      <el-checkbox-group v-model="platformDialogSelectedCodes" class="tag-grid">
        <el-checkbox
          v-for="item in filteredPlatformOptions"
          :key="item.code"
          :label="item.code"
        >
          {{ item.name }}
        </el-checkbox>
      </el-checkbox-group>
      <template #footer>
        <el-button @click="platformDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmPlatformDialog">确定</el-button>
      </template>
    </el-dialog>

    <ContentRelationDialog
      v-model:visible="relationDialogVisible"
      :content-id="relationTargetId"
      :content-type="5"
    />
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminRequest } from '@/api/adminRequest'
import { listTags } from '@/api/tag.js'
import CoverUploadCropper from '@/components/music/CoverUploadCropper.vue'
import ContentRelationDialog from '@/components/admin/ContentRelationDialog.vue'
import { toAbsoluteUrl, uploadCover } from '@/api/animeApi.js'
import { useAdminSettings } from '@/js/adminSettings.js'
import '@/assets/styles/admin-card.css'

const tableData = ref([])
const loading = ref(false)
const hoverRowId = ref(null)

const { getSettings } = useAdminSettings()
const adminSettings = getSettings()

const filters = reactive({
  keyword: '',
  status: null,
  platformCode: '',
})

const pagination = reactive({
  pageNum: 1,
  pageSize: 10,
  total: 0,
})

const dialogVisible = ref(false)
const isEdit = ref(false)
const currentId = ref(null)
const relationDialogVisible = ref(false)
const relationTargetId = ref(null)
const formRef = ref()
const dialogSnapshot = ref('')

const form = reactive({
  title: '',
  descrBrief: '',
  coverUrl: '',
  pendingCoverFile: null,
  releaseDate: '',
  showBanner: false,
  coverBannerUrl: '',
  pendingBannerFile: null,
  officialUrl: '',
  description: '',
  developer: '',
  publisher: '',
  platformCodes: [],
  tagIds: [],
  status: 1,
})

const rules = {
  title: [{ required: true, message: '请输入游戏名称', trigger: 'blur' }],
  coverUrl: [{ required: true, message: '请上传封面', trigger: 'change' }],
}

const coverAspectRatios = [
  { label: '16:9', value: '16:9', ratio: 16 / 9, width: 1280, height: 720 },
  { label: '9:16', value: '9:16', ratio: 9 / 16, width: 1080, height: 1920 },
  { label: '3:4', value: '3:4', ratio: 3 / 4, width: 1200, height: 1600 },
  { label: 'A5', value: 'A5', ratio: 148 / 210, width: 1480, height: 2100 },
  { label: '1:1', value: '1:1', ratio: 1, width: 1080, height: 1080 },
  { label: '4:3', value: '4:3', ratio: 4 / 3, width: 1200, height: 900 },
]

const bannerAspectRatios = [
  { label: '21:9', value: '21:9', ratio: 21 / 9, width: 2100, height: 900 },
]

const tagOptions = ref([])
const platformOptions = ref([])

const tagDialogVisible = ref(false)
const platformDialogVisible = ref(false)
const tagDialogSelectedIds = ref([])
const platformDialogSelectedCodes = ref([])
const tagSearchKeyword = ref('')
const platformSearchKeyword = ref('')

const filteredTagOptions = computed(() => {
  const list = tagOptions.value
  const kw = (tagSearchKeyword.value || '').trim().toLowerCase()
  let out = kw ? list.filter((it) => (it.name || '').toLowerCase().includes(kw)) : list
  return out
})

const filteredPlatformOptions = computed(() => {
  const list = platformOptions.value
  const kw = (platformSearchKeyword.value || '').trim().toLowerCase()
  let out = kw ? list.filter((it) => (it.name || '').toLowerCase().includes(kw) || (it.code || '').toLowerCase().includes(kw)) : list
  return out
})

const platformDisplayNames = computed(() => {
  const codes = form.platformCodes || []
  return codes.map((code) => platformOptions.value.find((p) => p.code === code)?.name || code).join('、')
})

const tagDisplayNames = computed(() => {
  const ids = form.tagIds || []
  return ids.map((id) => tagOptions.value.find((t) => t.id == id)?.name || String(id)).join('、')
})

const coverModel = computed({
  get: () => {
    if (!form.coverUrl) return ''
    if (form.coverUrl.startsWith('blob:') || form.coverUrl.startsWith('data:')) return form.coverUrl
    return toAbsoluteUrl(form.coverUrl)
  },
  set: (value) => {
    form.coverUrl = value
  },
})

const bannerModel = computed({
  get: () => {
    if (!form.coverBannerUrl) return ''
    if (form.coverBannerUrl.startsWith('blob:') || form.coverBannerUrl.startsWith('data:')) return form.coverBannerUrl
    return toAbsoluteUrl(form.coverBannerUrl)
  },
  set: (value) => {
    form.coverBannerUrl = value
  },
})

const statusLabelMap = {
  0: '草稿',
  1: '上架',
  2: '下架',
}

const statusTagType = (status) => {
  const n = Number(status)
  if (n === 1) return 'success'
  if (n === 2) return 'info'
  return 'warning'
}

const coverRatioMap = ref({})

function onCoverLoad(rowId, e) {
  const img = e?.target
  if (!img || !img.naturalWidth || !img.naturalHeight) return
  const ratio = img.naturalWidth / img.naturalHeight
  coverRatioMap.value[rowId] = ratio
}

const RATIO_A5 = 148 / 210
const RATIO_16_9 = 16 / 9
const RATIO_1_1 = 1
const RATIO_TOLERANCE = 0.08

function getCoverThumbClass(row) {
  const r = coverRatioMap.value[row?.id]
  if (r == null) return 'admin-card-thumb-a5'
  if (Math.abs(r - RATIO_1_1) < RATIO_TOLERANCE) return 'admin-card-thumb-1x1'
  if (Math.abs(r - RATIO_A5) < RATIO_TOLERANCE) return 'admin-card-thumb-a5'
  if (Math.abs(r - RATIO_16_9) < RATIO_TOLERANCE) return 'admin-card-thumb-16x9'
  if (Math.abs(r - 1 / RATIO_16_9) < RATIO_TOLERANCE) return 'admin-card-thumb-a5'
  return 'admin-card-thumb-a5'
}

function getCoverRatioLabel(row) {
  const r = coverRatioMap.value[row?.id]
  if (r == null) return ''
  if (Math.abs(r - RATIO_1_1) < RATIO_TOLERANCE) return '1:1'
  if (Math.abs(r - RATIO_A5) < RATIO_TOLERANCE) return 'A5'
  if (Math.abs(r - RATIO_16_9) < RATIO_TOLERANCE) return '16:9'
  if (Math.abs(r - 4 / 3) < RATIO_TOLERANCE) return '4:3'
  if (Math.abs(r - 3 / 4) < RATIO_TOLERANCE) return '3:4'
  return ''
}

const resolveGameCover = (row) => {
  const url = row?.coverUrl || row?.cover || ''
  return url ? toAbsoluteUrl(url) : ''
}

function unwrapData(resp) {
  if (resp && typeof resp === 'object' && 'data' in resp && resp.data && !Array.isArray(resp.data)) {
    return resp.data
  }
  return resp
}

async function uploadGameCover(file) {
  const res = await uploadCover({ file, type: 'game', title: form.title || 'game-cover' })
  return res?.data || ''
}

async function uploadGameBanner(file) {
  const res = await uploadCover({ file, type: 'game', title: (form.title || 'game') + '-banner' })
  return res?.data || ''
}

function openTagDialog() {
  tagDialogSelectedIds.value = [...(form.tagIds || [])]
  tagSearchKeyword.value = ''
  tagDialogVisible.value = true
}

function openPlatformDialog() {
  platformDialogSelectedCodes.value = [...(form.platformCodes || [])]
  platformSearchKeyword.value = ''
  platformDialogVisible.value = true
}

function confirmTagDialog() {
  const ids = tagDialogSelectedIds.value
  form.tagIds = ids.length > 4 ? ids.slice(0, 4) : ids
  tagDialogVisible.value = false
}

function confirmPlatformDialog() {
  form.platformCodes = [...platformDialogSelectedCodes.value]
  platformDialogVisible.value = false
}

const handleSearch = () => {
  pagination.pageNum = 1
  fetchList()
}

const resetFilters = () => {
  filters.keyword = ''
  filters.status = null
  filters.platformCode = ''
  pagination.pageNum = 1
  fetchList()
}

const fetchList = async () => {
  loading.value = true
  try {
    const params = {
      pageNo: pagination.pageNum,
      pageSize: pagination.pageSize,
    }
    if (filters.keyword && filters.keyword.trim()) params.keyword = filters.keyword.trim()
    if (filters.status != null && filters.status !== '') params.status = filters.status
    if (filters.platformCode && filters.platformCode.trim()) params.platformCode = filters.platformCode.trim()
    const resp = await adminRequest.get('/game/list', { params })
    const body = unwrapData(resp)
    const raw = body?.records || body?.list || []
    const seenIds = new Set()
    tableData.value = raw
      .filter((item) => {
        const id = item?.id ?? item?.gameId
        if (id == null) return true
        if (seenIds.has(id)) return false
        seenIds.add(id)
        return true
      })
      .map((item) => ({
        ...item,
        coverUrl: item?.coverUrl || item?.cover || '',
      }))
    pagination.total = Number(body?.total || 0)
  } catch (error) {
    ElMessage.error(error?.message || '获取游戏列表失败')
  } finally {
    loading.value = false
  }
}

const fetchPlatforms = async () => {
  try {
    const res = await adminRequest.get('/game/platform/list')
    const body = unwrapData(res)
    platformOptions.value = Array.isArray(body) ? body : []
  } catch (error) {
    console.error('加载游戏平台失败', error)
    platformOptions.value = []
  }
}

const fetchTags = async () => {
  try {
    const res = await listTags()
    const list = Array.isArray(res) ? res : []
    tagOptions.value = list
      .map((it) => {
        if (it && typeof it === 'object') {
          return { id: it.id, name: it.name || it.label || String(it.id) }
        }
        return null
      })
      .filter(Boolean)
  } catch (error) {
    console.error('加载标签失败', error)
  }
}

const resetForm = () => {
  formRef.value?.clearValidate()
  Object.assign(form, {
    title: '',
    descrBrief: '',
    coverUrl: '',
    pendingCoverFile: null,
    releaseDate: '',
    showBanner: false,
    coverBannerUrl: '',
    pendingBannerFile: null,
    officialUrl: '',
    description: '',
    developer: '',
    publisher: '',
    platformCodes: [],
    tagIds: [],
    status: 1,
  })
}

const buildDialogSnapshot = () => JSON.stringify({ form: { ...form } })
const markDialogSnapshot = () => {
  dialogSnapshot.value = buildDialogSnapshot()
}
const isDialogDirty = () => dialogVisible.value && dialogSnapshot.value && buildDialogSnapshot() !== dialogSnapshot.value

const openCreateDialog = () => {
  isEdit.value = false
  currentId.value = null
  resetForm()
  dialogVisible.value = true
  markDialogSnapshot()
}

const openRelationDialog = (row) => {
  relationTargetId.value = row.id
  relationDialogVisible.value = true
}

const openEditDialog = async (row) => {
  isEdit.value = true
  currentId.value = row.id
  try {
    const detailResp = await adminRequest.get(`/game/${row.id}`)
    const detail = unwrapData(detailResp)
    Object.assign(form, {
      title: detail?.title || row.title || '',
      descrBrief: detail?.descrBrief || row.descrBrief || '',
      coverUrl: detail?.coverUrl || row.coverUrl || '',
      pendingCoverFile: null,
      showBanner: !!detail?.showBanner || !!detail?.coverBannerUrl,
      coverBannerUrl: detail?.coverBannerUrl || '',
      pendingBannerFile: null,
      officialUrl: detail?.officialUrl || '',
      description: detail?.description || '',
      developer: detail?.developer || '',
      publisher: detail?.publisher || '',
      platformCodes: Array.isArray(detail?.platformCodes) ? detail.platformCodes : [],
      releaseDate: detail?.releaseDate || row.releaseDate || '',
      tagIds: Array.isArray(detail?.tagIds) ? detail.tagIds : [],
      status: detail?.status ?? row.status ?? 1,
    })
  } catch (error) {
    ElMessage.error(error?.message || '获取游戏详情失败')
    return
  }
  dialogVisible.value = true
  markDialogSnapshot()
}

const handleDialogBeforeClose = (done) => {
  if (!isDialogDirty()) {
    done()
    return
  }
  ElMessageBox.confirm('当前内容尚未保存，确定离开吗？', '提示', { type: 'warning' })
    .then(() => done())
    .catch(() => {})
}

const requestDialogClose = () => {
  if (!isDialogDirty()) {
    dialogVisible.value = false
    resetForm()
    return
  }
  ElMessageBox.confirm('当前内容尚未保存，确定离开吗？', '提示', { type: 'warning' })
    .then(() => {
      dialogVisible.value = false
      resetForm()
    })
    .catch(() => {})
}

const submitForm = () => {
  formRef.value?.validate(async (valid) => {
    if (!valid) return
    try {
      if (form.showBanner) {
        const bannerResp = await adminRequest.get('/game/banner-list').catch(() => ({ data: [] }))
        const bannerList = Array.isArray(bannerResp?.data) ? bannerResp.data : []
        if (bannerList.length >= 5) {
          const currentInList = isEdit.value && currentId.value && bannerList.some((item) => item.id == currentId.value)
          if (!currentInList) {
            const oldest = bannerList[0]
            if (!oldest?.id) {
              ElMessage.error('无法获取当前横幅列表')
              return
            }
            const title = oldest.title || '该游戏'
            try {
              await ElMessageBox.confirm(
                `现在横幅显示已经到达上限，是否要将「${title}」移除？`,
                '提示',
                { type: 'warning', confirmButtonText: '确认', cancelButtonText: '取消' }
              )
              await adminRequest.patch(`/game/${oldest.id}/clear-banner`)
            } catch (e) {
              if (e === 'cancel') return
              throw e
            }
          }
        }
      }

      let coverUrl = form.coverUrl
      if (form.pendingCoverFile) {
        coverUrl = await uploadGameCover(form.pendingCoverFile)
        form.coverUrl = coverUrl
        form.pendingCoverFile = null
      }

      let coverBannerUrl = form.showBanner ? form.coverBannerUrl : ''
      if (form.showBanner && form.pendingBannerFile) {
        coverBannerUrl = await uploadGameBanner(form.pendingBannerFile)
        form.coverBannerUrl = coverBannerUrl
        form.pendingBannerFile = null
      }

      const payload = {
        ...form,
        coverUrl: coverUrl || '',
        showBanner: !!form.showBanner,
        coverBannerUrl: form.showBanner ? (coverBannerUrl || '') : '',
      }
      delete payload.pendingCoverFile
      delete payload.pendingBannerFile

      if (isEdit.value && currentId.value) {
        await adminRequest.put(`/game/${currentId.value}`, payload)
        ElMessage.success('更新成功')
      } else {
        await adminRequest.post('/game', payload)
        ElMessage.success('新增成功')
      }
      dialogVisible.value = false
      resetForm()
      dialogSnapshot.value = ''
      fetchList()
    } catch (error) {
      ElMessage.error(error?.message || '提交失败')
    }
  })
}

const toggleStatus = async (row) => {
  const targetStatus = Number(row.status) === 1 ? 2 : 1
  try {
    await adminRequest.patch(`/game/${row.id}/status`, { status: targetStatus })
    ElMessage.success('状态已更新')
    fetchList()
  } catch (error) {
    ElMessage.error(error?.message || '更新状态失败')
  }
}

const deleteRow = async (row) => {
  try {
    await ElMessageBox.confirm(`确定要删除《${row.title}》吗？`, '提示', { type: 'warning' })
    await adminRequest.delete(`/game/${row.id}`)
    ElMessage.success('删除成功')
    fetchList()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(error?.message || '删除失败')
    }
  }
}

onMounted(() => {
  fetchList()
  fetchPlatforms()
  fetchTags()
})

watch(() => dialogVisible.value, (visible) => {
  if (!visible) {
    dialogSnapshot.value = ''
  }
})
</script>

<style scoped>
.game-manage {
  padding: 16px 12px;
}

.game-title {
  font-size: 20px;
  font-weight: 600;
  margin-bottom: 12px;
}

.toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 16px;
  align-items: center;
}

.pagination {
  margin-top: 16px;
  display: flex;
  justify-content: center;
}

.toolbar-input {
  width: 200px;
}

.toolbar-select {
  width: 140px;
}

.game-form {
  padding-right: 12px;
}

.thumb-placeholder {
  width: 80px;
  height: 80px;
  border: 1px dashed #dcdfe6;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #999;
  font-size: 12px;
}

.game-manage :deep(.game-id-column .cell) {
  white-space: nowrap;
  word-break: keep-all;
}

.cover-ratio-label {
  position: absolute;
  right: 4px;
  bottom: 4px;
  font-size: 11px;
  color: #fff;
  background: rgba(0, 0, 0, 0.6);
  padding: 2px 6px;
  border-radius: 4px;
}

.dialog-search {
  margin-bottom: 12px;
}

.tag-grid {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 8px 12px;
  max-height: 320px;
  overflow-y: auto;
}

.dialog-footer-hint {
  font-size: 12px;
  color: #909399;
  margin-right: 12px;
}

.selected-tags-text {
  margin-left: 8px;
  font-size: 12px;
  color: #606266;
}
</style>
