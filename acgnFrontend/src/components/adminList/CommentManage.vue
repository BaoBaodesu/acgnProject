<template>
  <div class="comment-manage">
    <h3 class="page-title">评论管理</h3>

    <el-tabs v-model="activeTab">
      <el-tab-pane label="评论列表" name="comments">
        <div class="toolbar">
          <el-input
            v-model="commentFilters.keyword"
            placeholder="搜索评论内容"
            clearable
            class="toolbar-input"
            @keyup.enter="loadComments"
          />
          <el-select v-model="commentFilters.status" placeholder="状态" clearable class="toolbar-select">
            <el-option label="正常" :value="0" />
            <el-option label="隐藏" :value="1" />
            <el-option label="删除" :value="2" />
          </el-select>
          <el-select v-model="commentFilters.targetType" placeholder="目标类型" clearable class="toolbar-select">
            <el-option v-for="item in targetTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
          <el-select v-model="commentFilters.pinned" placeholder="置顶" clearable class="toolbar-select">
            <el-option label="已置顶" :value="1" />
            <el-option label="未置顶" :value="0" />
          </el-select>
          <el-button type="primary" @click="searchComments">查询</el-button>
          <el-button @click="resetCommentFilters">重置</el-button>
        </div>

        <el-table :data="commentRows" border v-loading="commentLoading">
          <el-table-column prop="id" label="评论ID" width="180" />
          <el-table-column prop="username" label="用户" width="140" />
          <el-table-column prop="targetLabel" label="目标" min-width="180" />
          <el-table-column prop="content" label="内容" min-width="260" show-overflow-tooltip />
          <el-table-column prop="reportCount" label="举报数" width="90" />
          <el-table-column prop="replyCount" label="回复数" width="90" />
          <el-table-column label="状态" width="90">
            <template #default="{ row }">
              <el-tag :type="commentStatusType(row.status)">{{ commentStatusLabel(row.status) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="置顶" width="90">
            <template #default="{ row }">{{ row.pinned ? '是' : '否' }}</template>
          </el-table-column>
          <el-table-column prop="createTime" label="创建时间" width="160" />
          <el-table-column label="操作" width="340" fixed="right">
            <template #default="{ row }">
              <el-button size="small" @click="openCommentDetail(row)">详情</el-button>
              <el-button
                v-if="row.status !== 2"
                size="small"
                type="warning"
                @click="changeCommentStatus(row, row.status === 1 ? 0 : 1)"
              >
                {{ row.status === 1 ? '恢复' : '隐藏' }}
              </el-button>
              <el-button v-if="row.status !== 2" size="small" type="danger" @click="changeCommentStatus(row, 2)">
                删除
              </el-button>
              <el-button v-if="row.status !== 2" size="small" type="success" plain @click="togglePin(row)">
                {{ row.pinned ? '取消置顶' : '置顶' }}
              </el-button>
            </template>
          </el-table-column>
        </el-table>

        <div class="pagination-wrap">
          <el-pagination
            v-model:current-page="commentPagination.page"
            v-model:page-size="commentPagination.size"
            :page-sizes="[10, 20, 50]"
            layout="total, prev, pager, next, sizes"
            :total="commentPagination.total"
            @current-change="loadComments"
            @size-change="loadComments"
          />
        </div>
      </el-tab-pane>

      <el-tab-pane label="举报审核" name="reports">
        <div class="toolbar">
          <el-select v-model="reportFilters.status" placeholder="处理状态" clearable class="toolbar-select">
            <el-option label="待处理" :value="0" />
            <el-option label="已通过" :value="1" />
            <el-option label="已驳回" :value="2" />
          </el-select>
          <el-select v-model="reportFilters.targetType" placeholder="目标类型" clearable class="toolbar-select">
            <el-option v-for="item in targetTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
          <el-input
            v-model="reportFilters.keyword"
            placeholder="搜索评论内容"
            clearable
            class="toolbar-input"
            @keyup.enter="loadReports"
          />
          <el-button type="primary" @click="searchReports">查询</el-button>
          <el-button @click="resetReportFilters">重置</el-button>
        </div>

        <el-table :data="reportRows" border v-loading="reportLoading">
          <el-table-column prop="id" label="举报ID" width="120" />
          <el-table-column prop="reporterName" label="举报人" width="120" />
          <el-table-column prop="commentUsername" label="评论作者" width="120" />
          <el-table-column prop="targetLabel" label="目标" min-width="180" />
          <el-table-column prop="commentContent" label="评论内容" min-width="220" show-overflow-tooltip />
          <el-table-column prop="reason" label="举报原因" min-width="180" show-overflow-tooltip />
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="reportStatusType(row.status)">{{ reportStatusLabel(row.status) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="createTime" label="举报时间" width="160" />
          <el-table-column label="操作" width="320" fixed="right">
            <template #default="{ row }">
              <el-button size="small" @click="openReportDetail(row)">详情</el-button>
              <el-button size="small" type="success" :disabled="row.status !== 0" @click="processReport(row, 'NONE')">
                通过
              </el-button>
              <el-button size="small" type="warning" :disabled="row.status !== 0" @click="processReport(row, 'HIDE')">
                通过并隐藏
              </el-button>
              <el-button size="small" type="danger" :disabled="row.status !== 0" @click="processReport(row, 'DELETE')">
                通过并删除
              </el-button>
              <el-button size="small" :disabled="row.status !== 0" @click="rejectReportRow(row)">驳回</el-button>
            </template>
          </el-table-column>
        </el-table>

        <div class="pagination-wrap">
          <el-pagination
            v-model:current-page="reportPagination.page"
            v-model:page-size="reportPagination.size"
            :page-sizes="[10, 20, 50]"
            layout="total, prev, pager, next, sizes"
            :total="reportPagination.total"
            @current-change="loadReports"
            @size-change="loadReports"
          />
        </div>
      </el-tab-pane>
    </el-tabs>

    <el-drawer v-model="detailVisible" size="720px" :title="activeTab === 'comments' ? '评论详情' : '举报详情'">
      <div v-if="detailVisible" class="detail-panel">
        <template v-if="activeTab === 'comments'">
          <div v-if="commentDetail?.comment" class="detail-card">
            <div class="detail-title">{{ commentDetail.comment.username }} | {{ commentDetail.comment.targetLabel }}</div>
            <div class="detail-meta">
              状态：{{ commentStatusLabel(commentDetail.comment.status) }} | 创建时间：{{ commentDetail.comment.createTime }}
            </div>
            <div class="detail-content">{{ commentDetail.comment.content }}</div>
          </div>
          <div class="detail-card">
            <div class="detail-title">相关举报</div>
            <div v-if="!(commentDetail?.reports || []).length" class="detail-empty">暂无举报</div>
            <div v-for="item in commentDetail?.reports || []" :key="item.id" class="report-item">
              <div>{{ item.reporterName }} | {{ reportStatusLabel(item.status) }}</div>
              <div class="detail-meta">{{ item.createTime }}</div>
              <div>{{ item.reason || '-' }}</div>
            </div>
          </div>
        </template>
        <template v-else>
          <div v-if="reportDetail?.report" class="detail-card">
            <div class="detail-title">举报信息</div>
            <div class="detail-meta">
              举报人：{{ reportDetail.report.reporterName }} | 状态：{{ reportStatusLabel(reportDetail.report.status) }}
            </div>
            <div>{{ reportDetail.report.reason || '-' }}</div>
            <div class="detail-meta">处理备注：{{ reportDetail.report.processRemark || '-' }}</div>
          </div>
          <div v-if="reportDetail?.comment" class="detail-card">
            <div class="detail-title">评论信息</div>
            <div class="detail-meta">{{ reportDetail.comment.username }} | {{ reportDetail.comment.targetLabel }}</div>
            <div class="detail-content">{{ reportDetail.comment.content }}</div>
          </div>
        </template>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  fetchAdminCommentDetail,
  fetchAdminComments,
  fetchAdminReportDetail,
  fetchAdminReportPage,
  rejectAdminReport,
  resolveAdminReport,
  updateAdminCommentPin,
  updateAdminCommentStatus,
} from '@/api/admin/commentAdminApi'

const activeTab = ref('comments')
const detailVisible = ref(false)
const commentDetail = ref(null)
const reportDetail = ref(null)

const targetTypeOptions = [
  { label: '视频分集', value: 1 },
  { label: '番剧', value: 2 },
  { label: '漫画', value: 3 },
  { label: '漫画章节', value: 4 },
  { label: '小说', value: 5 },
  { label: '小说章节', value: 6 },
  { label: '游戏', value: 7 },
  { label: '游戏资讯', value: 8 },
]

const commentLoading = ref(false)
const commentRows = ref([])
const commentFilters = reactive({ keyword: '', status: null, targetType: null, pinned: null })
const commentPagination = reactive({ page: 1, size: 10, total: 0 })

const reportLoading = ref(false)
const reportRows = ref([])
const reportFilters = reactive({ keyword: '', status: 0, targetType: null })
const reportPagination = reactive({ page: 1, size: 10, total: 0 })

function commentStatusLabel(status) {
  return ({ 0: '正常', 1: '隐藏', 2: '删除' }[status] || '-')
}

function commentStatusType(status) {
  return ({ 0: 'success', 1: 'warning', 2: 'danger' }[status] || 'info')
}

function reportStatusLabel(status) {
  return ({ 0: '待处理', 1: '已通过', 2: '已驳回' }[status] || '-')
}

function reportStatusType(status) {
  return ({ 0: 'warning', 1: 'success', 2: 'info' }[status] || 'info')
}

async function loadComments() {
  commentLoading.value = true
  try {
    const data = await fetchAdminComments({
      page: commentPagination.page,
      size: commentPagination.size,
      keyword: commentFilters.keyword || undefined,
      status: commentFilters.status,
      targetType: commentFilters.targetType,
      pinned: commentFilters.pinned,
    })
    commentRows.value = data?.records || []
    commentPagination.total = Number(data?.total || 0)
  } catch (error) {
    ElMessage.error(error?.message || '加载评论失败')
  } finally {
    commentLoading.value = false
  }
}

async function loadReports() {
  reportLoading.value = true
  try {
    const data = await fetchAdminReportPage({
      page: reportPagination.page,
      size: reportPagination.size,
      keyword: reportFilters.keyword || undefined,
      status: reportFilters.status,
      targetType: reportFilters.targetType,
    })
    reportRows.value = data?.records || []
    reportPagination.total = Number(data?.total || 0)
  } catch (error) {
    ElMessage.error(error?.message || '加载举报失败')
  } finally {
    reportLoading.value = false
  }
}

function searchComments() {
  commentPagination.page = 1
  loadComments()
}

function resetCommentFilters() {
  commentFilters.keyword = ''
  commentFilters.status = null
  commentFilters.targetType = null
  commentFilters.pinned = null
  commentPagination.page = 1
  loadComments()
}

function searchReports() {
  reportPagination.page = 1
  loadReports()
}

function resetReportFilters() {
  reportFilters.keyword = ''
  reportFilters.status = 0
  reportFilters.targetType = null
  reportPagination.page = 1
  loadReports()
}

async function changeCommentStatus(row, status) {
  try {
    const tip =
      status === 2
        ? '确认永久删除该评论及其全部子回复吗？此操作不可恢复。'
        : `确认将该评论设为${commentStatusLabel(status)}吗？`
    await ElMessageBox.confirm(tip, '提示', { type: 'warning' })
    await updateAdminCommentStatus(row.id, status)
    ElMessage.success('评论状态已更新')
    await Promise.all([loadComments(), loadReports()])
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error?.message || '更新评论状态失败')
    }
  }
}

async function togglePin(row) {
  try {
    await updateAdminCommentPin(row.id, !row.pinned)
    ElMessage.success('置顶状态已更新')
    await loadComments()
  } catch (error) {
    ElMessage.error(error?.message || '更新置顶状态失败')
  }
}

async function openCommentDetail(row) {
  activeTab.value = 'comments'
  commentDetail.value = await fetchAdminCommentDetail(row.id)
  detailVisible.value = true
}

async function openReportDetail(row) {
  activeTab.value = 'reports'
  reportDetail.value = await fetchAdminReportDetail(row.id)
  detailVisible.value = true
}

async function processReport(row, action) {
  try {
    const { value } = await ElMessageBox.prompt('可选填写处理备注', '处理举报', {
      confirmButtonText: '提交',
      cancelButtonText: '取消',
      inputPlaceholder: '处理备注',
      inputValue: '',
      inputValidator: () => true,
    })
    await resolveAdminReport(row.id, { action, remark: value || '' })
    ElMessage.success('举报已处理')
    await Promise.all([loadReports(), loadComments()])
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error?.message || '处理举报失败')
    }
  }
}

