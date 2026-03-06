<script setup>
import { ref, reactive, computed, onMounted, watch } from 'vue'
import {
  getRankingList, getSnapshotHistory, getSnapshotDetail,
  addOverride, updateOverride, deleteOverride,
  getOverrideList, triggerRecalc
} from '@/api/admin/rankingAdminApi'
import { ElMessage, ElMessageBox } from 'element-plus'
import { BASE_URL } from '@/api/request.js'
import { formatHotScoreInt } from '@/utils/hotScore'

const contentType = ref('anime')
const rankType = ref('weekly')
const page = ref(1)
const PAGE_SIZE = 50

const rankingList = ref([])
const overrideList = ref([])
const historyVersions = ref([])
const historyDetail = ref([])

const detailDialogVisible = ref(false)
const detailRow = ref(null)
const overrideDialogVisible = ref(false)
const historyDialogVisible = ref(false)
const isEditOverride = ref(false)
const selectedVersion = ref(null)

const overrideForm = reactive({
  id: null, contentType: 'anime', rankType: 'weekly',
  contentId: '', overrideType: 'pin_top', targetPosition: null,
  reason: '', effectiveStart: '', effectiveEnd: ''
})

const contentTypeOptions = [
  { label: '番剧', value: 'anime' },
  { label: '漫画', value: 'comic' },
  { label: '轻小说', value: 'novel' },
  { label: '游戏', value: 'game' },
  { label: '音乐', value: 'music' }
]
const rankTypeOptions = [
  { label: '周榜', value: 'weekly' },
  { label: '日榜', value: 'daily' },
  { label: '总榜', value: 'all_time' }
]
const overrideTypeOptions = [
  { label: '置顶（榜首）', value: 'pin_top' },
  { label: '锁定到指定位置', value: 'pin_position' },
  { label: '屏蔽（从榜单隐藏）', value: 'block' },
  { label: '强制插入指定位置', value: 'insert' }
]

const needPosition = computed(() =>
  ['pin_position', 'insert'].includes(overrideForm.overrideType)
)

function tagType(type) {
  return { pin_top: 'warning', pin_position: 'primary', block: 'danger', insert: 'success' }[type] || 'info'
}
function tagLabel(type) {
  return { pin_top: '运营置顶', pin_position: '锁定位置', block: '已屏蔽', insert: '强制插入' }[type] || '算法'
}

