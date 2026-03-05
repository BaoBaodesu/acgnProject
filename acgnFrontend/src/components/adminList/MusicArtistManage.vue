<template>
  <div class="music-manage">
    <h3 class="music-title">艺人管理</h3>

    <div class="toolbar">
      <el-input
        v-model="artistKeyword"
        placeholder="搜索艺人名称"
        clearable
        class="toolbar-input"
        @keyup.enter="fetchArtists"
      />
      <el-input
        v-model="artistType"
        placeholder="艺人类型"
        clearable
        class="toolbar-input"
        @keyup.enter="fetchArtists"
      />
      <el-button type="primary" @click="fetchArtists">查询</el-button>
      <el-button @click="resetArtistFilters">重置</el-button>
      <el-button type="success" @click="openArtistDialog()">新增艺人</el-button>
    </div>

    <el-table
        :data="artistList"
        border
        stripe
        v-loading="artistLoading"
        style="width: 100%; table-layout: fixed;"
        row-key="id"
    >
      <el-table-column label="艺人信息" min-width="720">
        <template #default="{ row }">
          <div
              class="admin-card-row"
              :class="{ 'is-hover': hoverRowId === row.id }"
              @mouseenter="hoverRowId = row.id"
              @mouseleave="hoverRowId = null"
          >
            <!-- 1:1 头像 -->
            <div class="admin-card-thumb admin-card-thumb-1x1">
              <el-image
                  v-if="resolveAvatar(row.avatar)"
                  :src="resolveAvatar(row.avatar)"
                  fit="cover"
                  :preview-src-list="[resolveAvatar(row.avatar)]"
                  :preview-teleported="true"
              >
                <template #error>
                  <div class="admin-thumb-placeholder">无头像</div>
                </template>
              </el-image>
              <div v-else class="admin-thumb-placeholder">无头像</div>
            </div>

            <!-- 信息 -->
            <div class="admin-card-info">
              <div class="admin-card-title-row">
                <div class="admin-card-title" :title="row.name || '-'">
                  {{ row.name || '-' }}
                </div>
                <el-tag type="info">{{ row.type || '未分类' }}</el-tag>
              </div>

              <div class="admin-card-meta">
                <span>ID：{{ row.id }}</span>
                <span>国籍：{{ row.nationality || '-' }}</span>
                <span>生日：{{ row.birthDate || '-' }}</span>
              </div>

              <div v-if="row.description" class="admin-card-desc">
                {{ row.description }}
              </div>

              <!-- 操作按钮：按专辑管理的 hover 显示 -->
              <div
                  class="admin-card-action-bar"
                  :class="{ 'is-visible': actionButtonMode === 'always' || hoverRowId === row.id }"
              >
                <div class="admin-card-action-buttons">
                  <el-button
                      class="admin-card-action-btn"
                      type="primary"
                      size="small"
                      @click="openArtistDialog(row)"
                  >
                    编辑
                  </el-button>
                  <el-button
                      class="admin-card-delete-btn"
                      type="danger"
                      size="small"
                      @click="handleArtistDelete(row)"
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
      <span class="pagination-label">Jump to</span>
      <el-pagination
        v-model:current-page="artistPage"
        v-model:page-size="artistPageSize"
        layout="prev, pager, next, jumper"
        :total="artistTotal"
        @current-change="fetchArtists"
      />
    </div>

    <el-dialog
      v-model="artistDialogVisible"
      :title="artistDialogMode === 'create' ? '新增艺人' : '编辑艺人'"
      width="640px"
      destroy-on-close
    >
      <el-form :model="artistForm" label-width="100px" class="music-form">
        <div class="form-grid">
          <el-form-item label="艺人名称" class="full">
            <el-input v-model="artistForm.name" placeholder="请输入艺人名称" />
          </el-form-item>
          <el-form-item label="类型">
            <el-input v-model="artistForm.type" placeholder="歌手/作曲等" />
          </el-form-item>
          <el-form-item label="国籍">
            <el-input v-model="artistForm.nationality" placeholder="国籍" />
          </el-form-item>
          <el-form-item label="生日">
            <el-date-picker
              v-model="artistForm.birthDate"
              type="date"
              placeholder="选择日期"
              style="width: 100%"
              value-format="YYYY-MM-DD"
            />
          </el-form-item>
          <el-form-item label="头像" class="full">
            <CoverUploadCropper
              v-model="artistAvatarModel"
              v-model:pendingFile="artistAvatarPending"
              :uploader="uploadArtistAvatar"
              :defer-upload="true"
            />
          </el-form-item>
          <el-form-item label="简介" class="full">
            <el-input v-model="artistForm.description" type="textarea" rows="3" />
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="artistDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="artistSaving" @click="saveArtist">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useAdminSettings } from '@/js/adminSettings.js'
import { toAbsoluteUrl } from '@/api/animeApi'
import {
  createAdminArtist,
  deleteAdminArtist,
  fetchAdminArtists,
  updateAdminArtist,
  uploadArtistAvatar,
} from '@/api/adminMusicApi'
import CoverUploadCropper from '../music/CoverUploadCropper.vue'

const DEFAULT_ACTION_BUTTON_MODE = 'hover'
const { getSettings } = useAdminSettings()
const adminSettings = getSettings()
const actionButtonMode = computed(() => {
  return adminSettings?.actionButtonMode ?? DEFAULT_ACTION_BUTTON_MODE
})

const hoverRowId = ref(null)
const artistKeyword = ref('')
const artistType = ref('')
const artistList = ref([])
const artistLoading = ref(false)
const artistPage = ref(1)
const artistPageSize = ref(10)
const artistTotal = ref(0)
const artistDialogVisible = ref(false)
const artistDialogMode = ref('create')
const artistSaving = ref(false)
const artistAvatarPending = ref(null)

