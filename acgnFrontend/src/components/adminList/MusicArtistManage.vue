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
      row-key="id"
      v-loading="artistLoading"
    >
      <el-table-column prop="id" label="ID" width="120" />
      <el-table-column label="艺人" min-width="220">
        <template #default="{ row }">
          <div class="flex items-center gap-3">
            <el-avatar :size="36" :src="resolveAvatar(row.avatar)" />
            <div>
              <div class="font-medium">{{ row.name || '-' }}</div>
              <div class="text-xs text-gray-500">{{ row.type || '未分类' }}</div>
            </div>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="nationality" label="国籍" min-width="120" />
      <el-table-column prop="birthDate" label="生日" min-width="140" />
      <el-table-column prop="description" label="简介" min-width="240" show-overflow-tooltip />
      <el-table-column label="操作" width="220" fixed="right">
        <template #default="{ row }">
          <el-space :size="8">
            <el-button type="primary" size="small" @click="openArtistDialog(row)">编辑</el-button>
            <el-button type="danger" size="small" @click="handleArtistDelete(row)">删除</el-button>
          </el-space>
        </template>
      </el-table-column>
    </el-table>

    <div class="pagination">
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
          <el-form-item label="头像链接" class="full">
            <el-input v-model="artistForm.avatar" placeholder="头像链接" />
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
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { toAbsoluteUrl } from '@/api/animeApi'
import {
  createAdminArtist,
  deleteAdminArtist,
  fetchAdminArtists,
  updateAdminArtist,
} from '@/api/adminMusicApi'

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

const artistForm = reactive({
  id: null,
  name: '',
  avatar: '',
  description: '',
  birthDate: '',
  nationality: '',
  type: '',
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
  } else {
    artistDialogMode.value = 'create'
    resetArtistForm()
  }
  artistDialogVisible.value = true
}

const fetchArtists = async () => {
  artistLoading.value = true
  try {
    const { items, total } = await fetchAdminArtists({
      pageNo: artistPage.value,
      pageSize: artistPageSize.value,
      keyword: artistKeyword.value || undefined,
      type: artistType.value || undefined,
    })
    artistList.value = items
    artistTotal.value = total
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
    const payload = {
      name: artistForm.name.trim(),
      avatar: artistForm.avatar || undefined,
      description: artistForm.description || undefined,
      birthDate: artistForm.birthDate || undefined,
      nationality: artistForm.nationality || undefined,
      type: artistForm.type || undefined,
    }
    if (artistDialogMode.value === 'create') {
      await createAdminArtist(payload)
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
</style>
