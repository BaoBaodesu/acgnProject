<template>
  <div class="music-manage">
    <h3 class="music-title">音乐管理</h3>

    <el-tabs v-model="activeTab" class="music-tabs">
      <el-tab-pane label="歌曲管理" name="tracks">
        <div class="toolbar">
          <el-input
            v-model="trackKeyword"
            placeholder="搜索歌曲标题/艺人"
            clearable
            class="toolbar-input"
            @keyup.enter="fetchTracks"
          />
          <el-button type="primary" @click="fetchTracks">查询</el-button>
          <el-button @click="resetTrackFilters">重置</el-button>
          <el-button type="success" @click="openTrackDialog()">新增歌曲</el-button>
        </div>

        <el-table
          :data="trackList"
          border
          stripe
          row-key="id"
          v-loading="trackLoading"
        >
          <el-table-column
              prop="id"
              label="ID"
              width="180"
              class-name="track-id-column"
          />
          <el-table-column label="标题" min-width="180" show-overflow-tooltip>
            <template #default="{ row }">
              {{ row.title || row.name || '-' }}
            </template>
          </el-table-column>
          <el-table-column label="艺人" min-width="160" show-overflow-tooltip>
            <template #default="{ row }">
              {{ formatArtistNames(row.artistName || row.artistNames || row.artist) || '-' }}
            </template>
          </el-table-column>
          <el-table-column label="专辑" min-width="140" show-overflow-tooltip>
            <template #default="{ row }">
              {{ row.albumName || row.albumTitle || row.album || '-' }}
            </template>
          </el-table-column>
          <el-table-column label="标签" min-width="180" show-overflow-tooltip>
            <template #default="{ row }">
              {{ (row.tagNames || []).join('、') || '-' }}
            </template>
          </el-table-column>
          <el-table-column label="时长" width="110">
            <template #default="{ row }">
              {{ formatDuration(row.durationSeconds || row.duration) }}
            </template>
          </el-table-column>
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="trackStatusTagType(row.status)">
                {{ trackStatusLabelMap[row.status] || '未知' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="420" fixed="right">
            <template #default="{ row }">
              <el-button class="admin-action-btn" type="primary" size="small" @click="openTrackDialog(row)">编辑</el-button>
              <el-button class="admin-stats-btn" type="primary" size="small" @click="openStats(row)">查看统计</el-button>
              <el-button type="info" size="small" @click="openUploadDialog(row)">上传音源</el-button>
              <el-button type="warning" size="small" @click="toggleTrackStatus(row)">
                {{ row.status === trackStatusOnline ? '下架' : '上架' }}
              </el-button>
              <el-button class="admin-delete-btn" type="danger" size="small" @click="handleTrackDelete(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>

        <div class="pagination">
          <el-pagination
            v-model:current-page="trackPage"
            v-model:page-size="trackPageSize"
            layout="prev, pager, next, jumper"
            :total="trackTotal"
            @current-change="fetchTracks"
          />
        </div>
      </el-tab-pane>

      <el-tab-pane label="歌单管理" name="playlists">
        <div class="toolbar">
          <el-input
            v-model="playlistKeyword"
            placeholder="搜索歌单名称"
            clearable
            class="toolbar-input"
            @keyup.enter="fetchPlaylists"
          />
          <el-button type="primary" @click="fetchPlaylists">查询</el-button>
          <el-button @click="resetPlaylistFilters">重置</el-button>
          <el-button type="success" @click="openPlaylistDialog()">新增歌单</el-button>
        </div>

        <el-table
          :data="playlistList"
          border
          stripe
          row-key="id"
          v-loading="playlistLoading"
        >
          <el-table-column prop="id" label="ID" width="90" />
          <el-table-column label="名称" min-width="180" show-overflow-tooltip>
            <template #default="{ row }">
              {{ row.name || row.title || '-' }}
            </template>
          </el-table-column>
          <el-table-column label="歌曲数" width="120">
            <template #default="{ row }">
              {{ resolveTrackCount(row) }}
            </template>
          </el-table-column>
          <el-table-column label="描述" min-width="200" show-overflow-tooltip>
            <template #default="{ row }">
              {{ row.description || row.summary || '-' }}
            </template>
          </el-table-column>
          <el-table-column label="标签" min-width="160" show-overflow-tooltip>
            <template #default="{ row }">
              {{ resolveTagText(row) || '-' }}
            </template>
          </el-table-column>
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="playlistStatusTagType(row.status)">
                {{ playlistStatusLabelMap[row.status] || '未知' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="240" fixed="right">
            <template #default="{ row }">
              <el-button type="primary" size="small" @click="openPlaylistDialog(row)">编辑</el-button>
              <el-button type="warning" size="small" @click="togglePlaylistStatus(row)">
                {{ row.status === playlistStatusOnline ? '下架' : '上架' }}
              </el-button>
              <el-button type="danger" size="small" @click="handlePlaylistDelete(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>

        <div class="pagination">
          <el-pagination
            v-model:current-page="playlistPage"
            v-model:page-size="playlistPageSize"
            layout="prev, pager, next, jumper"
            :total="playlistTotal"
            @current-change="fetchPlaylists"
          />
        </div>
      </el-tab-pane>

      <el-tab-pane label="专辑管理" name="albums">
        <div class="toolbar">
          <el-input
            v-model="albumKeyword"
            placeholder="搜索专辑名称"
            clearable
            class="toolbar-input"
            @keyup.enter="fetchAlbums"
          />
          <el-button type="primary" @click="fetchAlbums">查询</el-button>
          <el-button @click="resetAlbumFilters">重置</el-button>
          <el-button type="success" @click="openAlbumDialog()">新增专辑</el-button>
        </div>

        <el-table
          :data="albumList"
          border
          stripe
          row-key="id"
          v-loading="albumLoading"
        >
          <el-table-column prop="id" label="ID" width="90" />
          <el-table-column label="封面" width="110" align="center">
            <template #default="{ row }">
              <el-image
                v-if="resolveAlbumCover(row)"
                :src="resolveAlbumCover(row)"
                fit="cover"
                style="width: 72px; height: 72px; border-radius: 6px"
                :preview-src-list="[resolveAlbumCover(row)]"
                :preview-teleported="true"
              />
              <div v-else class="thumb-placeholder">暂无</div>
            </template>
          </el-table-column>
          <el-table-column label="名称" min-width="180" show-overflow-tooltip>
            <template #default="{ row }">
              {{ row.name || row.title || '-' }}
            </template>
          </el-table-column>
          <el-table-column label="艺人" min-width="160" show-overflow-tooltip>
            <template #default="{ row }">
              {{ formatArtistNames(row.artistName || row.artist) || '-' }}
            </template>
          </el-table-column>
          <el-table-column label="歌曲数" width="120">
            <template #default="{ row }">
              {{ resolveTrackCount(row) }}
            </template>
          </el-table-column>
          <el-table-column label="描述" min-width="200" show-overflow-tooltip>
            <template #default="{ row }">
              {{ row.description || row.summary || '-' }}
            </template>
          </el-table-column>
          <el-table-column label="标签" min-width="160" show-overflow-tooltip>
            <template #default="{ row }">
              {{ resolveTagText(row) || '-' }}
            </template>
          </el-table-column>
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="albumStatusTagType(row.status)">
                {{ albumStatusLabelMap[row.status] || '未知' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="240" fixed="right">
            <template #default="{ row }">
              <el-button type="primary" size="small" @click="openAlbumDialog(row)">编辑</el-button>
              <el-button type="warning" size="small" @click="toggleAlbumStatus(row)">
                {{ row.status === albumStatusOnline ? '下架' : '上架' }}
              </el-button>
              <el-button type="danger" size="small" @click="handleAlbumDelete(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>

        <div class="pagination">
          <el-pagination
            v-model:current-page="albumPage"
            v-model:page-size="albumPageSize"
            layout="prev, pager, next, jumper"
            :total="albumTotal"
            @current-change="fetchAlbums"
          />
        </div>
      </el-tab-pane>
    </el-tabs>

    <el-dialog
      v-model="trackDialogVisible"
      :title="trackDialogMode === 'create' ? '新增歌曲' : '编辑歌曲'"
      width="720px"
      destroy-on-close
      :before-close="handleTrackDialogBeforeClose"
    >
      <el-form :model="trackForm" label-width="100px" class="music-form">
        <el-form-item label="标题">
          <el-input v-model="trackForm.title" />
        </el-form-item>
        <el-form-item label="艺人">
          <el-input v-model="trackForm.artistName" placeholder="多个艺人用 / 隔开" />
        </el-form-item>
        <el-form-item label="专辑">
          <el-select
            v-model="trackForm.albumId"
            filterable
            clearable
            placeholder="选择已有专辑"
          >
            <el-option
              v-for="album in albumOptions"
              :key="album.id"
              :label="album.title"
              :value="album.id"
            />
          </el-select>
        </el-form-item>
        <!-- 时长由音源文件自动解析，暂不手动填写 -->
        <el-form-item label="标签">
          <div class="tag-select">
            <el-checkbox-group v-model="trackForm.tagIds">
              <el-checkbox
                v-for="tag in tagOptions"
                :key="tag.id"
                :label="tag.id"
                :disabled="isTagOptionDisabled(tag.id)"
              >
                {{ tag.name }}
              </el-checkbox>
            </el-checkbox-group>
            <div class="tag-hint">最多选择 3 个标签</div>
          </div>
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="trackForm.description" type="textarea" rows="3" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="trackForm.status" placeholder="选择状态">
            <el-option
              v-for="option in trackStatusOptions"
              :key="option.value"
              :label="option.label"
              :value="option.value"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="requestTrackDialogClose">取消</el-button>
        <el-button type="primary" :loading="trackSaving" @click="saveTrack">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="uploadDialogVisible"
      title="上传歌曲音源"
      width="520px"
      :show-close="false"
      :close-on-click-modal="!uploadLoading"
      :before-close="(done) => { if (!uploadLoading) { done() } }"
    >
      <div class="upload-hint">
        <div>歌曲：{{ uploadTarget?.title || uploadTarget?.name || '-' }}</div>
        <div class="upload-hint-text">建议先创建歌曲，再上传音源文件生成音源记录。</div>
      </div>
      <el-form label-width="110px" class="music-form">
        <el-form-item label="音质等级">
          <el-select v-model="masterLevel" placeholder="选择音质等级">
            <el-option
              v-for="option in masterLevelOptions"
              :key="option.value"
              :label="option.label"
              :value="option.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="音频文件">
          <el-upload
            ref="uploadRef"
            drag
            :auto-upload="false"
            :file-list="uploadFileList"
            :http-request="performUploadRequest"
            :on-change="handleUploadChange"
            :on-remove="handleUploadRemove"
            :disabled="uploadLoading"
            accept="audio/*"
          >
            <el-icon><UploadFilled /></el-icon>
            <div class="el-upload__text">拖拽或点击上传音源</div>
          </el-upload>
        </el-form-item>
        <el-form-item v-if="uploadProgress > 0 || uploadLoading || uploadDone" label="上传进度">
          <el-progress
            :percentage="uploadProgress"
            :status="uploadProgress >= 100 ? 'success' : undefined"
            :stroke-width="14"
          />
          <div class="upload-status-text">{{ uploadStatusText || '上传中...' }}</div>
        </el-form-item>
        <el-form-item v-if="(uploadProgress >= 100 && uploadLoading) || transcodeProgress > 0" label="后台处理">
          <el-progress
            :percentage="transcodeProgress"
            :status="transcodeProgress >= 100 ? 'success' : undefined"
            :stroke-width="14"
          />
          <div class="upload-status-text">{{ transcodeProgress >= 100 ? '处理完成' : '转码处理中...' }}</div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button type="danger" :disabled="uploadLoading" @click="onUploadRemoveFile">删除</el-button>
        <el-button type="primary" :loading="uploadLoading" :disabled="uploadLoading" @click="submitUpload">
          {{ uploadLoading ? '处理中' : '开始上传' }}
        </el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="playlistDialogVisible"
      :title="playlistDialogMode === 'create' ? '新增歌单' : '编辑歌单'"
      width="760px"
      destroy-on-close
      :before-close="handlePlaylistDialogBeforeClose"
    >
      <el-form :model="playlistForm" label-width="110px" class="music-form">
        <el-form-item label="名称">
          <el-input v-model="playlistForm.name" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="playlistForm.description" type="textarea" rows="3" />
        </el-form-item>
        <el-form-item label="封面链接">
          <CoverUploadCropper
            v-model="playlistCoverModel"
            :pending-file="playlistForm.pendingCoverFile"
            defer-upload
            @update:pending-file="val => playlistForm.pendingCoverFile = val"
          />
        </el-form-item>
        <el-form-item label="标签">
          <el-select
            v-model="playlistForm.tags"
            multiple
            filterable
            collapse-tags
            :max-collapse-tags="3"
            placeholder="选择标签"
          >
            <el-option
              v-for="tag in tagOptions"
              :key="tag.id"
              :label="tag.name"
              :value="tag.name"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="绑定歌曲">
          <el-select
            v-model="playlistForm.trackIds"
            multiple
            filterable
            collapse-tags
            :max-collapse-tags="3"
            placeholder="选择歌曲"
          >
            <el-option
              v-for="track in trackOptions"
              :key="track.id"
              :label="track.label"
              :value="track.id"
            />
          </el-select>
          <el-button class="inline-button" @click="refreshTrackOptions">刷新歌曲列表</el-button>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="playlistForm.status" placeholder="选择状态">
            <el-option
              v-for="option in playlistStatusOptions"
              :key="option.value"
              :label="option.label"
              :value="option.value"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="requestPlaylistDialogClose">取消</el-button>
        <el-button type="primary" @click="savePlaylist">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="albumDialogVisible"
      :title="albumDialogMode === 'create' ? '新增专辑' : '编辑专辑'"
      width="760px"
      destroy-on-close
      :before-close="handleAlbumDialogBeforeClose"
    >
      <el-form
        ref="albumFormRef"
        :model="albumForm"
        :rules="albumRules"
        label-width="110px"
        class="music-form"
      >
        <el-form-item label="标题" prop="title">
          <el-input v-model="albumForm.title" />
        </el-form-item>
        <el-form-item label="艺人">
          <el-input v-model="albumForm.artistName" placeholder="多个艺人用 / 隔开" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="albumForm.description" type="textarea" rows="3" />
        </el-form-item>
        <el-form-item label="封面链接">
          <CoverUploadCropper
            v-model="albumCoverModel"
            :pending-file="albumForm.pendingCoverFile"
            defer-upload
            @update:pending-file="val => albumForm.pendingCoverFile = val"
          />
        </el-form-item>
        <el-form-item label="标签">
          <el-select
            v-model="albumForm.tags"
            multiple
            filterable
            collapse-tags
            :max-collapse-tags="3"
            placeholder="选择标签"
          >
            <el-option
              v-for="tag in tagOptions"
              :key="tag.id"
              :label="tag.name"
              :value="tag.name"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="绑定歌曲">
          <el-select
            v-model="albumForm.trackIds"
            multiple
            filterable
            collapse-tags
            :max-collapse-tags="3"
            placeholder="选择歌曲"
          >
            <el-option
              v-for="track in trackOptions"
              :key="track.id"
              :label="track.label"
              :value="track.id"
            />
          </el-select>
          <el-button class="inline-button" @click="refreshTrackOptions">刷新歌曲列表</el-button>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="albumForm.status" placeholder="选择状态">
            <el-option
              v-for="option in albumStatusOptions"
              :key="option.value"
              :label="option.label"
              :value="option.value"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="requestAlbumDialogClose">取消</el-button>
        <el-button type="primary" @click="saveAlbum">保存</el-button>
      </template>
    </el-dialog>
    <ContentStatsDrawer
      v-model:visible="statsDrawerVisible"
      :content-id="statsTargetId"
      :content-type="6"
      :content-title="statsTargetTitle"
    />
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { UploadFilled } from '@element-plus/icons-vue'
import { toAbsoluteUrl } from '@/api/animeApi.js'
import {
  createAdminAlbum,
  createAdminPlaylist,
  createAdminTrack,
  deleteAdminAlbum,
  deleteAdminPlaylist,
  deleteAdminTrack,
  fetchAdminAlbums,
  fetchAdminPlaylists,
  fetchAdminTracks,
  fetchMusicTags,
  normalizeCoverUrl,
  saveAdminPlaylistTracks,
  updateAdminAlbum,
  updateAdminPlaylist,
  updateAdminTrack,
  uploadMusicCover,
  startTrackSourceUploadTask,
  uploadTrackSource,
} from '@/api/adminMusicApi'
import CoverUploadCropper from '../music/CoverUploadCropper.vue'
import ContentStatsDrawer from '@/components/admin/stats/ContentStatsDrawer.vue'

const activeTab = ref('tracks')
const statsDrawerVisible = ref(false)
const statsTargetId = ref(null)
const statsTargetTitle = ref('')

const trackKeyword = ref('')
const trackList = ref([])
const trackTotal = ref(0)
const trackPage = ref(1)
const trackPageSize = ref(10)
const trackLoading = ref(false)
const trackDialogVisible = ref(false)
const trackDialogMode = ref('create')
const trackDialogSnapshot = ref('')
const trackSaving = ref(false)
function openStats(row) {
  statsTargetId.value = row.id
  statsTargetTitle.value = row.title || row.name || ''
  statsDrawerVisible.value = true
}

const trackForm = reactive({
  id: null,
  title: '',
  artistName: '',
  albumId: null,
  durationSeconds: 0,
  description: '',
  status: 1,
  tagIds: [],
})

const uploadDialogVisible = ref(false)
const uploadTarget = ref(null)
const masterLevel = ref(null)
const masterLevelOptions = [
  { label: '标准 (128k AAC)', value: 1 },
  { label: '高品质 (256k AAC)', value: 2 },
  { label: '无损 (FLAC)', value: 3 },
  { label: 'Hi-Res', value: 4 },
]
const uploadLoading = ref(false)
const uploadProgress = ref(0)
const uploadStatusText = ref('')
const uploadDone = ref(false)
const transcodeProgress = ref(0)
const transcodeProgressTimer = ref(null)
const uploadFileList = ref([])
const uploadRef = ref(null)

const playlistKeyword = ref('')
const playlistList = ref([])
const playlistTotal = ref(0)
const playlistPage = ref(1)
const playlistPageSize = ref(10)
const playlistLoading = ref(false)
const playlistDialogVisible = ref(false)
const playlistDialogMode = ref('create')
const playlistDialogSnapshot = ref('')
const playlistForm = reactive({
  id: null,
  name: '',
  description: '',
  coverUrl: '',
  pendingCoverFile: null,
  tags: [],
  trackIds: [],
  status: 0,
})
const normalizeCoverPreviewUrl = (url) => {
  if (!url) return ''
  if (url.startsWith('blob:') || url.startsWith('data:')) return url
  return toAbsoluteUrl(url)
}
const playlistCoverModel = computed({
  get: () => normalizeCoverPreviewUrl(playlistForm.coverUrl),
  set: (value) => {
    playlistForm.coverUrl = value
  },
})

const albumKeyword = ref('')
const albumList = ref([])
const albumTotal = ref(0)
const albumPage = ref(1)
const albumPageSize = ref(10)
const albumLoading = ref(false)
const albumDialogVisible = ref(false)
const albumDialogMode = ref('create')
const albumDialogSnapshot = ref('')
const albumFormRef = ref(null)
const albumForm = reactive({
  id: null,
  title: '',
  artistName: '',
  description: '',
  coverUrl: '',
  pendingCoverFile: null,
  tags: [],
  trackIds: [],
  status: 1,
})
const albumCoverModel = computed({
  get: () => normalizeCoverPreviewUrl(albumForm.coverUrl),
  set: (value) => {
    albumForm.coverUrl = value
  },
})
const albumRules = {
  title: [{ required: true, message: '请输入专辑标题', trigger: 'blur' }],
}

const trackOptions = ref([])
const albumOptions = ref([])
const tagOptions = ref([])

const trackStatusDraft = 0
const trackStatusOnline = 1
const trackStatusOffline = 2
const trackStatusOptions = [
  { label: '草稿', value: trackStatusDraft },
  { label: '上架', value: trackStatusOnline },
  { label: '下架', value: trackStatusOffline },
]
const trackStatusLabelMap = {
  0: '草稿',
  1: '上架',
  2: '下架',
}
const trackStatusTagType = (status) => {
  if (status === trackStatusOnline) return 'success'
  if (status === trackStatusOffline) return 'warning'
  return 'info'
}

const playlistStatusOnline = 0
const playlistStatusOffline = 1
const playlistStatusOptions = [
  { label: '上架', value: playlistStatusOnline },
  { label: '下架', value: playlistStatusOffline },
]
const playlistStatusLabelMap = {
  0: '上架',
  1: '下架',
}
const playlistStatusTagType = (status) => {
  if (status === playlistStatusOffline) return 'warning'
  return 'success'
}

const albumStatusDraft = 0
const albumStatusOnline = 1
const albumStatusOffline = 2
const albumStatusOptions = [
  { label: '草稿', value: albumStatusDraft },
  { label: '上架', value: albumStatusOnline },
  { label: '下架', value: albumStatusOffline },
]
const albumStatusLabelMap = {
  0: '草稿',
  1: '上架',
  2: '下架',
}
const albumStatusTagType = (status) => {
  if (status === albumStatusOnline) return 'success'
  if (status === albumStatusOffline) return 'warning'
  return 'info'
}

const buildTrackSnapshot = () => JSON.stringify({ ...trackForm })
const buildPlaylistSnapshot = () => JSON.stringify({ ...playlistForm })
const buildAlbumSnapshot = () => JSON.stringify({ ...albumForm })

const isTrackDialogDirty = () => trackDialogVisible.value
    && trackDialogSnapshot.value
    && buildTrackSnapshot() !== trackDialogSnapshot.value
const isPlaylistDialogDirty = () => playlistDialogVisible.value
    && playlistDialogSnapshot.value
    && buildPlaylistSnapshot() !== playlistDialogSnapshot.value
const isAlbumDialogDirty = () => albumDialogVisible.value
    && albumDialogSnapshot.value
    && buildAlbumSnapshot() !== albumDialogSnapshot.value

const markTrackSnapshot = () => { trackDialogSnapshot.value = buildTrackSnapshot() }
const markPlaylistSnapshot = () => { playlistDialogSnapshot.value = buildPlaylistSnapshot() }
const markAlbumSnapshot = () => { albumDialogSnapshot.value = buildAlbumSnapshot() }

const resolveAlbumCover = (row) => toAbsoluteUrl(row?.coverUrl || row?.cover || '')

const normalizeArtistList = (input) => {
  if (Array.isArray(input)) {
    return input.map(item => String(item).trim()).filter(Boolean)
  }
  if (typeof input !== 'string') return []
  return input
    .split(/[\\/|,，;；、]/)
    .map(item => item.trim())
    .filter(Boolean)
}

const formatArtistNames = (input) => {
  const list = normalizeArtistList(input)
  return list.length ? list.join(' / ') : ''
}

const normalizeArtistInput = (value) => {
  const list = normalizeArtistList(value)
  return list.join(' / ')
}

const parseTags = (value) => {
  if (Array.isArray(value)) {
    return value.map(item => String(item).trim()).filter(Boolean)
  }
  if (typeof value !== 'string') return []
  return value.split(/[\\/|,，;；、]/).map(item => item.trim()).filter(Boolean)
}

const resolveTagText = (row) => {
  const list = parseTags(row?.tags || row?.tagNames || row?.tagText || row?.label)
  return list.join('、')
}

const handleTrackDialogBeforeClose = (done) => {
  if (!isTrackDialogDirty()) {
    done()
    return
  }
  ElMessageBox.confirm('当前内容尚未保存，确定离开吗？', '提示', { type: 'warning' })
      .then(() => done())
      .catch(() => {})
}

const handlePlaylistDialogBeforeClose = (done) => {
  if (!isPlaylistDialogDirty()) {
    done()
    return
  }
  ElMessageBox.confirm('当前内容尚未保存，确定离开吗？', '提示', { type: 'warning' })
      .then(() => done())
      .catch(() => {})
}

const handleAlbumDialogBeforeClose = (done) => {
  if (!isAlbumDialogDirty()) {
    done()
    return
  }
  ElMessageBox.confirm('当前内容尚未保存，确定离开吗？', '提示', { type: 'warning' })
      .then(() => done())
      .catch(() => {})
}

const requestTrackDialogClose = () => {
  if (!isTrackDialogDirty()) {
    trackDialogVisible.value = false
    return
  }
  ElMessageBox.confirm('当前内容尚未保存，确定离开吗？', '提示', { type: 'warning' })
      .then(() => {
        trackDialogVisible.value = false
      })
      .catch(() => {})
}

const requestPlaylistDialogClose = () => {
  if (!isPlaylistDialogDirty()) {
    playlistDialogVisible.value = false
    return
  }
  ElMessageBox.confirm('当前内容尚未保存，确定离开吗？', '提示', { type: 'warning' })
      .then(() => {
        playlistDialogVisible.value = false
      })
      .catch(() => {})
}

const requestAlbumDialogClose = () => {
  if (!isAlbumDialogDirty()) {
    albumDialogVisible.value = false
    return
  }
  ElMessageBox.confirm('当前内容尚未保存，确定离开吗？', '提示', { type: 'warning' })
      .then(() => {
        albumDialogVisible.value = false
      })
      .catch(() => {})
}

const formatDuration = (seconds) => {
  const value = Number(seconds || 0)
  if (!Number.isFinite(value) || value <= 0) return '-'
  const mins = Math.floor(value / 60)
  const secs = Math.floor(value % 60)
  return `${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`
}

const resolveTrackCount = (row) => {
  if (typeof row.trackCount === 'number') return row.trackCount
  if (Array.isArray(row.trackIds)) return row.trackIds.length
  if (Array.isArray(row.tracks)) return row.tracks.length
  if (Array.isArray(row.items)) return row.items.length
  return 0
}

const resolveTrackIds = (row) => {
  if (Array.isArray(row.trackIds)) return row.trackIds.map(id => String(id))
  if (Array.isArray(row.tracks)) return row.tracks.map(item => String(item.id)).filter(Boolean)
  if (Array.isArray(row.items)) return row.items.map(item => String(item.id)).filter(Boolean)
  return []
}

const buildPlaylistTrackItems = (trackIds) => (trackIds || [])
  .filter(Boolean)
  .map((id, index) => ({ contentId: id, sortOrder: index + 1 }))

const buildTrackParams = () => ({
  page: trackPage.value,
  pageNo: trackPage.value,
  pageNum: trackPage.value,
  pageSize: trackPageSize.value,
  keyword: trackKeyword.value || undefined,
})

const buildPlaylistParams = () => ({
  page: playlistPage.value,
  pageNo: playlistPage.value,
  pageNum: playlistPage.value,
  pageSize: playlistPageSize.value,
  keyword: playlistKeyword.value || undefined,
})

const buildAlbumParams = () => ({
  page: albumPage.value,
  pageNo: albumPage.value,
  pageNum: albumPage.value,
  pageSize: albumPageSize.value,
  keyword: albumKeyword.value || undefined,
})

const refreshTrackOptions = async () => {
  try {
    const { items } = await fetchAdminTracks({ page: 1, pageNo: 1, pageNum: 1, pageSize: 200 })
    trackOptions.value = items.map(item => ({
      id: String(item.id),
      label: `${item.title || item.name || '未命名'}${item.artistName || item.artistNames || item.artist ? ` - ${item.artistName || item.artistNames || item.artist}` : ''}`,
    }))
  } catch (error) {
    console.error('加载歌曲选项失败', error)
  }
}

const refreshAlbumOptions = async () => {
  try {
    const { items } = await fetchAdminAlbums({ page: 1, pageNo: 1, pageNum: 1, pageSize: 200 })
    albumOptions.value = items.map(item => ({
      id: String(item.id),
      title: item.title || item.name || '',
      coverUrl: item.coverUrl || item.cover || '',
      artistName: item.artistName || item.artist || '',
    })).filter(item => item.title)
  } catch (error) {
    console.error('加载专辑选项失败', error)
  }
}

const fetchTagOptions = async () => {
  try {
    const tags = await fetchMusicTags()
    tagOptions.value = Array.isArray(tags)
      ? tags.map(tag => ({ ...tag, id: tag?.id != null ? String(tag.id) : tag?.id }))
      : []
  } catch (error) {
    console.error('加载标签失败', error)
  }
}

const isTagOptionDisabled = (id) => {
  if (!trackForm.tagIds.includes(id) && trackForm.tagIds.length >= 3) {
    return true
  }
  return false
}

const fetchTracks = async () => {
  trackLoading.value = true
  try {
    const { items, total } = await fetchAdminTracks(buildTrackParams())
    trackList.value = items
    trackTotal.value = total
  } catch (error) {
    console.error('获取歌曲列表失败', error)
    ElMessage.error(error?.message || '获取歌曲列表失败')
  } finally {
    trackLoading.value = false
  }
}

const resetTrackFilters = () => {
  trackKeyword.value = ''
  trackPage.value = 1
  fetchTracks()
}

const openTrackDialog = async (row) => {
  if (!albumOptions.value.length) {
    await refreshAlbumOptions()
  }
  if (row) {
    trackDialogMode.value = 'edit'
    const albumTitle = row.albumName || row.albumTitle || row.album || ''
    const matchedAlbum = row.albumId
      ? albumOptions.value.find(album => album.id === String(row.albumId))
      : albumOptions.value.find(album => album.title === albumTitle)
    Object.assign(trackForm, {
      id: String(row.id),
      title: row.title || row.name || '',
      artistName: formatArtistNames(row.artistName || row.artistNames || row.artist || ''),
      albumId: matchedAlbum?.id ?? (row.albumId != null ? String(row.albumId) : null),
      durationSeconds: row.durationSeconds ?? row.duration ?? 0,
      description: row.description || row.summary || '',
      status: row.status ?? trackStatusOnline,
      tagIds: Array.isArray(row.tagIds) ? row.tagIds.map(id => String(id)) : [],
    })
  } else {
    trackDialogMode.value = 'create'
    Object.assign(trackForm, {
      id: null,
      title: '',
      artistName: '',
      albumId: null,
      durationSeconds: 0,
      description: '',
      status: trackStatusOnline,
      tagIds: [],
    })
  }
  trackDialogVisible.value = true
  markTrackSnapshot()
}

// 监听专辑选择变化，自动获取艺人信息
watch(() => trackForm.albumId, (newAlbumId) => {
  if (trackDialogMode.value === 'create' && newAlbumId) {
    const selectedAlbum = albumOptions.value.find(album => album.id === newAlbumId)
    if (selectedAlbum?.artistName) {
      trackForm.artistName = selectedAlbum.artistName
    }
  }
})

const saveTrack = async () => {
  trackSaving.value = true
  try {
    const selectedAlbum = albumOptions.value.find(album => album.id === trackForm.albumId)
    const coverUrl = selectedAlbum?.coverUrl || selectedAlbum?.cover || ''
    const payload = {
      title: trackForm.title,
      artistName: normalizeArtistInput(trackForm.artistName),
      albumId: trackForm.albumId,
      durationSeconds: trackForm.durationSeconds,
      coverUrl: coverUrl || undefined,
      description: trackForm.description,
      status: trackForm.status,
      tagIds: trackForm.tagIds,
    }
    if (trackDialogMode.value === 'create') {
      await createAdminTrack(payload)
      ElMessage.success('歌曲已创建')
    } else {
      await updateAdminTrack(trackForm.id, payload)
      ElMessage.success('歌曲已更新')
    }
    trackDialogVisible.value = false
    trackDialogSnapshot.value = ''
    fetchTracks()
    refreshTrackOptions()
  } catch (error) {
    // 优先展示后端返回的业务错误信息
    const backendMessage = error?.response?.data?.message
      || error?.message
      || (typeof error?.message === 'string' ? error.message : '')
    console.error('保存歌曲失败', error)
    ElMessage.error(backendMessage || '保存歌曲失败')
  } finally {
    trackSaving.value = false
  }
}

const handleTrackDelete = async (row) => {
  try {
    await ElMessageBox.confirm(`确认删除歌曲「${row.title || row.name || row.id}」吗？`, '提示', {
      type: 'warning',
    })
    const resp = await deleteAdminTrack(row.id)
    if (resp?.code !== 200) {
      throw new Error(resp?.message || '删除失败')
    }
    ElMessage.success('歌曲已删除')
    fetchTracks()
    refreshTrackOptions()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除歌曲失败', error)
      ElMessage.error(error?.message || '删除歌曲失败')
    }
  }
}

const toggleTrackStatus = async (row) => {
  const nextStatus = row.status === trackStatusOnline ? trackStatusOffline : trackStatusOnline
  try {
    await updateAdminTrack(row.id, { status: nextStatus })
    ElMessage.success('状态已更新')
    fetchTracks()
    refreshTrackOptions()
  } catch (error) {
    console.error('更新歌曲状态失败', error)
    ElMessage.error(error?.message || '更新歌曲状态失败')
  }
}

const openUploadDialog = (row) => {
  uploadTarget.value = row
  masterLevel.value = 1
  uploadFileList.value = []
  uploadProgress.value = 0
  uploadStatusText.value = ''
  uploadDone.value = false
  transcodeProgress.value = 0
  stopTranscodeProgressTimer()
  uploadDialogVisible.value = true
}

function stopTranscodeProgressTimer() {
  if (transcodeProgressTimer.value) {
    clearInterval(transcodeProgressTimer.value)
    transcodeProgressTimer.value = null
  }
}

const onUploadRemoveFile = () => {
  if (uploadLoading.value) return
  uploadFileList.value = []
  uploadRef.value?.clearFiles()
  uploadProgress.value = 0
  uploadStatusText.value = ''
  uploadDone.value = false
  transcodeProgress.value = 0
  stopTranscodeProgressTimer()
}

const handleUploadChange = (file, fileList) => {
  uploadFileList.value = fileList.slice(-1)
}

const handleUploadRemove = () => {
  uploadFileList.value = []
}

const performUploadRequest = async (options) => {
  if (!uploadTarget.value?.id) {
    ElMessage.error('缺少歌曲 ID')
    return
  }
  uploadLoading.value = true
  uploadProgress.value = 0
  uploadStatusText.value = '上传中...'
  uploadDone.value = false
  transcodeProgress.value = 0
  stopTranscodeProgressTimer()
  try {
    await startTrackSourceUploadTask(
      uploadTarget.value.id,
      options.file,
      masterLevel.value,
      (p) => {
        uploadProgress.value = p
        if (p >= 100) {
          uploadStatusText.value = '上传完成，后台处理中...'
          transcodeProgress.value = 0
          if (!transcodeProgressTimer.value) {
            let n = 0
            transcodeProgressTimer.value = setInterval(() => {
              n += 1
              if (transcodeProgress.value < 90) {
                transcodeProgress.value = Math.min(90, 10 + n * 8)
              }
            }, 400)
          }
        }
      }
    )
    stopTranscodeProgressTimer()
    transcodeProgress.value = 100
    uploadStatusText.value = '上传完成'
    uploadDone.value = true
    ElMessage.success('音源上传成功，已自动设置主音源')
    options.onSuccess?.()
    uploadRef.value?.clearFiles()
    uploadFileList.value = []
  } catch (error) {
    console.error('上传失败', error)
    stopTranscodeProgressTimer()
    transcodeProgress.value = 0
    ElMessage.error(error?.message || '音源上传失败')
    options.onError?.(error)
    uploadStatusText.value = ''
  } finally {
    uploadLoading.value = false
  }
}

const submitUpload = () => {
  if (!uploadFileList.value.length) {
    ElMessage.warning('请先选择文件')
    return
  }
  uploadRef.value?.submit()
}

const fetchPlaylists = async () => {
  playlistLoading.value = true
  try {
    const { items, total } = await fetchAdminPlaylists(buildPlaylistParams())
    playlistList.value = items
    playlistTotal.value = total
  } catch (error) {
    console.error('获取歌单列表失败', error)
    ElMessage.error(error?.message || '获取歌单列表失败')
  } finally {
    playlistLoading.value = false
  }
}

const resetPlaylistFilters = () => {
  playlistKeyword.value = ''
  playlistPage.value = 1
  fetchPlaylists()
}

const openPlaylistDialog = (row) => {
  if (row) {
    playlistDialogMode.value = 'edit'
    Object.assign(playlistForm, {
      id: String(row.id),
      name: row.name || row.title || '',
      description: row.description || row.summary || '',
      coverUrl: row.coverUrl || row.cover || '',
      pendingCoverFile: null,
      tags: parseTags(row.tags || row.tagNames || row.tagText),
      trackIds: resolveTrackIds(row),
      status: row.status ?? playlistStatusOnline,
    })
  } else {
    playlistDialogMode.value = 'create'
    Object.assign(playlistForm, {
      id: null,
      name: '',
      description: '',
      coverUrl: '',
      pendingCoverFile: null,
      tags: [],
      trackIds: [],
      status: playlistStatusOnline,
    })
  }
  playlistDialogVisible.value = true
  markPlaylistSnapshot()
  refreshTrackOptions()
}

const savePlaylist = async () => {
  // 如果有待上传的封面文件，先上传
  let coverUrl = playlistForm.coverUrl
  if (playlistForm.pendingCoverFile) {
    try {
      coverUrl = await uploadMusicCover(playlistForm.pendingCoverFile)
      playlistForm.pendingCoverFile = null
    } catch (error) {
      console.error('封面上传失败', error)
      ElMessage.error(error?.message || '封面上传失败')
      return
    }
  }
  const payload = {
    name: playlistForm.name,
    description: playlistForm.description,
    coverUrl: coverUrl,
    tags: playlistForm.tags,
    trackIds: playlistForm.trackIds,
    status: playlistForm.status,
  }
  try {
    if (playlistDialogMode.value === 'create') {
      const playlistId = await createAdminPlaylist(payload)
      await saveAdminPlaylistTracks(playlistId, buildPlaylistTrackItems(playlistForm.trackIds))
      ElMessage.success('歌单已创建')
    } else {
      await updateAdminPlaylist(playlistForm.id, payload)
      await saveAdminPlaylistTracks(playlistForm.id, buildPlaylistTrackItems(playlistForm.trackIds))
      ElMessage.success('歌单已更新')
    }
    playlistDialogVisible.value = false
    playlistDialogSnapshot.value = ''
    fetchPlaylists()
  } catch (error) {
    console.error('保存歌单失败', error)
    ElMessage.error(error?.message || '保存歌单失败')
  }
}

const handlePlaylistDelete = async (row) => {
  try {
    await ElMessageBox.confirm(`确认删除歌单「${row.name || row.title || row.id}」吗？`, '提示', {
      type: 'warning',
    })
    await deleteAdminPlaylist(row.id)
    ElMessage.success('歌单已删除')
  } catch (error) {
    if (error === 'cancel' || error === 'close') {
      return
    }
    console.error('删除歌单失败', error)
    ElMessage.error(error?.message || '删除歌单失败')
  } finally {
    await fetchPlaylists()
  }
}

const togglePlaylistStatus = async (row) => {
  const nextStatus = row.status === playlistStatusOnline ? playlistStatusOffline : playlistStatusOnline
  try {
    await updateAdminPlaylist(row.id, { status: nextStatus })
    ElMessage.success('状态已更新')
    fetchPlaylists()
  } catch (error) {
    console.error('更新歌单状态失败', error)
    ElMessage.error(error?.message || '更新歌单状态失败')
  }
}

const fetchAlbums = async () => {
  albumLoading.value = true
  try {
    const { items, total } = await fetchAdminAlbums(buildAlbumParams())
    albumList.value = items
    albumTotal.value = total
    refreshAlbumOptions()
  } catch (error) {
    console.error('获取专辑列表失败', error)
    ElMessage.error(error?.message || '获取专辑列表失败')
  } finally {
    albumLoading.value = false
  }
}

const resetAlbumFilters = () => {
  albumKeyword.value = ''
  albumPage.value = 1
  fetchAlbums()
}

const openAlbumDialog = (row) => {
  if (row) {
    albumDialogMode.value = 'edit'
    Object.assign(albumForm, {
      id: String(row.id),
      title: row.title || row.name || '',
      artistName: formatArtistNames(row.artistName || row.artist || ''),
      description: row.description || row.summary || '',
      coverUrl: row.coverUrl || row.cover || '',
      pendingCoverFile: null,
      tags: parseTags(row.tags || row.tagNames || row.label),
      trackIds: resolveTrackIds(row),
      status: row.status ?? albumStatusOnline,
    })
  } else {
    albumDialogMode.value = 'create'
    Object.assign(albumForm, {
      id: null,
      title: '',
      artistName: '',
      description: '',
      coverUrl: '',
      pendingCoverFile: null,
      tags: [],
      trackIds: [],
      status: albumStatusOnline,
    })
  }
  albumDialogVisible.value = true
  markAlbumSnapshot()
  refreshTrackOptions()
}

const saveAlbum = async () => {
  const trimmedTitle = albumForm.title?.trim()
  if (!trimmedTitle) {
    ElMessage.warning('请输入专辑标题')
    return
  }
  if (albumFormRef.value) {
    try {
      await albumFormRef.value.validate()
    } catch (error) {
      return
    }
  }
  // 如果有待上传的封面文件，先上传
  let coverUrl = albumForm.coverUrl
  if (albumForm.pendingCoverFile) {
    try {
      coverUrl = normalizeCoverUrl(await uploadMusicCover(albumForm.pendingCoverFile))
      albumForm.pendingCoverFile = null
    } catch (error) {
      console.error('封面上传失败', error)
      ElMessage.error(error?.message || '封面上传失败')
      return
    }
  }
  const payload = {
    title: trimmedTitle,
    artistName: normalizeArtistInput(albumForm.artistName),
    description: albumForm.description,
    coverUrl: normalizeCoverUrl(coverUrl),
    label: albumForm.tags?.length ? albumForm.tags.join(',') : '',
    trackIds: albumForm.trackIds,
    status: albumForm.status,
  }
  try {
    if (albumDialogMode.value === 'create') {
      await createAdminAlbum(payload)
      ElMessage.success('专辑已创建')
    } else {
      await updateAdminAlbum(albumForm.id, payload)
      ElMessage.success('专辑已更新')
    }
    albumDialogVisible.value = false
    albumDialogSnapshot.value = ''
    fetchAlbums()
    refreshAlbumOptions()
  } catch (error) {
    console.error('保存专辑失败', error)
    ElMessage.error(error?.message || '保存专辑失败')
  }
}

const handleAlbumDelete = async (row) => {
  try {
    await ElMessageBox.confirm(`确认删除专辑「${row.name || row.title || row.id}」吗？`, '提示', {
      type: 'warning',
    })
    await deleteAdminAlbum(row.id)
    ElMessage.success('专辑已删除')
  } catch (error) {
    if (error === 'cancel' || error === 'close') {
      return
    }
    console.error('删除专辑失败', error)
    ElMessage.error(error?.message || '删除专辑失败')
  } finally {
    await fetchAlbums()
  }
}

const toggleAlbumStatus = async (row) => {
  const nextStatus = row.status === albumStatusOnline ? albumStatusOffline : albumStatusOnline
  try {
    await updateAdminAlbum(row.id, { status: nextStatus })
    ElMessage.success('状态已更新')
    fetchAlbums()
    refreshAlbumOptions()
  } catch (error) {
    console.error('更新专辑状态失败', error)
    ElMessage.error(error?.message || '更新专辑状态失败')
  }
}

onMounted(() => {
  fetchTracks()
  fetchPlaylists()
  fetchAlbums()
  refreshTrackOptions()
  refreshAlbumOptions()
  fetchTagOptions()
})

watch(() => trackDialogVisible.value, (visible) => {
  if (!visible) {
    trackDialogSnapshot.value = ''
  }
})

watch(() => playlistDialogVisible.value, (visible) => {
  if (!visible) {
    playlistDialogSnapshot.value = ''
  }
})

watch(() => albumDialogVisible.value, (visible) => {
  if (!visible) {
    albumDialogSnapshot.value = ''
  }
})
</script>

<style scoped>
@import '@/assets/styles/admin-action-btn.css';
.music-manage {
  padding: 16px 12px;
}

.music-title {
  font-size: 20px;
  font-weight: 600;
  margin-bottom: 12px;
}

.music-tabs {
  background: #fff;
}

.toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 16px;
  align-items: center;
}

.toolbar-input {
  width: 220px;
}

.pagination {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}

.music-form {
  padding-right: 12px;
}

.upload-hint {
  margin-bottom: 12px;
  color: #606266;
  font-size: 14px;
}

.upload-hint-text {
  margin-top: 4px;
  color: #909399;
  font-size: 12px;
}

.upload-status-text {
  margin-top: 6px;
  font-size: 12px;
  color: #909399;
}

.inline-button {
  margin-left: 12px;
}

.tag-select {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.tag-hint {
  font-size: 12px;
  color: #909399;
}

.thumb-placeholder {
  width: 72px;
  height: 72px;
  border-radius: 6px;
  border: 1px dashed #dcdfe6;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #909399;
  font-size: 12px;
}

:deep(.track-id-column .cell) {
  white-space: nowrap;
}
</style>