async function rejectReportRow(row) {
  try {
    const { value } = await ElMessageBox.prompt('请输入驳回备注', '驳回举报', {
      confirmButtonText: '提交',
      cancelButtonText: '取消',
      inputPlaceholder: '驳回备注',
    })
    await rejectAdminReport(row.id, { remark: value || '' })
    ElMessage.success('举报已驳回')
    await loadReports()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error?.message || '驳回举报失败')
    }
  }
}

onMounted(() => {
  loadComments()
  loadReports()
})
</script>

<style scoped>
.comment-manage {
  padding: 16px 12px;
}

.page-title {
  font-size: 20px;
  font-weight: 600;
  margin-bottom: 12px;
}

.toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 16px;
}

.toolbar-input {
  width: 240px;
}

.toolbar-select {
  width: 160px;
}

.pagination-wrap {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}

.detail-panel {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.detail-card {
  border: 1px solid #ebeef5;
  border-radius: 8px;
  padding: 16px;
}

.detail-title {
  font-size: 16px;
  font-weight: 600;
  margin-bottom: 8px;
}

.detail-meta {
  color: #909399;
  font-size: 13px;
  margin-bottom: 8px;
}

.detail-content {
  white-space: pre-wrap;
  line-height: 1.6;
}

.detail-empty {
  color: #909399;
}

.report-item {
  padding: 10px 0;
  border-top: 1px solid #f2f6fc;
}

.report-item:first-of-type {
  border-top: 0;
  padding-top: 0;
}
</style>