function resolveCoverUrl(row) {
  const url = row?.coverUrl
  if (!url) return ''
  if (/^https?:\/\//i.test(url)) return url
  return `${BASE_URL}${url}`
}

function formatHotScore(value) {
  if (value == null || value === '') return '-'
  return formatHotScoreInt(value)
}

async function loadRanking() {
  try {
    const res = await getRankingList({
      contentType: contentType.value, rankType: rankType.value,
      page: page.value, size: PAGE_SIZE
    })
    rankingList.value = res.data || []
  } catch {
    ElMessage.error('榜单加载失败')
  }
}

async function loadOverrides() {
  try {
    const res = await getOverrideList({
      contentType: contentType.value, rankType: rankType.value
    })
    overrideList.value = res.data || []
  } catch {
    overrideList.value = []
  }
}

watch([contentType, rankType], () => {
  page.value = 1
  loadRanking()
  loadOverrides()
})
onMounted(() => {
  loadRanking()
  loadOverrides()
})

function openDetail(row) {
  detailRow.value = row
  detailDialogVisible.value = true
}
function parsedDetail(row) {
  if (!row?.scoreDetail) return {}
  try {
    return JSON.parse(row.scoreDetail)
  } catch {
    return {}
  }
}

function openAdd(presetOverrideType = 'pin_top', row = null) {
  isEditOverride.value = false
  Object.assign(overrideForm, {
    id: null,
    contentType: contentType.value, rankType: rankType.value,
    contentId: row?.contentId || '',
    overrideType: presetOverrideType,
    targetPosition: null, reason: '',
    effectiveStart: new Date().toISOString().slice(0, 19).replace('T', ' '),
    effectiveEnd: ''
  })
  overrideDialogVisible.value = true
}

function openEdit(row) {
  isEditOverride.value = true
  Object.assign(overrideForm, { ...row })
  overrideDialogVisible.value = true
}

async function submitOverride() {
  if (!overrideForm.contentId) return ElMessage.warning('请填写内容 ID')
  if (!overrideForm.effectiveStart) return ElMessage.warning('请填写生效开始时间')
  try {
    if (isEditOverride.value) {
      await updateOverride(overrideForm.id, overrideForm)
      ElMessage.success('干预规则已更新')
    } else {
      await addOverride(overrideForm)
      ElMessage.success('干预规则已添加')
    }
    overrideDialogVisible.value = false
    loadRanking()
    loadOverrides()
  } catch {
    ElMessage.error('操作失败')
  }
}

async function removeOverride(row) {
  await ElMessageBox.confirm(
    `确认删除该干预规则？内容ID：${row.contentId}，类型：${row.overrideType}`,
    '确认删除', { type: 'warning' }
  )
  await deleteOverride(row.id)
  ElMessage.success('已删除')
  loadOverrides()
  loadRanking()
}

async function handleRecalc() {
  await ElMessageBox.confirm(
    `确认手动触发 [${contentType.value} - ${rankType.value}] 重算？`, '确认', { type: 'info' }
  )
  try {
    await triggerRecalc({ contentType: contentType.value, rankType: rankType.value })
    ElMessage.success('重算任务已提交，稍后刷新查看结果')
    setTimeout(() => loadRanking(), 3000)
  } catch {
    ElMessage.error('重算失败')
  }
}

async function openHistory() {
  const res = await getSnapshotHistory({
    contentType: contentType.value, rankType: rankType.value, page: 1, size: 20
  })
  historyVersions.value = res.data || []
  selectedVersion.value = null
  historyDetail.value = []
  historyDialogVisible.value = true
}

async function viewVersion(ver) {
  selectedVersion.value = ver
  const res = await getSnapshotDetail({
    contentType: contentType.value, rankType: rankType.value, version: ver
  })
  historyDetail.value = res.data || []
}

function fmtVersion(ver) {
  return ver ? new Date(ver).toLocaleString('zh-CN') : '-'
}
</script>

<template>
  <div style="padding: 20px;">
    <el-row :gutter="12" style="margin-bottom:16px; align-items:center; flex-wrap:wrap;">
      <el-col :span="4">
        <el-select v-model="contentType" placeholder="内容类型">
          <el-option v-for="o in contentTypeOptions" :key="o.value" :label="o.label" :value="o.value"/>
        </el-select>
      </el-col>
      <el-col :span="4">
        <el-select v-model="rankType" placeholder="榜单类型">
          <el-option v-for="o in rankTypeOptions" :key="o.value" :label="o.label" :value="o.value"/>
        </el-select>
      </el-col>
      <el-col :span="2"><el-button @click="loadRanking">刷新</el-button></el-col>
      <el-col :span="3"><el-button type="primary" @click="openAdd()">新增干预规则</el-button></el-col>
      <el-col :span="3"><el-button type="warning" @click="handleRecalc">手动重算</el-button></el-col>
      <el-col :span="3"><el-button @click="openHistory">历史快照</el-button></el-col>
    </el-row>

    <el-table :data="rankingList" border stripe style="width:100%" row-key="contentId">
      <el-table-column label="名次" width="70" align="center">
        <template #default="{ $index }">
          <span :style="$index < 3 ? 'font-weight:bold;color:#f56c6c' : ''">{{ (page - 1) * PAGE_SIZE + $index + 1 }}</span>
        </template>
      </el-table-column>
      <el-table-column label="封面" width="70" align="center">
        <template #default="{ row }">
          <el-image
            v-if="row.coverUrl"
            :src="resolveCoverUrl(row)"
            style="width:44px;height:60px;object-fit:cover;border-radius:4px;"
            fit="cover"
          />
          <span v-else style="color:#ccc;">-</span>
        </template>
      </el-table-column>
      <el-table-column label="标题" min-width="160">
        <template #default="{ row }">{{ row.title || row.contentId }}</template>
      </el-table-column>
      <el-table-column label="热度分" width="110" align="right">
        <template #default="{ row }">{{ formatHotScore(row.hotScore) }}</template>
      </el-table-column>
      <el-table-column label="干预状态" width="120" align="center">
        <template #default="{ row }">
          <el-tag :type="row.manualPinned ? tagType(row.overrideType) : 'info'">{{ row.manualPinned ? tagLabel(row.overrideType) : '算法' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="240" align="center">
        <template #default="{ row }">
          <el-button size="small" @click="openDetail(row)">明细</el-button>
          <el-button size="small" type="warning" @click="openAdd('pin_top', row)">置顶</el-button>
          <el-button size="small" type="danger" @click="openAdd('block', row)">屏蔽</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div style="margin-top:32px;">
      <div style="font-size:15px;font-weight:bold;margin-bottom:10px;">当前生效的干预规则</div>
      <el-table :data="overrideList" border stripe size="small">
        <el-table-column label="内容ID" prop="contentId" width="180"/>
        <el-table-column label="干预类型" width="120" align="center">
          <template #default="{ row }"><el-tag :type="tagType(row.overrideType)">{{ tagLabel(row.overrideType) }}</el-tag></template>
        </el-table-column>
        <el-table-column label="目标位置" width="90" align="center"><template #default="{ row }">{{ row.targetPosition || '-' }}</template></el-table-column>
        <el-table-column label="备注" prop="reason" min-width="140"/>
        <el-table-column label="生效开始" prop="effectiveStart" width="160"/>
        <el-table-column label="生效结束" width="160"><template #default="{ row }">{{ row.effectiveEnd || '永久' }}</template></el-table-column>
        <el-table-column label="操作" width="140" align="center">
          <template #default="{ row }">
            <el-button size="small" @click="openEdit(row)">编辑</el-button>
            <el-button size="small" type="danger" @click="removeOverride(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="detailDialogVisible" title="热度分明细" width="480px">
      <template v-if="detailRow">
        <div style="margin-bottom:8px;"><strong>内容：</strong>{{ detailRow.title || detailRow.contentId }}</div>
        <div style="margin-bottom:12px;"><strong>热度分：</strong>{{ formatHotScore(detailRow.hotScore) }}</div>
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item v-for="(val, key) in parsedDetail(detailRow)" :key="key" :label="key">{{ val }}</el-descriptions-item>
        </el-descriptions>
      </template>
    </el-dialog>

    <el-dialog v-model="overrideDialogVisible" :title="isEditOverride ? '编辑干预规则' : '新增干预规则'" width="520px">
      <el-form :model="overrideForm" label-width="100px">
        <el-form-item label="内容类型"><el-select v-model="overrideForm.contentType"><el-option v-for="o in contentTypeOptions" :key="o.value" :label="o.label" :value="o.value"/></el-select></el-form-item>
        <el-form-item label="榜单类型"><el-select v-model="overrideForm.rankType"><el-option v-for="o in rankTypeOptions" :key="o.value" :label="o.label" :value="o.value"/></el-select></el-form-item>
        <el-form-item label="内容 ID"><el-input v-model="overrideForm.contentId" placeholder="内容主键 ID"/></el-form-item>
        <el-form-item label="干预类型"><el-select v-model="overrideForm.overrideType"><el-option v-for="o in overrideTypeOptions" :key="o.value" :label="o.label" :value="o.value"/></el-select></el-form-item>
        <el-form-item v-if="needPosition" label="目标名次"><el-input-number v-model="overrideForm.targetPosition" :min="1" :max="100"/></el-form-item>
        <el-form-item label="备注"><el-input v-model="overrideForm.reason" type="textarea" :rows="2" placeholder="例如：新番首播推广，运营要求置顶3天"/></el-form-item>
        <el-form-item label="生效开始"><el-date-picker v-model="overrideForm.effectiveStart" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" placeholder="生效开始时间"/></el-form-item>
        <el-form-item label="生效结束"><el-date-picker v-model="overrideForm.effectiveEnd" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" placeholder="留空则永久有效"/></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="overrideDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitOverride">确认</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="historyDialogVisible" title="历史快照版本" width="900px">
      <el-row :gutter="16">
        <el-col :span="8">
          <div style="font-weight:bold;margin-bottom:8px;">版本列表</div>
          <el-scrollbar height="480px">
            <div v-for="ver in historyVersions" :key="ver" style="padding:8px;cursor:pointer;border-bottom:1px solid #eee;" :style="selectedVersion === ver ? 'background:#ecf5ff' : ''" @click="viewVersion(ver)">
              {{ fmtVersion(ver) }}
            </div>
          </el-scrollbar>
        </el-col>
        <el-col :span="16">
          <div style="font-weight:bold;margin-bottom:8px;">快照明细{{ selectedVersion ? '（' + fmtVersion(selectedVersion) + '）' : '' }}</div>
          <el-table :data="historyDetail" height="480" border size="small">
            <el-table-column label="名次" prop="rankPosition" width="60" align="center"/>
            <el-table-column label="标题" min-width="120"><template #default="{ row }">{{ row.title || row.contentId }}</template></el-table-column>
            <el-table-column label="热度分" width="100" align="right"><template #default="{ row }">{{ formatHotScore(row.hotScore) }}</template></el-table-column>
            <el-table-column label="明细" width="70" align="center"><template #default="{ row }"><el-button size="small" text @click="openDetail(row)">查看</el-button></template></el-table-column>
          </el-table>
        </el-col>
      </el-row>
    </el-dialog>
  </div>
</template>