const artistForm = reactive({
  id: null,
  name: '',
  avatar: '',
  description: '',
  birthDate: '',
  nationality: '',
  type: '',
})

const artistAvatarModel = computed({
  get: () => {
    if (!artistForm.avatar) return ''
    if (artistForm.avatar.startsWith('blob:') || artistForm.avatar.startsWith('data:')) {
      return artistForm.avatar
    }
    return toAbsoluteUrl(artistForm.avatar)
  },
  set: (value) => { artistForm.avatar = value },
})

const resolveAvatar = (avatar) => {
  if (!avatar) return ''
  return toAbsoluteUrl(avatar)
}

const resetArtistForm = () => {
  artistForm.id = null
  artistForm.name = ''
  artistForm.avatar = ''
  artistForm.description = ''
  artistForm.birthDate = ''
  artistForm.nationality = ''
  artistForm.type = ''
  artistAvatarPending.value = null
}

const openArtistDialog = (row) => {
  if (row?.id) {
    artistDialogMode.value = 'edit'
    artistForm.id = row.id
    artistForm.name = row.name || ''
    artistForm.avatar = row.avatar || ''
    artistForm.description = row.description || ''
    artistForm.birthDate = row.birthDate || ''
    artistForm.nationality = row.nationality || ''
    artistForm.type = row.type || ''
    artistAvatarPending.value = null
  } else {
    artistDialogMode.value = 'create'
    resetArtistForm()
  }
  artistDialogVisible.value = true
}

const fetchArtists = async () => {
  artistLoading.value = true
  try {
    const response = await fetchAdminArtists({
      pageNo: artistPage.value,
      pageSize: artistPageSize.value,
      keyword: artistKeyword.value || undefined,
      type: artistType.value || undefined,
    })
    const items = Array.isArray(response?.items) ? response.items : []
    const totalFromApi = response?.total
    const safeTotal = Number(totalFromApi ?? items.length)
    artistList.value = items
    artistTotal.value = Number.isFinite(safeTotal) && safeTotal > 0 ? safeTotal : items.length
  } catch (error) {
    ElMessage.error(error?.message || '获取艺人列表失败')
  } finally {
    artistLoading.value = false
  }
}

const resetArtistFilters = () => {
  artistKeyword.value = ''
  artistType.value = ''
  artistPage.value = 1
  fetchArtists()
}

const saveArtist = async () => {
  if (!artistForm.name.trim()) {
    ElMessage.warning('请填写艺人名称')
    return
  }
  artistSaving.value = true
  try {
    let avatarValue = artistForm.avatar
    if (artistAvatarPending.value && artistForm.id) {
      const resp = await uploadArtistAvatar(artistAvatarPending.value, artistForm.id)
      avatarValue = typeof resp === 'string' ? resp : (resp?.url || resp?.data?.url || resp?.data || '')
      if (!avatarValue) {
        throw new Error('上传头像失败：未返回头像地址')
      }
      artistForm.avatar = avatarValue
      artistAvatarPending.value = null
    }
    if (avatarValue?.startsWith('blob:') || avatarValue?.startsWith('data:')) {
      avatarValue = ''
    }
    const payload = {
      name: artistForm.name.trim(),
      avatar: avatarValue || undefined,
      description: artistForm.description || undefined,
      birthDate: artistForm.birthDate || undefined,
      nationality: artistForm.nationality || undefined,
      type: artistForm.type || undefined,
    }
    if (artistDialogMode.value === 'create') {
      if (!avatarValue) {
        delete payload.avatar
      }
      const createdId = await createAdminArtist(payload)
      if (artistAvatarPending.value) {
        const resp = await uploadArtistAvatar(artistAvatarPending.value, createdId)
        const uploadedAvatar = typeof resp === 'string' ? resp : (resp?.url || resp?.data?.url || resp?.data || '')
        if (!uploadedAvatar) {
          throw new Error('Avatar upload failed: empty url')
        }
        await updateAdminArtist(createdId, { avatar: uploadedAvatar })
        artistForm.avatar = uploadedAvatar
        artistAvatarPending.value = null
      }
      ElMessage.success('新增艺人成功')
    } else if (artistForm.id) {
      await updateAdminArtist(artistForm.id, payload)
      ElMessage.success('更新艺人成功')
    }
    artistDialogVisible.value = false
    fetchArtists()
  } catch (error) {
    ElMessage.error(error?.message || '保存失败')
  } finally {
    artistSaving.value = false
  }
}

const handleArtistDelete = async (row) => {
  if (!row?.id) return
  try {
    await ElMessageBox.confirm('确定删除该艺人吗？', '提示', { type: 'warning' })
    await deleteAdminArtist(row.id)
    ElMessage.success('删除成功')
    fetchArtists()
  } catch (error) {
    if (error !== 'cancel' && error?.message) {
      ElMessage.error(error.message)
    }
  }
}

onMounted(() => {
  fetchArtists()
})
</script>

<style scoped>
.toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  align-items: center;
  margin-bottom: 16px;
}
.music-manage { padding: 16px 12px; }
.music-title { font-size: 20px; font-weight: 600; margin-bottom: 12px; }

.toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  align-items: center;
  margin-bottom: 16px;
}

/* 关键：补上这一句，艺人管理才会像专辑管理那样紧凑一排 */
.toolbar-input { width: 220px; }

.pagination {
  margin-top: 16px;
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 10px;
}
.pagination-label {
  font-size: 13px;
  color: #909399;
}

.music-form { padding-right: 12px; }
.form-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 12px 16px; }
.form-grid .full { grid-column: 1 / -1; }

</style>
