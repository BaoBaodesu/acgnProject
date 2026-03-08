<template>
  <div class="video-manage comic-manage">
    <h3 class="list-title">漫画管理</h3>
    <div class="toolbar">
      <el-input
          v-model="keyword"
          placeholder="搜索标题"
          clearable
          style="width: 220px;"
          @keyup.enter="handleSearch"
      />
      <el-select
          v-model="statusFilter"
          placeholder="状态"
          clearable
          style="width: 140px;"
          @change="handleSearch"
      >
        <el-option v-for="item in comicStatusOptions" :key="item.value" :value="item.value" :label="item.label" />
      </el-select>
      <el-select
          v-model="seriesTypeFilter"
          placeholder="系列"
          clearable
          style="width: 140px;"
          @change="handleSearch"
      >
        <el-option v-for="item in seriesTypeOptions" :key="item.value" :value="item.value" :label="item.label" />
      </el-select>
      <el-button @click="resetFilters">重置</el-button>
      <el-button type="success" @click="openCreateDialog">添加漫画</el-button>
    </div>

    <el-table
        :data="tableData"
        border
        stripe
        v-loading="isLoading"
        style="width: 100%; table-layout: fixed;"
        row-key="id"
    >
      <el-table-column label="漫画信息" min-width="640">
        <template #default="{ row }">
          <div
              class="admin-card-row"
              :class="{ 'is-hover': hoverRowId === row.id }"
              @mouseenter="hoverRowId = row.id"
              @mouseleave="hoverRowId = null"
          >
            <!-- A5 封面 -->
            <div class="admin-card-thumb admin-card-thumb-a5">
              <el-image
                  :src="row.cover"
                  fit="cover"
                  :preview-src-list="row.cover ? [row.cover] : []"
                  :preview-teleported="true"
              >
                <template #error>
                  <div class="admin-thumb-placeholder">无封面</div>
                </template>
              </el-image>
            </div>

            <!-- 信息部分 -->
            <div class="admin-card-info">
              <div class="admin-card-title-row">
                <div class="admin-card-title" :title="row.title">
                  {{ row.title || '未命名漫画' }}
                </div>
                <el-tag size="small" :type="statusTagType(row.status)">
                  {{ comicStatusMap[row.status] || '未知状态' }}
                </el-tag>
              </div>

              <div class="admin-card-meta">
                <span>漫画 ID：{{ row.id }}</span>
              </div>

              <div class="admin-card-meta">
                <span>系列：{{ seriesTypeMap[row.seriesType] || '-' }}</span>
                <span>章节数：{{ row.totalChapters ?? 0 }}</span>
              </div>
              <span>页面模式：{{ pageDisplayModeMap[row.pageDisplayMode] || '单页' }}</span>
              <div class="admin-card-meta">
                <span>阅读模式：{{ readingModeMap[row.readingMode] || '-' }}</span>
                <span v-if="row.pageTurnDirection">
              翻页方向：{{ pageTurnMap[row.pageTurnDirection] || '-' }}
            </span>
              </div>

              <!-- 操作按钮 -->
              <div
                  class="admin-action-bar"
                  :class="{ 'is-visible': adminSettings.actionButtonMode === 'always' || hoverRowId === row.id }"
              >
                <div class="admin-action-buttons">
                  <el-button class="admin-action-btn" type="primary" size="small" @click="openEditDialog(row)">
                    编辑信息
                  </el-button>
                  <el-button class="admin-action-btn" type="primary" size="small" @click="openChapterDrawer(row)">
                    章节管理
                  </el-button>
                  <el-button class="admin-action-btn" size="small" @click="openRelationDialog(row)">
                    关联内容
                  </el-button>
                  <el-button class="admin-stats-btn" type="primary" size="small" @click="openStats(row)">
                    查看统计
                  </el-button>
                  <el-button class="admin-delete-btn" size="small" type="danger" @click="deleteComicRow(row)">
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
          v-model:current-page="currentPage"
          v-model:page-size="pageSize"
          layout="prev, pager, next, jumper"
          :total="total"
          @current-change="onPageChange"
          @size-change="onPageSizeChange"
      />
    </div>

    <el-dialog
        v-model="dialogVisible"
        :title="dialogMode === 'create' ? '添加漫画' : '编辑漫画'"
        width="640px"
        destroy-on-close
        :before-close="handleComicDialogBeforeClose"
    >
      <el-form :model="comicForm" label-width="120px" class="form-grid">
        <el-form-item label="标题">
          <el-input v-model="comicForm.title" placeholder="请输入标题" />
        </el-form-item>
        <el-form-item label="封面" class="full">
          <el-upload
              class="admin-cover-upload"
              drag
              :auto-upload="false"
              accept="image/*"
              :show-file-list="false"
              :on-change="onCoverFileChange"
          >
            <!-- 有封面时的预览 -->
            <div v-if="coverPreview" class="admin-cover-preview-box" style="pointer-events: none;">
              <img :src="coverPreview" class="admin-cover-preview-img" />
              <div class="admin-cover-reupload-hint">拖拽或点击重新上传</div>
            </div>

            <!-- 无封面时 -->
            <div v-else class="admin-cover-placeholder">
              将图片拖到此处 或 点击上传
            </div>
          </el-upload>
          <input
              ref="coverFileInputRef"
              type="file"
              accept="image/*"
              class="hidden-file"
              @change="onCropperFileChange"
          />
          <el-button size="small" @click="openCoverCropper">裁剪封面</el-button>
          <el-button size="small" text v-if="coverPreview || comicForm.coverUrl" @click.prevent="clearCover">
            清除
          </el-button>
        </el-form-item>

        <el-form-item label="状态">
          <el-select v-model="comicForm.status" placeholder="选择状态">
            <el-option v-for="item in comicStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="系列类型">
          <el-select v-model="comicForm.seriesType">
            <el-option v-for="item in seriesTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="章节总数">
          <el-input-number v-model="comicForm.totalChapters" :min="0" />
        </el-form-item>
        <el-form-item label="阅读模式">
          <el-select v-model="comicForm.readingMode">
            <el-option v-for="item in readingModeOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="showPageDisplayMode" label="页面模式">
          <el-select v-model="comicForm.pageDisplayMode">
            <el-option
                v-for="item in pageDisplayModeOptions"
                :key="item.value"
                :label="item.label"
                :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item v-if="showPageTurn" label="翻页方向">
          <el-select v-model="comicForm.pageTurnDirection">
            <el-option v-for="item in pageTurnOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="更新计划" class="full">
          <div class="schedule-editor">
            <div
                v-for="(item, index) in comicForm.weeklySchedules"
                :key="`comic-schedule-${index}`"
                class="schedule-row"
            >
              <el-select v-model="item.weekday" placeholder="周几" style="width: 100px;">
                <el-option
                    v-for="opt in weekdayOptions"
                    :key="opt.value"
                    :label="opt.label"
                    :value="opt.value"
                />
              </el-select>
              <el-time-picker
                  v-model="item.timeOfDay"
                  placeholder="时间"
                  value-format="HH:mm:ss"
                  format="HH:mm"
                  style="width: 120px;"
              />
              <el-switch v-model="item.status" :active-value="1" :inactive-value="0" />
              <el-input v-model="item.remark" placeholder="备注" />
              <el-button text type="danger" @click="removeScheduleRow(index)">移除</el-button>
            </div>
            <el-button size="small" @click="addScheduleRow">添加更新</el-button>
            <div class="schedule-hint">配置每周更新日与预计更新时间。</div>
          </div>
        </el-form-item>
        <el-form-item label="标签">
          <div class="tag-selector">
            <div class="selected-tags" v-if="selectedTags.length">
              <el-tag
                  v-for="tag in selectedTags"
                  :key="tag.id"
                  closable
                  @close="removeSelectedTag(tag.id)"
              >
                {{ tag.name }}
              </el-tag>
            </div>
            <div class="selected-tags empty" v-else>
              <span class="placeholder">未选择标签</span>
            </div>
            <el-button size="small" @click="openTagSelectorDialog">选择标签</el-button>
          </div>
        </el-form-item>
        <el-form-item label="简介" class="full">
          <el-input v-model="comicForm.summary" type="textarea" :rows="4" placeholder="用于用户端漫画详情页展示的简介" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="requestComicDialogClose">取消</el-button>
        <el-button type="primary" @click="saveComic">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog
        v-model="tagSelectorVisible"
        title="选择标签"
        width="480px"
        :close-on-click-modal="false"
    >
      <div class="tag-dialog-body">
        <el-input
            v-model="tagSearchKeyword"
            placeholder="搜索标签名称"
            size="small"
            clearable
            class="tag-search-input"
            style="margin-bottom: 8px;"
        />
        <el-skeleton :loading="tagLoading" animated :rows="4">
          <template #default>
            <el-empty description="暂无标签" v-if="!filteredTagOptions.length && !tagLoading" />
            <el-checkbox-group
                v-else
                v-model="tagSelection"
                :max="3"
                class="tag-checkbox-group"
            >
              <el-checkbox
                  v-for="tag in filteredTagOptions"
                  :key="tag.id"
                  :label="tag.id"
              >
                {{ tag.name }}
              </el-checkbox>
            </el-checkbox-group>
          </template>
        </el-skeleton>
      </div>
      <template #footer>
        <div class="tag-dialog-footer">
          <span class="hint">最多选择 3 个标签</span>
          <div class="actions">
            <el-button @click="tagSelectorVisible = false">取消</el-button>
            <el-button type="primary" @click="confirmTagSelection">确定</el-button>
          </div>
        </div>
      </template>
    </el-dialog>

    <el-dialog
        v-model="coverCropperVisible"
        title="裁剪封面"
        width="720px"
        :close-on-click-modal="false"
        @closed="onCoverDialogClosed"
    >
      <div class="cover-dialog-toolbar">
        <el-button @click="triggerCoverSelect">选择图片</el-button>
      </div>
      <div v-if="coverCropperPreviewUrl" class="cover-cropper-wrap">
        <img
            ref="coverCropperImgRef"
            :src="coverCropperPreviewUrl"
            alt="cover-crop"
            class="cover-cropper-img"
            @load="initCoverCropper"
        />
      </div>
      <div v-else class="cover-cropper-placeholder">请选择一张图片进行裁剪</div>
      <template #footer>
        <el-button @click="cancelCoverCrop">取消</el-button>
        <el-button type="primary" @click="confirmCoverCrop">确定</el-button>
      </template>
    </el-dialog>

    <el-drawer
        v-model="chapterDrawerVisible"
        size="60%"
        destroy-on-close
        @closed="onChapterDrawerClosed"
    >
      <template #header>
        <div class="drawer-header">
          <div class="drawer-title-text">
            章节管理<span v-if="chapterContext"> - {{ chapterContext.title }}</span>
          </div>
        </div>
      </template>
      <div class="episode-toolbar">
        <el-button type="primary" :disabled="!chapterContext" @click="openChapterDialog('create')">新建章节</el-button>
      </div>
      <el-table
          ref="chapterTableRef"
          :data="chapterList"
          border
          stripe
          row-key="id"
          v-loading="chapterLoading"
      >
        <el-table-column width="60" align="center">
          <template #default>
            <span class="episode-drag-handle">
              <el-icon><MenuIcon /></el-icon>
            </span>
          </template>
        </el-table-column>
        <el-table-column label="章节" min-width="260">
          <template #default="{ row }">
            <div class="chapter-title">
              <span class="chapter-no">第 {{ row.chapterNo }} 章</span>
              <span class="chapter-name">{{ row.title }}</span>
            </div>
            <div class="chapter-meta">
              <span>页数：{{ row.pageCount ?? 0 }}</span>
              <span v-if="row.publishTime">发布时间：{{ formatDateTime(row.publishTime) }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="120">
          <template #default="{ row }">
            <el-tag size="small" :type="statusTagType(row.status)">
              {{ comicStatusMap[row.status] || '-' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="360" align="right">
          <template #default="{ row }">
            <el-button size="small" text type="primary" @click="openChapterUploadDialog(row)">上传压缩包</el-button>
            <el-button size="small" @click="openPageDrawer(row)">图片管理</el-button>
            <el-button size="small" type="primary" @click="openChapterDialog('edit', row)">编辑</el-button>
            <el-button size="small" type="warning" @click="resendChapterNotify(row)">重发通知</el-button>
            <el-button size="small" type="danger" @click="deleteChapter(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-drawer>

    <el-dialog v-model="chapterDialogVisible" :title="chapterDialogMode === 'create' ? '新建章节' : '编辑章节'" width="520px" destroy-on-close>
      <el-form :model="chapterForm" label-width="110px">
        <el-form-item label="章节序号">
          <el-input-number v-model="chapterForm.chapterNo" :min="1" />
        </el-form-item>
        <el-form-item label="章节标题">
          <el-input v-model="chapterForm.title" placeholder="请输入章节标题" />
        </el-form-item>
        <el-form-item label="章节状态">
          <el-select v-model="chapterForm.status" :disabled="chapterForm.schedulePublish">
            <el-option v-for="item in comicStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
          <span v-if="chapterForm.schedulePublish" class="chapter-form-hint">定时发布时章节为下架，到点自动上架</span>
        </el-form-item>
        <el-form-item label="定时发布">
          <el-switch v-model="chapterForm.schedulePublish" :active-value="true" :inactive-value="false" />
        </el-form-item>
        <el-form-item v-if="chapterForm.schedulePublish" label="定时上架时间">
          <el-date-picker
              v-model="chapterForm.scheduledPublishTime"
              type="datetime"
              placeholder="选择定时上架时间"
              value-format="YYYY-MM-DDTHH:mm:ss"
              style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="页数">
          <el-input-number v-model="chapterForm.pageCount" :min="0" />
        </el-form-item>
        <el-form-item label="发布时间">
          <el-date-picker
              v-model="chapterForm.publishTime"
              type="datetime"
              placeholder="选择发布时间"
              value-format="YYYY-MM-DDTHH:mm:ss"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="chapterDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveChapter">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog
        v-model="chapterUploadDialogVisible"
        title="上传章节压缩包"
        width="640px"
        destroy-on-close
        @closed="resetChapterUploadState"
    >
      <el-form :model="chapterUploadForm" label-width="120px">
        <el-form-item label="选择章节">
          <el-select v-model="chapterUploadForm.chapterId" placeholder="请选择章节" :disabled="chapterUploadLoading">
            <el-option
                v-for="item in chapterList"
                :key="item.id"
                :label="`第 ${item.chapterNo} 章 - ${item.title}`"
                :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="上传文件">
          <el-upload
              drag
              :auto-upload="false"
              :limit="1"
              accept=".zip,.cbz,.rar,.cbr,.7z,.cb7"
              :file-list="chapterUploadFileList"
              :on-change="handleChapterUploadFileChange"
              :on-remove="handleChapterUploadFileRemove"
              :disabled="chapterUploadLoading"
          >
            <el-icon class="upload-icon"><UploadFilled /></el-icon>
            <div class="el-upload__text">将章节压缩包拖到此处，或 <em>点击上传</em></div>
            <div class="el-upload__tip">支持 zip/cbz/rar/7z，上传后会交由后端解压并写入对应章节的图片</div>
          </el-upload>
        </el-form-item>
        <el-form-item label="覆盖现有页面">
          <el-switch v-model="chapterUploadForm.overwrite" :disabled="chapterUploadLoading" />
        </el-form-item>
        <el-form-item label="上传进度" v-if="chapterUploadProgress > 0 || chapterUploadPolling">
          <el-progress
              :percentage="chapterUploadProgress"
              :status="chapterUploadStatusType"
              :stroke-width="14"
              class="pg"
          />
          <div class="upload-status-text">{{ chapterUploadStatus || '正在上传' }}</div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="chapterUploadDialogVisible = false" :disabled="chapterUploadLoading">取消</el-button>
        <el-button
            type="primary"
            @click="submitChapterUpload"
            :loading="chapterUploadLoading"
            :disabled="chapterUploadLoading"
        >
          {{ chapterUploadPolling ? '后台处理中' : '开始上传' }}
        </el-button>
      </template>
    </el-dialog>


    <el-drawer
        v-model="pageDrawerVisible"
        size="50%"
        direction="rtl"
        destroy-on-close
        @closed="onPageDrawerClosed"
    >
      <template #header>
        <div class="drawer-header">
          <div class="drawer-title-text">
            页面管理<span v-if="pageContext"> - 第 {{ pageContext.chapterNo }} 章 {{ pageContext.title }}</span>
          </div>
        </div>
      </template>
      <div class="episode-toolbar">
        <el-button type="primary" :disabled="!pageContext" @click="openPageDialog('create')">添加图片</el-button>
      </div>
      <el-table
          ref="pageTableRef"
          :data="pageList"
          border
          stripe
          row-key="id"
          v-loading="pageLoading"
      >
        <el-table-column width="60" align="center">
          <template #default>
            <span class="episode-drag-handle">
              <el-icon><MenuIcon /></el-icon>
            </span>
          </template>
        </el-table-column>
        <el-table-column label="预览" width="120">
          <template #default="{ row }">
            <el-image :src="row.previewUrl" class="page-preview" fit="cover" :preview-src-list="row.previewUrl ? [row.previewUrl] : []" :preview-teleported="true">
              <template #error>
                <div class="page-preview placeholder">无图</div>
              </template>
            </el-image>
          </template>
        </el-table-column>
        <el-table-column label="信息" min-width="220">
          <template #default="{ row }">
            <div class="page-info">
              <div>第 {{ row.pageNo }} 页</div>
              <div class="page-size">尺寸：
                <span v-if="row.width && row.height">{{ row.width }} × {{ row.height }}</span>
                <span v-else>-</span>
              </div>
              <div class="page-size">大小：{{ formatBytes(row.sizeBytes) }}</div>
              <div class="page-size">文件：{{ row.fileName || extractFileName(row.imageUrl) }}</div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" align="right">
          <template #default="{ row }">
            <el-button size="small" type="primary" @click="openPageDialog('edit', row)">编辑</el-button>
            <el-button size="small" type="danger" @click="deletePage(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-drawer>

    <el-dialog v-model="pageDialogVisible" :title="pageDialogMode === 'create' ? '添加图片' : '编辑图片'" width="520px" destroy-on-close>
      <el-form :model="pageForm" label-width="120px">
        <el-form-item label="图片地址">
          <el-input v-model="pageForm.imageUrl" placeholder="支持相对或绝对地址" />
        </el-form-item>
        <el-form-item label="页面序号" v-if="pageDialogMode === 'edit'">
          <el-input-number v-model="pageForm.pageNo" :min="1" />
        </el-form-item>
        <el-form-item label="宽度">
          <el-input-number v-model="pageForm.width" :min="0" />
        </el-form-item>
        <el-form-item label="高度">
          <el-input-number v-model="pageForm.height" :min="0" />
        </el-form-item>
        <el-form-item label="文件大小">
          <el-input-number v-model="pageForm.sizeBytes" :min="0" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="pageDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="savePage">保存</el-button>
      </template>
    </el-dialog>

    <ContentStatsDrawer
      v-model:visible="statsDrawerVisible"
      :content-id="statsTargetId"
      :content-type="3"
      :content-title="statsTargetTitle"
    />

    <ContentRelationDialog
      v-model:visible="relationDialogVisible"
      :content-id="relationTargetId"
      :content-type="3"
    />
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick, watch, onBeforeUnmount } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import Sortable from 'sortablejs'
import { Menu as MenuIcon, UploadFilled } from '@element-plus/icons-vue'
import { useAdminSettings } from '@/js/adminSettings.js'
import { useAvatarCropper } from '@/js/useAvatarCropper.js'
import '@/assets/styles/admin-card.css'
import ContentStatsDrawer from '@/components/admin/stats/ContentStatsDrawer.vue'
import ContentRelationDialog from '@/components/admin/ContentRelationDialog.vue'
import {
  getComicList,
  getComicDetail,
  createComic,
  updateComic,
  deleteComic,
  getComicChapters,
  createComicChapter,
  updateComicChapter,
  deleteComicChapter,
  resendComicChapterNotify,
  reorderComicChapters,
  getChapterPages,
  createChapterPage,
  updateChapterPage,
  deleteChapterPage,
  reorderChapterPages,
  toAbsoluteUrl,
  uploadComicCover,
  uploadComicChapterArchive,
  getComicUploadTaskStatus,
  getComicWeeklySchedule,
  updateComicWeeklySchedule,
} from '@/api/comicApi.js'
import { listTags } from '@/api/tag.js'

const { getSettings } = useAdminSettings()
const adminSettings = getSettings()

const keyword = ref('')
const statusFilter = ref()
const seriesTypeFilter = ref()
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const tableData = ref([])
const isLoading = ref(false)
const hoverRowId = ref(null)
const statsDrawerVisible = ref(false)
const statsTargetId = ref(null)
const statsTargetTitle = ref('')
const relationDialogVisible = ref(false)
const relationTargetId = ref(null)

const comicStatusOptions = [
  { label: '连载中', value: 1 },
  { label: '已完结', value: 2 },
  { label: '已下架', value: 3 },
]
const comicStatusMap = { 1: '连载中', 2: '已完结', 3: '已下架' }
const seriesTypeOptions = [
  { label: '单卷', value: 0 },
  { label: '连载', value: 1 },
]
const seriesTypeMap = { 0: '单卷', 1: '连载' }
const readingModeOptions = [
  { label: '左右翻页', value: 'HORIZONTAL_FLIP' },
  { label: '上下滚动', value: 'VERTICAL_SCROLL' },
]
const readingModeMap = { HORIZONTAL_FLIP: '左右翻页', VERTICAL_SCROLL: '上下滚动' }
const pageTurnOptions = [
  { label: '从左到右', value: 'NORMAL' },
  { label: '从右到左', value: 'MANGA' },
]
const pageTurnMap = { NORMAL: '从左到右', MANGA: '从右到左' }

function openStats(row) {
  statsTargetId.value = row.comicId ?? row.id
  statsTargetTitle.value = row.title ?? ''
  statsDrawerVisible.value = true
}

function openRelationDialog(row) {
  relationTargetId.value = row.comicId ?? row.id
  relationDialogVisible.value = true
}

const pageDisplayModeOptions = [
  { label: '单页', value: 'SINGLE' },
  { label: '双页', value: 'DOUBLE' },
]
const pageDisplayModeMap = { SINGLE: '单页', DOUBLE: '双页' }
const dialogVisible = ref(false)
const dialogMode = ref('create')
const comicDialogSnapshot = ref('')

const weekdayOptions = [
  { label: '周一', value: 0 },
  { label: '周二', value: 1 },
  { label: '周三', value: 2 },
  { label: '周四', value: 3 },
  { label: '周五', value: 4 },
  { label: '周六', value: 5 },
  { label: '周日', value: 6 },
]

function normalizeWeeklySchedules(items) {
  if (!Array.isArray(items)) return []
  return items.map(item => ({
    weekday: item?.weekday ?? 0,
    timeOfDay: item?.timeOfDay ?? '',
    status: item?.status ?? 1,
    remark: item?.remark ?? '',
  }))
}

function addScheduleRow() {
  comicForm.weeklySchedules = [
    ...(Array.isArray(comicForm.weeklySchedules) ? comicForm.weeklySchedules : []),
    { weekday: 0, timeOfDay: '', status: 1, remark: '' },
  ]
}

function removeScheduleRow(index) {
  if (!Array.isArray(comicForm.weeklySchedules)) return
  comicForm.weeklySchedules = comicForm.weeklySchedules.filter((_, idx) => idx !== index)
}
const comicForm = reactive({
  id: null,
  title: '',
  coverUrl: '',
  status: 1,
  sourceType: 0,
  seriesType: 1,
  totalChapters: 0,
  readingMode: 'HORIZONTAL_FLIP',
  pageTurnDirection: 'NORMAL',
  pageDisplayMode: 'SINGLE',
  tagIds: [],
  weeklySchedules: [],
  summary: '',
})

const coverPreview = ref('')
const coverBlob = ref(null)
let coverObjectUrl = ''

const {
  fileInputRef: coverFileInputRef,
  cropperVisible: coverCropperVisible,
  cropperImgRef: coverCropperImgRef,
  cropperPreviewUrl: coverCropperPreviewUrl,
  triggerSelectFile: triggerCoverSelect,
  onFileChange: onCropperFileChange,
  initCropper: initCoverCropper,
  destroyCropper: destroyCoverCropper,
  cancelCrop: cancelCoverCrop,
  getCroppedBlob: getCoverCroppedBlob,
} = useAvatarCropper({
  mode: 'crop-only',
  aspectRatio: 148 / 210,
  outputWidth: 1480,
  outputHeight: 2100,
  toPNG: true,
})

const showPageTurn = computed(() => comicForm.readingMode === 'HORIZONTAL_FLIP')
const showPageDisplayMode = computed(() => comicForm.readingMode === 'HORIZONTAL_FLIP')

watch(() => comicForm.readingMode, (mode) => {
  if (mode !== 'HORIZONTAL_FLIP') {
    comicForm.pageDisplayMode = 'SINGLE'
  } else if (!comicForm.pageDisplayMode) {
    comicForm.pageDisplayMode = 'SINGLE'
  }
})
const buildComicDialogSnapshot = () => JSON.stringify({
  form: { ...comicForm, tagIds: Array.isArray(comicForm.tagIds) ? [...comicForm.tagIds] : [] },
  coverPreview: coverPreview.value || '',
  hasCoverBlob: !!coverBlob.value,
})

const isComicDialogDirty = () => dialogVisible.value
    && comicDialogSnapshot.value
    && buildComicDialogSnapshot() !== comicDialogSnapshot.value

const markComicDialogSnapshot = () => {
  comicDialogSnapshot.value = buildComicDialogSnapshot()
}

const handleComicDialogBeforeClose = (done) => {
  if (!isComicDialogDirty()) {
    done()
    return
  }
  ElMessageBox.confirm('当前内容尚未保存，确定离开吗？', '提示', { type: 'warning' })
      .then(() => done())
      .catch(() => {})
}

const requestComicDialogClose = () => {
  if (!isComicDialogDirty()) {
    dialogVisible.value = false
    return
  }
  ElMessageBox.confirm('当前内容尚未保存，确定离开吗？', '提示', { type: 'warning' })
      .then(() => {
        dialogVisible.value = false
      })
      .catch(() => {})
}
const chapterUploadStatusType = computed(() => {
  if (chapterUploadStatus.value && /失败|错误/i.test(chapterUploadStatus.value)) return 'exception'
  if (chapterUploadProgress.value >= 100 && !chapterUploadPolling.value) return 'success'
  return undefined
})

function openCoverCropper() {
  if (coverPreview.value && !coverCropperPreviewUrl.value) {
    coverCropperPreviewUrl.value = coverPreview.value
  }
  coverCropperVisible.value = true
  if (!coverCropperPreviewUrl.value) {
    triggerCoverSelect()
  }
}

async function confirmCoverCrop() {
  try {
    const blob = await getCoverCroppedBlob()
    if (!blob) {
      ElMessage.error('裁剪失败，请重试')
      return
    }
    coverBlob.value = blob
    if (coverObjectUrl) URL.revokeObjectURL(coverObjectUrl)
    coverObjectUrl = URL.createObjectURL(blob)
    coverPreview.value = coverObjectUrl
    coverCropperVisible.value = false
  } catch (error) {
    ElMessage.error(error?.message || '裁剪失败，请重试')
  }
}

function setCoverPreview(url) {
  if (coverObjectUrl) {
    URL.revokeObjectURL(coverObjectUrl)
    coverObjectUrl = ''
  }
  coverBlob.value = null
  coverPreview.value = url ? toAbsoluteUrl(url) : ''
}

function clearCover() {
  setCoverPreview('')
  comicForm.coverUrl = ''
}

function resetCoverState() {
  setCoverPreview('')
  coverBlob.value = null
  if (coverCropperPreviewUrl.value) {
    destroyCoverCropper()
  }
}

function onCoverDialogClosed() {
  destroyCoverCropper()
}

function sanitizeFileName(name) {
  if (!name) return ''
  return name.replace(/[\\/:*?"<>|]/g, '').replace(/\s+/g, '')
}

function onCoverFileChange(uploadFile) {
  const file = uploadFile?.raw
  if (!file) return
  if (coverObjectUrl) {
    URL.revokeObjectURL(coverObjectUrl)
  }
  coverObjectUrl = URL.createObjectURL(file)
  coverPreview.value = coverObjectUrl
  coverBlob.value = file
  coverCropperPreviewUrl.value = coverObjectUrl
  coverCropperVisible.value = true
}


async function fetchComics() {
  isLoading.value = true
  try {
    const { items, total: totalCount } = await getComicList({
      page: currentPage.value,
      pageSize: pageSize.value,
      keyword: keyword.value?.trim() || undefined,
      status: statusFilter.value ?? undefined,
      seriesType: seriesTypeFilter.value ?? undefined,
    })
    tableData.value = items.map(item => ({
      ...item,
      cover: item.cover || toAbsoluteUrl(item.coverUrl),
    }))
    const safeTotal = Number(totalCount ?? items.length)
    total.value = Number.isFinite(safeTotal) && safeTotal > 0 ? safeTotal : items.length
  } catch (e) {
    console.error('获取漫画列表失败', e)
    ElMessage.error(e?.message || '获取漫画列表失败')
  } finally {
    isLoading.value = false
  }
}

function handleSearch() {
  currentPage.value = 1
  fetchComics()
}

function resetFilters() {
  keyword.value = ''
  statusFilter.value = undefined
  seriesTypeFilter.value = undefined
  currentPage.value = 1
  fetchComics()
}

function statusTagType(status) {
  if (status === 1) return 'success'
  if (status === 2) return 'info'
  if (status === 3) return 'warning'
  return 'info'
}

function openCreateDialog() {
  dialogMode.value = 'create'
  Object.assign(comicForm, {
    id: null,
    title: '',
    coverUrl: '',
    status: 1,
    sourceType: 0,
    seriesType: 1,
    totalChapters: 0,
    readingMode: 'HORIZONTAL_FLIP',
    pageTurnDirection: 'NORMAL',
    pageDisplayMode: 'SINGLE',
    tagIds: [],
    weeklySchedules: [],
    summary: '',
  })
  resetCoverState()
  dialogVisible.value = true
  markComicDialogSnapshot()
}

async function openEditDialog(row) {
  if (!row?.id) return
  dialogMode.value = 'edit'
  resetCoverState()
  try {
    const [detail, schedules] = await Promise.all([
      getComicDetail(row.id),
      getComicWeeklySchedule(row.id),
    ])
    await ensureTagOptions()
    mergeTagOptions(Array.isArray(detail?.raw?.tagList) ? detail.raw.tagList : [])
    const tagIds = extractTagIds(
        detail?.raw?.tagList,
        detail?.raw?.tagObjects,
        Array.isArray(detail?.raw?.tags) ? detail.raw.tags : undefined,
    ).slice(0, 3)
    Object.assign(comicForm, {
      id: detail.id,
      title: detail.title ?? row.title ?? '',
      coverUrl: detail.coverUrl ?? row.coverUrl ?? '',
      status: detail.status ?? row.status ?? 1,
      sourceType: detail.sourceType ?? row.sourceType ?? 0,
      seriesType: detail.seriesType ?? row.seriesType ?? 1,
      totalChapters: detail.totalChapters ?? row.totalChapters ?? 0,
      readingMode: detail.readingMode ?? row.readingMode ?? 'HORIZONTAL_FLIP',
      pageTurnDirection: detail.pageTurnDirection ?? row.pageTurnDirection ?? 'NORMAL',
      pageDisplayMode: detail.pageDisplayMode ?? row.pageDisplayMode ?? 'SINGLE',
      tagIds,
      weeklySchedules: normalizeWeeklySchedules(schedules),
      summary: detail.summary || '',
    })
    setCoverPreview(comicForm.coverUrl)
  } catch (e) {
    console.error('获取漫画详情失败', e)
    ElMessage.error(e?.message || '获取漫画详情失败')
    return
  }
  dialogVisible.value = true
  markComicDialogSnapshot()
}

async function saveComic() {
  if (!comicForm.title) {
    ElMessage.warning('请填写标题')
    return
  }
  const payload = {
    title: comicForm.title,
    coverUrl: comicForm.coverUrl,
    status: comicForm.status,
    sourceType: comicForm.sourceType ?? 0,
    seriesType: comicForm.seriesType,
    totalChapters: comicForm.totalChapters ?? 0,
    readingMode: comicForm.readingMode,
    pageTurnDirection: showPageTurn.value ? comicForm.pageTurnDirection : null,
    pageDisplayMode: showPageDisplayMode.value ? comicForm.pageDisplayMode : 'SINGLE',
    summary: comicForm.summary,
  }
  const selectedTags = resolveSelectedTags()
  payload.tags = selectedTags
  try {
    if (coverBlob.value) {
      const blob = coverBlob.value
      const ext = blob.type === 'image/png' ? 'png' : 'jpg'
      const fileNameBase = sanitizeFileName(comicForm.title || `comic-${comicForm.id || ''}`)
      const file = new File([blob], `${fileNameBase || 'comic-cover'}.${ext}`, { type: blob.type })
      const res = await uploadComicCover({
        file,
        type: 'comic',
        contentId: comicForm.id || undefined,
        title: comicForm.title,
      })
      const url = res?.data ?? ''
      if (url) {
        comicForm.coverUrl = url
        payload.coverUrl = url
        setCoverPreview(url)
      }
      coverBlob.value = null
    }
    let targetId = comicForm.id
    if (dialogMode.value === 'create') {
      const res = await createComic(payload)
      targetId = res?.data?.comicId ?? res?.data?.id ?? res?.data ?? res?.comicId ?? res
      ElMessage.success('漫画创建成功')
    } else {
      await updateComic(comicForm.id, payload)
      ElMessage.success('漫画更新成功')
    }
    if (targetId) {
      await updateComicWeeklySchedule(targetId, comicForm.weeklySchedules)
    }
    dialogVisible.value = false
    fetchComics()
  } catch (e) {
    console.error('保存漫画失败', e)
    ElMessage.error(e?.message || '保存漫画失败')
  }
}

const tagOptions = ref([])
const tagLoading = ref(false)
const tagSearchKeyword = ref('')
let tagLoaded = false
let tagPromise = null
const tagSelectorVisible = ref(false)
const tagSelection = ref([])

const filteredTagOptions = computed(() => {
  const kw = tagSearchKeyword.value.trim().toLowerCase()
  if (!kw) return tagOptions.value
  return tagOptions.value.filter(tag => (tag.name || '').toLowerCase().includes(kw))
})

const tagMap = computed(() => {
  const map = new Map()
  tagOptions.value.forEach(tag => {
    const id = normalizeTagId(tag?.id)
    if (id == null) return
    map.set(id, { id, name: tag?.name || '' })
  })
  return map
})

const selectedTags = computed(() => {
  const map = tagMap.value
  const ids = Array.isArray(comicForm.tagIds) ? comicForm.tagIds : []
  return ids.map(id => map.get(id)).filter(Boolean)
})

async function ensureTagOptions() {
  if (tagLoaded) return tagOptions.value
  if (tagPromise) return tagPromise
  tagPromise = (async () => {
    tagLoading.value = true
    try {
      const list = await listTags()
      tagOptions.value = Array.isArray(list) ? list.map(item => ({
        id: normalizeTagId(item?.id ?? item?.tagId),
        name: item.name || item.tagName || '',
      })).filter(item => item.id != null) : []
      tagLoaded = true
    } catch (error) {
      console.error('获取标签失败', error)
      ElMessage.error(error?.message || '获取标签失败')
      tagOptions.value = []
    } finally {
      tagLoading.value = false
      tagPromise = null
    }
    return tagOptions.value
  })()
  return tagPromise
}

function mergeTagOptions(list = []) {
  if (!Array.isArray(list) || !list.length) return
  const existing = new Set(tagOptions.value.map(tag => tag.id))
  const additions = []
  list.forEach(tag => {
    const id = normalizeTagId(tag?.id ?? tag?.tagId)
    if (id == null || existing.has(id)) return
    existing.add(id)
    additions.push({
      id,
      name: tag?.name || tag?.tagName || '',
    })
  })
  if (additions.length) {
    tagOptions.value = [...tagOptions.value, ...additions]
  }
}

function extractTagIds(...sources) {
  const ids = []
  const seen = new Set()
  const push = (value) => {
    const id = normalizeTagId(value)
    if (id == null || seen.has(id)) return
    seen.add(id)
    ids.push(id)
  }
  sources.forEach(source => {
    if (!source) return
    if (Array.isArray(source)) {
      source.forEach(item => {
        if (item == null) return
        if (typeof item === 'object') {
          push(item.id ?? item.tagId)
        } else {
          push(item)
        }
      })
      return
    }
    if (typeof source === 'object') {
      push(source.id ?? source.tagId)
    } else {
      push(source)
    }
  })
  return ids
}

function normalizeTagId(value) {
  if (value == null) return null
  if (typeof value === 'number') {
    return Number.isFinite(value) ? String(value) : null
  }
  const text = String(value).trim()
  return text || null
}

function resolveSelectedTags() {
  const map = tagMap.value
  const values = Array.isArray(comicForm.tagIds) ? comicForm.tagIds : []
  const resolved = []
  values.forEach(id => {
    const tag = map.get(id)
    if (tag) resolved.push(tag)
  })
  return resolved
}

async function openTagSelectorDialog() {
  await ensureTagOptions()
  tagSelection.value = extractTagIds(comicForm.tagIds)
  tagSelectorVisible.value = true
}

function confirmTagSelection() {
  comicForm.tagIds = Array.isArray(tagSelection.value)
      ? tagSelection.value.slice(0, 3)
      : []
  tagSelectorVisible.value = false
}

function removeSelectedTag(tagId) {
  if (tagId == null) return
  const filtered = Array.isArray(comicForm.tagIds)
      ? comicForm.tagIds.filter(id => id !== tagId)
      : []
  comicForm.tagIds = filtered
  if (tagSelectorVisible.value) {
    tagSelection.value = Array.isArray(tagSelection.value)
        ? tagSelection.value.filter(id => id !== tagId)
        : []
  }
}

async function deleteComicRow(row) {
  if (!row?.id) return
  try {
    await ElMessageBox.confirm(`确定删除漫画【${row.title}】吗？`, '提示', { type: 'warning' })
    await deleteComic(row.id)
    ElMessage.success('漫画删除成功')
    fetchComics()
  } catch (e) {
    if (e !== 'cancel') {
      console.error('删除漫画失败', e)
      ElMessage.error(e?.message || '删除漫画失败')
    }
  }
}

function onPageChange(page) {
  currentPage.value = page
  fetchComics()
}

function onPageSizeChange(size) {
  pageSize.value = size
  currentPage.value = 1
  fetchComics()
}

const chapterDrawerVisible = ref(false)
const chapterContext = ref(null)
const chapterList = ref([])
const chapterLoading = ref(false)
const chapterTableRef = ref(null)
const chapterDialogVisible = ref(false)
const chapterDialogMode = ref('create')
const chapterForm = reactive({
  id: null,
  chapterNo: 1,
  title: '',
  status: 1,
  pageCount: 0,
  publishTime: '',
  schedulePublish: false,
  scheduledPublishTime: '',
})
const chapterOrdering = ref(false)
let chapterSortable = null

const chapterUploadDialogVisible = ref(false)
const chapterUploadForm = reactive({
  chapterId: null,
  overwrite: false,
})
const chapterUploadFileList = ref([])
const chapterUploadProgress = ref(0)
const chapterUploadStatus = ref('')
const chapterUploadTaskId = ref('')
const chapterUploadLoading = ref(false)
const chapterUploadPolling = ref(false)
let chapterUploadCancelled = false

function openChapterDrawer(row) {
  chapterContext.value = row
  chapterDrawerVisible.value = true
  fetchChapterList()
}

async function fetchChapterList() {
  if (!chapterContext.value?.id) return
  chapterLoading.value = true
  try {
    const { items } = await getComicChapters(chapterContext.value.id, { page: 1, pageSize: 500 })
    chapterList.value = items.map(item => ({
      ...item,
      id: item.id,
    }))
    if (!chapterUploadForm.chapterId && chapterList.value.length) {
      chapterUploadForm.chapterId = chapterList.value[0].id
    }
    await nextTick()
    initChapterSortable()
  } catch (e) {
    console.error('获取章节列表失败', e)
    ElMessage.error(e?.message || '获取章节失败')
  } finally {
    chapterLoading.value = false
  }
}

function onChapterDrawerClosed() {
  chapterContext.value = null
  chapterList.value = []
  destroyChapterSortable()
}

function openChapterDialog(mode, row) {
  if (!chapterContext.value?.id) return
  chapterDialogMode.value = mode
  if (mode === 'edit' && row) {
    Object.assign(chapterForm, {
      id: row.id,
      chapterNo: row.chapterNo,
      title: row.title,
      status: row.status ?? 1,
      pageCount: row.pageCount ?? 0,
      publishTime: row.publishTime || '',
      schedulePublish: !!(row.scheduledPublishTime),
      scheduledPublishTime: row.scheduledPublishTime || '',
    })
  } else {
    Object.assign(chapterForm, {
      id: null,
      chapterNo: chapterList.value.length + 1,
      title: '',
      status: 1,
      pageCount: 0,
      publishTime: '',
      schedulePublish: false,
      scheduledPublishTime: '',
    })
  }
  chapterDialogVisible.value = true
}

async function saveChapter() {
  if (!chapterContext.value?.id) return
  if (!chapterForm.title) {
    ElMessage.warning('请填写章节标题')
    return
  }
  if (chapterForm.schedulePublish) {
    chapterForm.status = 0
  }
  const payload = {
    chapterNo: chapterForm.chapterNo,
    title: chapterForm.title,
    status: chapterForm.status,
    pageCount: chapterForm.pageCount,
    publishTime: chapterForm.publishTime || null,
  }
  if (chapterForm.schedulePublish && chapterForm.scheduledPublishTime) {
    payload.scheduledPublishTime = chapterForm.scheduledPublishTime
  }
  try {
    if (chapterDialogMode.value === 'create') {
      await createComicChapter(chapterContext.value.id, payload)
      ElMessage.success('章节创建成功')
    } else {
      await updateComicChapter(chapterContext.value.id, chapterForm.id, payload)
      ElMessage.success('章节更新成功')
    }
    chapterDialogVisible.value = false
    fetchChapterList()
  } catch (e) {
    console.error('保存章节失败', e)
    ElMessage.error(e?.message || '保存章节失败')
  }
}

async function resendChapterNotify(row) {
  if (!chapterContext.value?.id || !row?.id) return
  try {
    await resendComicChapterNotify(chapterContext.value.id, row.id)
    ElMessage.success('章节更新通知已重发')
  } catch (e) {
    console.error('重发章节通知失败', e)
    ElMessage.error(e?.message || '重发通知失败')
  }
}

async function deleteChapter(row) {
  if (!chapterContext.value?.id || !row?.id) return
  try {
    await ElMessageBox.confirm(`确定删除第${row.chapterNo}章「${row.title}」吗？`, '提示', { type: 'warning' })
    await deleteComicChapter(chapterContext.value.id, row.id)
    ElMessage.success('章节删除成功')
    fetchChapterList()
  } catch (e) {
    if (e !== 'cancel') {
      console.error('删除章节失败', e)
      ElMessage.error(e?.message || '删除章节失败')
    }
  }
}

function openChapterUploadDialog(row) {
  if (!chapterContext.value?.id) return
  chapterUploadCancelled = false
  chapterUploadDialogVisible.value = true
  chapterUploadForm.chapterId = row?.id ?? chapterUploadForm.chapterId ?? (chapterList.value[0]?.id ?? null)
  chapterUploadForm.overwrite = false
  chapterUploadFileList.value = []
  chapterUploadProgress.value = 0
  chapterUploadStatus.value = ''
  chapterUploadTaskId.value = ''
}

function handleChapterUploadFileChange(file, fileList) {
  chapterUploadFileList.value = fileList.slice(-1)
}

function handleChapterUploadFileRemove(file, fileList) {
  chapterUploadFileList.value = fileList.slice()
}

function resetChapterUploadState() {
  chapterUploadCancelled = true
  chapterUploadFileList.value = []
  chapterUploadProgress.value = 0
  chapterUploadStatus.value = ''
  chapterUploadTaskId.value = ''
  chapterUploadPolling.value = false
  chapterUploadLoading.value = false
}

async function pollChapterUploadTask(taskId, targetChapterId) {
  if (!taskId) return
  chapterUploadPolling.value = true
  chapterUploadTaskId.value = taskId
  try {
    for (let i = 0; i < 40; i += 1) {
      if (chapterUploadCancelled) return
      try {
        const status = await getComicUploadTaskStatus(taskId)
        if (status?.progress != null) {
          chapterUploadProgress.value = Math.max(chapterUploadProgress.value, status.progress)
        }
        if (status?.status === 'COMPLETED' || status?.status === 'REORDERED') {
          chapterUploadProgress.value = 100
          chapterUploadStatus.value = '处理完成'
          ElMessage.success('章节图片上传并处理完成')
          chapterUploadDialogVisible.value = false
          fetchChapterList()
          if (pageDrawerVisible.value && pageContext.value?.id === targetChapterId) {
            fetchPageList()
          }
          return
        }
        if (status?.status === 'FAILED') {
          const errMsg = status?.error || '上传处理失败'
          chapterUploadStatus.value = errMsg
          ElMessage.error(errMsg)
          return
        }
        chapterUploadStatus.value = status?.error || '后台处理中，请稍候...'
      } catch (err) {
        console.error('查询上传任务失败', err)
        chapterUploadStatus.value = err?.message || '查询任务失败'
      }
      await new Promise(resolve => setTimeout(resolve, 1500))
    }
    ElMessage.warning('处理时间较长，请稍后在章节页面查看最新结果')
  } finally {
    chapterUploadPolling.value = false
  }
}

async function submitChapterUpload() {
  if (!chapterContext.value?.id) return
  const targetChapterId = chapterUploadForm.chapterId || chapterList.value[0]?.id
  if (!targetChapterId) {
    ElMessage.warning('请选择章节')
    return
  }
  const fileItem = chapterUploadFileList.value[0]
  if (!fileItem?.raw) {
    ElMessage.warning('请上传压缩包文件')
    return
  }
  chapterUploadLoading.value = true
  chapterUploadProgress.value = 0
  chapterUploadStatus.value = ''
  chapterUploadCancelled = false
  try {
    const res = await uploadComicChapterArchive({
      comicId: chapterContext.value.id,
      chapterId: targetChapterId,
      file: fileItem.raw,
      overwrite: chapterUploadForm.overwrite,
      onProgress: (p) => {
        chapterUploadProgress.value = p
      },
    })
    const taskId = res?.data?.taskId
    chapterUploadStatus.value = '上传完成，后台处理中...'
    if (taskId) {
      await pollChapterUploadTask(taskId, targetChapterId)
    } else {
      chapterUploadProgress.value = 100
      chapterUploadStatus.value = '处理完成'
      ElMessage.success('章节图片上传完成')
      chapterUploadDialogVisible.value = false
      fetchChapterList()
      if (pageDrawerVisible.value && pageContext.value?.id === targetChapterId) {
        fetchPageList()
      }
    }
  } catch (e) {
    console.error('章节上传失败', e)
    chapterUploadStatus.value = e?.message || '上传失败'
    ElMessage.error(e?.message || '上传失败')
  } finally {
    chapterUploadLoading.value = false
    chapterUploadPolling.value = false
  }
}

function destroyChapterSortable() {
  if (chapterSortable) {
    chapterSortable.destroy()
    chapterSortable = null
  }
}

async function initChapterSortable() {
  await nextTick()
  if (!chapterDrawerVisible.value) {
    destroyChapterSortable()
    return
  }
  const table = chapterTableRef.value?.$el
  const tbody = table?.querySelector('.el-table__body tbody')
  if (!tbody) {
    destroyChapterSortable()
    return
  }
  destroyChapterSortable()
  chapterSortable = Sortable.create(tbody, {
    handle: '.episode-drag-handle',
    animation: 150,
    onEnd: (evt) => {
      handleChapterDragEnd(evt).catch(err => console.error('章节排序失败', err))
    },
  })
}

async function handleChapterDragEnd(evt) {
  if (!chapterContext.value?.id) return
  if (chapterOrdering.value) return
  const { oldIndex, newIndex } = evt
  if (oldIndex === newIndex || oldIndex == null || newIndex == null) return
  const updated = chapterList.value.slice()
  const [moved] = updated.splice(oldIndex, 1)
  if (!moved) return
  updated.splice(newIndex, 0, moved)
  const normalized = updated.map((item, idx) => ({ ...item, chapterNo: idx + 1 }))
  chapterList.value = normalized
  const orderedIds = normalized.map(item => item.id)
  try {
    chapterOrdering.value = true
    chapterSortable?.option('disabled', true)
    await reorderComicChapters(chapterContext.value.id, orderedIds)
    ElMessage.success('章节顺序已更新')
    fetchChapterList()
  } catch (e) {
    console.error('章节重排失败', e)
    ElMessage.error(e?.message || '章节排序失败')
    fetchChapterList()
  } finally {
    chapterOrdering.value = false
    chapterSortable?.option('disabled', false)
  }
}

watch(() => chapterDrawerVisible.value, (visible) => {
  if (!visible) {
    destroyChapterSortable()
  } else {
    nextTick(() => initChapterSortable())
  }
})

watch(() => comicForm.coverUrl, (val) => {
  if (coverBlob.value) return
  coverPreview.value = val ? toAbsoluteUrl(val) : ''
})

watch(() => dialogVisible.value, (visible) => {
  if (!visible) {
    comicDialogSnapshot.value = ''
  }
})

watch(() => chapterList.value.length, () => {
  if (chapterDrawerVisible.value) {
    nextTick(() => initChapterSortable())
  }
})

const pageDrawerVisible = ref(false)
const pageContext = ref(null)
const pageList = ref([])
const pageLoading = ref(false)
const pageTableRef = ref(null)
const pageDialogVisible = ref(false)
const pageDialogMode = ref('create')
const pageOrdering = ref(false)
const pageForm = reactive({
  id: null,
  imageUrl: '',
  pageNo: null,
  width: null,
  height: null,
  sizeBytes: null,
})
let pageSortable = null

function openPageDrawer(row) {
  pageContext.value = row
  pageDrawerVisible.value = true
  fetchPageList()
}

async function fetchPageList() {
  if (!chapterContext.value?.id || !pageContext.value?.id) return
  pageLoading.value = true
  try {
    const { items } = await getChapterPages(chapterContext.value.id, pageContext.value.id)
    pageList.value = items.map(item => ({
      ...item,
      id: item.id,
      previewUrl: item.previewUrl || toAbsoluteUrl(item.imageUrl),
      fileName: extractFileName(item.imageUrl),
    }))
    await nextTick()
    initPageSortable()
  } catch (e) {
    console.error('获取页面列表失败', e)
    ElMessage.error(e?.message || '获取页面失败')
  } finally {
    pageLoading.value = false
  }
}

function onPageDrawerClosed() {
  pageContext.value = null
  pageList.value = []
  destroyPageSortable()
}

function openPageDialog(mode, row) {
  if (!pageContext.value?.id) return
  pageDialogMode.value = mode
  if (mode === 'edit' && row) {
    Object.assign(pageForm, {
      id: row.id,
      imageUrl: row.imageUrl,
      pageNo: row.pageNo ?? null,
      width: row.width ?? null,
      height: row.height ?? null,
      sizeBytes: row.sizeBytes ?? null,
    })
  } else {
    Object.assign(pageForm, {
      id: null,
      imageUrl: '',
      pageNo: pageList.value.length + 1,
      width: null,
      height: null,
      sizeBytes: null,
    })
  }
  pageDialogVisible.value = true
}

async function savePage() {
  if (!chapterContext.value?.id || !pageContext.value?.id) return
  if (!pageForm.imageUrl) {
    ElMessage.warning('请填写图片地址')
    return
  }
  const payload = {
    imageUrl: pageForm.imageUrl,
    width: pageForm.width ?? null,
    height: pageForm.height ?? null,
    sizeBytes: pageForm.sizeBytes ?? null,
  }
  try {
    if (pageDialogMode.value === 'create') {
      await createChapterPage(chapterContext.value.id, pageContext.value.id, payload)
      ElMessage.success('图片添加成功')
    } else {
      const updatePayload = { ...payload }
      if (pageForm.pageNo != null && pageForm.pageNo !== '') {
        updatePayload.pageNo = Number(pageForm.pageNo)
      }
      await updateChapterPage(chapterContext.value.id, pageContext.value.id, pageForm.id, updatePayload)
      ElMessage.success('图片更新成功')
    }
    pageDialogVisible.value = false
    fetchPageList()
  } catch (e) {
    console.error('保存图片失败', e)
    ElMessage.error(e?.message || '保存图片失败')
  }
}

async function deletePage(row) {
  if (!chapterContext.value?.id || !pageContext.value?.id || !row?.id) return
  try {
    await ElMessageBox.confirm(`确定删除第${row.pageNo}页吗？`, '提示', { type: 'warning' })
    await deleteChapterPage(chapterContext.value.id, pageContext.value.id, row.id)
    ElMessage.success('图片删除成功')
    fetchPageList()
  } catch (e) {
    if (e !== 'cancel') {
      console.error('删除图片失败', e)
      ElMessage.error(e?.message || '删除图片失败')
    }
  }
}

function destroyPageSortable() {
  if (pageSortable) {
    pageSortable.destroy()
    pageSortable = null
  }
}

async function initPageSortable() {
  await nextTick()
  if (!pageDrawerVisible.value) {
    destroyPageSortable()
    return
  }
  const table = pageTableRef.value?.$el
  const tbody = table?.querySelector('.el-table__body tbody')
  if (!tbody) {
    destroyPageSortable()
    return
  }
  destroyPageSortable()
  pageSortable = Sortable.create(tbody, {
    handle: '.episode-drag-handle',
    animation: 150,
    onEnd: (evt) => {
      handlePageDragEnd(evt).catch(err => console.error('页面排序失败', err))
    },
  })
}

async function handlePageDragEnd(evt) {
  if (!chapterContext.value?.id || !pageContext.value?.id) return
  if (pageOrdering.value) return
  const { oldIndex, newIndex } = evt
  if (oldIndex === newIndex || oldIndex == null || newIndex == null) return
  const updated = pageList.value.slice()
  const [moved] = updated.splice(oldIndex, 1)
  if (!moved) return
  updated.splice(newIndex, 0, moved)
  const normalized = updated.map((item, idx) => ({ ...item, pageNo: idx + 1 }))
  pageList.value = normalized
  const orderedIds = normalized.map(item => item.id)
  const orderedNames = normalized.map(item => item.fileName || extractFileName(item.imageUrl))
  try {
    pageOrdering.value = true
    pageSortable?.option('disabled', true)
    await reorderChapterPages(chapterContext.value.id, pageContext.value.id, orderedIds, { syncStorage: true, orderedFileNames: orderedNames })
    ElMessage.success('页面顺序已更新')
    fetchPageList()
  } catch (e) {
    console.error('页面重排失败', e)
    ElMessage.error(e?.message || '页面排序失败')
    fetchPageList()
  } finally {
    pageOrdering.value = false
    pageSortable?.option('disabled', false)
  }
}

watch(() => pageDrawerVisible.value, (visible) => {
  if (!visible) {
    destroyPageSortable()
  } else {
    nextTick(() => initPageSortable())
  }
})

watch(() => pageList.value.length, () => {
  if (pageDrawerVisible.value) {
    nextTick(() => initPageSortable())
  }
})

function formatBytes(bytes) {
  const num = Number(bytes)
  if (!Number.isFinite(num) || num <= 0) return '-'
  const units = ['B', 'KB', 'MB', 'GB', 'TB']
  let value = num
  let unitIndex = 0
  while (value >= 1024 && unitIndex < units.length - 1) {
    value /= 1024
    unitIndex += 1
  }
  const digits = value >= 10 || unitIndex === 0 ? 0 : 1
  return `${value.toFixed(digits)} ${units[unitIndex]}`
}

function extractFileName(url) {
  if (!url) return ''
  const normalized = String(url).replace(/\\/g, '/').split('?')[0]
  const idx = normalized.lastIndexOf('/')
  return idx >= 0 ? normalized.slice(idx + 1) : normalized
}

function formatDateTime(val) {
  if (!val) return ''
  if (typeof val === 'string') return val.replace('T', ' ')
  try {
    const date = new Date(val)
    if (!Number.isFinite(date.getTime())) return String(val)
    const yyyy = date.getFullYear()
    const mm = String(date.getMonth() + 1).padStart(2, '0')
    const dd = String(date.getDate()).padStart(2, '0')
    const hh = String(date.getHours()).padStart(2, '0')
    const mi = String(date.getMinutes()).padStart(2, '0')
    const ss = String(date.getSeconds()).padStart(2, '0')
    return `${yyyy}-${mm}-${dd} ${hh}:${mi}:${ss}`
  } catch (e) {
    console.warn('formatDateTime failed', e)
    return String(val)
  }
}

onMounted(() => {
  fetchComics()
})

onBeforeUnmount(() => {
  destroyChapterSortable()
  destroyPageSortable()
  destroyCoverCropper()
  if (coverObjectUrl) {
    URL.revokeObjectURL(coverObjectUrl)
    coverObjectUrl = ''
  }
  chapterUploadCancelled = true
})
</script>

<style scoped>
@import '@/assets/styles/admin-action-btn.css';
.list-title{
  font-size: 20px;
  margin-bottom: 16px;
  font-weight: 600;
}
.toolbar {
  display: flex;
  gap: 10px;
  align-items: center;
  margin-bottom: 16px;
  flex-wrap: wrap;
}
.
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
.comic-manage .thumb-placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 100%;
  font-size: 12px;
  color: #909399;
  background: #f5f7fa;
}

.drawer-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;
}

.drawer-title-text {
  font-weight: 600;
  font-size: 16px;
}

.chapter-title {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.chapter-no {
  font-weight: 500;
}

.chapter-meta {
  margin-top: 4px;
  display: flex;
  gap: 12px;
  font-size: 12px;
  color: #909399;
}

.schedule-editor {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.schedule-row {
  display: grid;
  grid-template-columns: 100px 120px 80px minmax(120px, 1fr) auto;
  gap: 10px;
  align-items: center;
}

.schedule-hint {
  font-size: 12px;
  color: #909399;
}

.page-preview {
  width: 80px;
  height: 110px;
  border-radius: 6px;
  background: #f5f7fa;
  object-fit: cover;
  overflow: hidden;
}

.page-preview.placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  color: #909399;
  font-size: 12px;
}

.page-info {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.page-size {
  font-size: 12px;
  color: #909399;
}

.upload-icon {
  font-size: 46px;
  color: #409eff;
  margin-bottom: 12px;
}

.tag-selector {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.selected-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.selected-tags.empty {
  color: #909399;
}

.tag-dialog-body {
  min-height: 120px;
}

.tag-checkbox-group {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 12px;
}

.tag-dialog-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.tag-dialog-footer .hint {
  font-size: 12px;
  color: #909399;
}

.tag-dialog-footer .actions {
  display: flex;
  gap: 8px;
}

.pg {
  margin-top: 8px;
}

.upload-status-text {
  margin-top: 6px;
  font-size: 12px;
  color: #606266;
}

.cover-upload {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.cover-box {
  width: 220px;
  height: 312px;
  border: 1px dashed #dcdfe6;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #fafafa;
  cursor: pointer;
  overflow: hidden;
}

.cover-preview {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.cover-placeholder {
  font-size: 32px;
  color: #c0c4cc;
}

.cover-actions {
  display: flex;
  gap: 12px;
  align-items: center;
}

.cover-hint {
  font-size: 12px;
  color: #909399;
}

.hidden-file {
  position: absolute;
  width: 0;
  height: 0;
  opacity: 0;
  pointer-events: none;
}

.cover-dialog-toolbar {
  margin-bottom: 12px;
}

.cover-cropper-wrap {
  width: 100%;
  min-height: 360px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f5f7fa;
  border-radius: 8px;
  overflow: hidden;
}

.cover-cropper-img {
  max-width: 100%;
  max-height: 520px;
  display: block;
}

.cover-cropper-placeholder {
  min-height: 360px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #909399;
  background: #f5f7fa;
  border-radius: 8px;
}

/* 卡片模式（复用 VideoManage 风格） */
.comic-row {
  display: flex;
  gap: 18px;
  padding: 16px 10px;
  background: #fff;
  transition: box-shadow 0.2s ease, transform 0.2s ease;
}
.comic-row.is-hover {
  box-shadow: 0 10px 24px rgba(0,0,0,0.12);
  transform: translateY(-2px);
}

/* 封面 A5 竖向比例（180px 宽） */
.comic-thumb-wrap {
  flex: 0 0 180px;
  max-width: 180px;
}
.comic-thumb {
  width: 100%;
  height: calc(180px * 1.414);
  border-radius: 8px;
  object-fit: cover;
  background: #f5f7fa;
}

/* 封面上传 */
.comic-cover-uploader {
  width: 220px;
  height: 312px; /* A5 比例缩放 */
}
.cover-preview-box {
  width: 100%;
  height: 100%;
  position: relative;
}
.cover-preview-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  border-radius: 6px;
}
.cover-reupload-hint {
  position: absolute;
  bottom: 4px;
  right: 6px;
  font-size: 12px;
  color: #fff;
  text-shadow: 0 0 4px #000;
}
.cover-drag-placeholder {
  width: 100%;
  height: 100%;
  border: 1px dashed #c0c4cc;
  border-radius: 6px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #999;
  background: #fafafa;
}

.comic-manage .admin-action-bar {
  margin-top: 24px;
}
.comic-manage .admin-card-thumb-a5{

}

.chapter-form-hint {
  margin-left: 8px;
  font-size: 12px;
  color: #909399;
}

</style>
