<template>
  <div class="new-anime-manage" v-loading="isLoading">
    <header class="panel-header">
      <div>
        <h3>新番管理</h3>
        <p class="muted">配置季度标题并维护首页「本季新番」展示列表</p>
      </div>
      <div class="season-tabs" v-if="seasonTabs.length">
        <button
            v-for="tab in seasonTabs"
            :key="tab.id"
            type="button"
            :class="['season-tab', { active: tab.id === currentSeasonId }]"
            @click="handleSwitchSeason(tab.id)"
        >
          {{ tab.title }}
        </button>
      </div>
    </header>

    <section class="card-panel">
      <div class="panel-title">季度基础信息</div>
      <el-form label-width="88px" class="season-form" :model="form">
        <el-form-item label="年份">
          <el-input-number
              v-model="form.year"
              :min="2000"
              :max="2100"
              controls-position="right"
          />
        </el-form-item>
        <el-form-item label="季节">
          <el-select v-model="form.season">
            <el-option
                v-for="option in seasonOptions"
                :key="option.value"
                :label="option.label"
                :value="option.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="标题">
          <el-input v-model="form.title" placeholder="例如：2025 冬季新番" />
        </el-form-item>
        <el-form-item label="简介">
          <el-input v-model="form.description" type="textarea" :rows="2" placeholder="可选说明" />
        </el-form-item>
        <el-form-item>
          <div class="form-actions">
            <el-button @click="resetSeason">重置</el-button>
            <el-button type="primary" plain @click="createNewSeason">新建季度</el-button>
            <el-button type="primary" @click="saveSeason">保存季度信息</el-button>
          </div>
        </el-form-item>
      </el-form>
    </section>

    <section class="card-panel">
      <div class="panel-title with-actions">
        <div>
          当前季度：<strong>{{ form.title || buildSeasonTitle(form.year, form.season) }}</strong>
          <span class="muted">（{{ editingList.length }} 部番剧）</span>
          <span v-if="currentSeasonId === activeSeasonId" class="muted active-flag">「已上架」</span>
          <div v-if="seasonTabs.length > 1" class="season-switch-row">
            <el-button size="small" :disabled="!hasPrevSeason" @click="switchPrevSeason">上一季度</el-button>
            <el-button size="small" :disabled="!hasNextSeason" @click="switchNextSeason">下一季度</el-button>
          </div>
        </div>
        <div class="action-row">
          <AnimeSelectDialog
              button-text="添加到新番列表"
              :display-selected-title="false"
              :multi-select="true"
              :existing-ids="editingList.map(e => e.contentId)"
              @selected="handleAnimeSelectedBatch"
          />
          <el-button
              :disabled="!editingList.length"
              @click="resetSeason"
          >恢复已保存</el-button>
          <el-button
              type="danger"
              plain
              :disabled="!editingList.length"
              @click="handleClearAll"
          >清空列表</el-button>
          <el-button
              type="success"
              plain
              :disabled="!editingList.length || !currentSeasonId || currentSeasonId === activeSeasonId"
              :loading="isPublishing"
              @click="setActiveSeason"
          >
            {{ currentSeasonId === activeSeasonId ? "当前已上架" : "上架本季新番" }}
          </el-button>
          <el-button
              type="danger"
              plain
              :disabled="!currentSeasonId"
              @click="handleDeleteSeason"
          >删除季度</el-button>
          <el-button
              type="primary"
              :loading="isSaving"
              @click="saveSeason"
          >保存季度配置</el-button>
        </div>
      </div>

      <div v-if="!editingList.length" class="empty-wrapper">
        <el-empty description="当前季度暂无番剧，点击上方按钮添加" />
      </div>

      <div v-else class="anime-card-grid">
        <div
            v-for="item in editingList"
            :key="item.contentId"
            class="anime-card"
        >
          <div class="anime-card-top">
            <el-image :src="item.cover" fit="cover" class="anime-cover">
              <template #error>
                <div class="cover-placeholder">暂无封面</div>
              </template>
            </el-image>
            <div class="anime-info">
              <div class="title-row">
                <span class="anime-title" :title="item.title">{{ item.title }}</span>
                <el-tag size="small" :class="['type-tag', item.tagClass]">{{ item.tagLabel }}</el-tag>
              </div>
              <div class="meta-row">
                <span class="meta-text" v-if="item.weekdayLabel || item.timeOfDay">
                  {{ item.weekdayLabel || '放送时间待定' }}
                  <template v-if="item.timeOfDay"> {{ item.timeOfDay }}</template>
                </span>
                <span class="meta-text" v-else>放送时间待定</span>
                <span class="meta-text episode-text" v-if="item.latestEpisode != null || item.totalEpisodes">
                  ｜ {{ episodeDisplayText(item) }}
                </span>
              </div>
            </div>
          </div>
          <div class="anime-card-bottom">
            <el-radio-group
                size="small"
                v-model="item.type"
                @change="(val) => handleTypeChange(item, val)"
            >
              <el-radio-button label="new">新作</el-radio-button>
              <el-radio-button label="continue">续作</el-radio-button>
            </el-radio-group>
            <el-select
                v-model="item.broadcastStatus"
                placeholder="放送状态"
                size="small"
                class="status-select"
            >
              <el-option label="即将开播" value="upcoming" />
              <el-option label="连载中" value="airing" />
              <el-option label="已完结" value="completed" />
            </el-select>
            <el-button type="danger" text @click="handleRemove(item)">移除</el-button>
          </div>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from "vue"
import { ElMessage, ElMessageBox } from "element-plus"
import AnimeSelectDialog from "@/components/video/AnimeSelect.vue"
import {
  getAdminSeasonAnimeConfig,
  saveAdminSeasonAnimeConfig,
  setAdminActiveSeasonAnimeConfig,
  deleteAdminSeasonAnimeConfig,
  toAbsoluteUrl,
} from "@/api/animeApi.js"

const DEFAULT_SEASON_OPTIONS = [
  { value: "winter", label: "冬季" },
  { value: "spring", label: "春季" },
  { value: "summer", label: "夏季" },
  { value: "autumn", label: "秋季" },
]

const isLoading = ref(false)
const isSaving = ref(false)
const seasons = ref([])
const seasonOptions = ref([...DEFAULT_SEASON_OPTIONS])
const currentSeasonId = ref("")
const activeSeasonId = ref("")
const isPublishing = ref(false)
const editingList = ref([])
const form = reactive({
  year: new Date().getFullYear(),
  season: "winter",
  title: "",
  description: "",
})

const WEEKDAY_LABELS = ["周一", "周二", "周三", "周四", "周五", "周六", "周日"]

const seasonLabelMap = computed(() => {
  const map = new Map()
  seasonOptions.value.forEach((option) => map.set(option.value, option.label))
  return map
})

const buildSeasonTitle = (year, season) => {
  const label = seasonLabelMap.value.get(season) || "季"
  return `${year || new Date().getFullYear()}年${label}新番`
}

const seasonTabs = computed(() => seasons.value.map((season) => ({
  id: season.id,
  title: season.title || buildSeasonTitle(season.year, season.season),
})))

const hasPrevSeason = computed(() => {
  const list = seasonTabs.value
  if (!list.length) return false
  const index = list.findIndex((tab) => tab.id === currentSeasonId.value)
  return index > 0
})

const hasNextSeason = computed(() => {
  const list = seasonTabs.value
  if (!list.length) return false
  const index = list.findIndex((tab) => tab.id === currentSeasonId.value)
  return index >= 0 && index < list.length - 1
})

const normalizeType = (type) => (type === "continue" ? "continue" : "new")

const normalizeBroadcastStatus = (value) => {
  if (!value) return ""
  const lower = String(value).trim().toLowerCase()
  if (["upcoming", "airing", "completed"].includes(lower)) {
    return lower
  }
  return ""
}

const getTagByType = (type) => (type === "continue"
    ? { label: "续作", className: "tag-continue" }
    : { label: "新作", className: "tag-new" })

function mapSeasonItems(list = []) {
  return list.map((item) => {
    const type = normalizeType(item.type)
    const tag = getTagByType(type)
    const weekday = item.weekday
    const timeOfDay = item.timeOfDay
    return {
      contentId: item.contentId || item.id,
      title: item.title || "未命名番剧",
      cover: toAbsoluteUrl(item.cover || item.coverUrl || ""),
      type,
      tagLabel: item.tag || tag.label,
      tagClass: item.tagClass || tag.className,
      broadcastStatus: normalizeBroadcastStatus(item.broadcastStatus),
      latestEpisode: item.latestEpisode ?? null,
      totalEpisodes: item.totalEpisodes ?? null,
      weekday,
      timeOfDay,
      weekdayLabel: typeof weekday === "number" && weekday >= 0 && weekday < WEEKDAY_LABELS.length
          ? WEEKDAY_LABELS[weekday]
          : "",
    }
  })
}

function episodeDisplayText(item) {
  const latest = item.latestEpisode
  const total = item.totalEpisodes
  if (latest != null && total != null) return `更新至第 ${latest} 话 / 共 ${total} 话`
  if (latest != null) return `更新至第 ${latest} 话`
  if (total != null) return `全 ${total} 话`
  return ""
}

function applySeasonMeta(meta, list = []) {
  if (meta) {
    form.year = meta.year || new Date().getFullYear()
    form.season = meta.season || "winter"
    form.title = meta.title || buildSeasonTitle(form.year, form.season)
    form.description = meta.description || ""
    currentSeasonId.value = meta.id || `${form.year}-${form.season}`
    editingList.value = mapSeasonItems(list)
  } else {
    form.year = new Date().getFullYear()
    form.season = "winter"
    form.title = ""
    form.description = ""
    currentSeasonId.value = `${form.year}-${form.season}`
    editingList.value = []
  }
}

function applyResponse(data) {
  seasons.value = data?.seasons || []
  if (Array.isArray(data?.seasonPresets) && data.seasonPresets.length) {
    seasonOptions.value = data.seasonPresets.map((item) => ({ value: item.value, label: item.label }))
  }

  const seasonList = seasons.value || []
  const currentId = data?.currentSeasonId || data?.currentSeason?.id
  const currentSeasonView = seasonList.find((season) => season.id === currentId) || seasonList[0] || null

  const meta = data?.currentSeason || currentSeasonView || null
  const list = currentSeasonView?.list || []

  applySeasonMeta(meta, list)
  activeSeasonId.value = data?.activeSeasonId || ""
}

async function loadConfig() {
  isLoading.value = true
  try {
    const data = await getAdminSeasonAnimeConfig()
    applyResponse(data)
  } catch (error) {
    console.error("加载新番配置失败", error)
    ElMessage.error(error?.message || "加载新番配置失败")
  } finally {
    isLoading.value = false
  }
}

function handleSwitchSeason(seasonId) {
  const target = seasons.value.find((season) => season.id === seasonId)
  if (!target) return
  currentSeasonId.value = seasonId
  applySeasonMeta(target, target.list || [])
}

function handleAnimeSelectedBatch(list) {
  const arr = Array.isArray(list) ? list : (list ? [list] : [])
  const tag = getTagByType("new")
  let added = 0
  for (const anime of arr) {
    if (!anime?.id) continue
    const exists = editingList.value.some((item) => item.contentId === anime.id)
    if (exists) continue
    editingList.value = [
      ...editingList.value,
      {
        contentId: anime.id,
        title: anime.title,
        cover: toAbsoluteUrl(anime.cover),
        type: "new",
        tagLabel: tag.label,
        tagClass: tag.className,
        broadcastStatus: "upcoming",
        latestEpisode: null,
        totalEpisodes: null,
        weekday: undefined,
        timeOfDay: "",
        weekdayLabel: "",
      },
    ]
    added++
  }
  if (added > 0) ElMessage.success(`已添加 ${added} 部番剧`)
}

function handleTypeChange(item, type) {
  const normalized = normalizeType(type)
  item.type = normalized
  const tag = getTagByType(normalized)
  item.tagLabel = tag.label
  item.tagClass = tag.className
}

function handleRemove(item) {
  ElMessageBox.confirm(`确定要将「${item.title}」从当前列表移除吗？`, "移除确认", {
    type: "warning",
    confirmButtonText: "移除",
    cancelButtonText: "取消",
  }).then(() => {
    editingList.value = editingList.value.filter((entry) => entry.contentId !== item.contentId)
    ElMessage.success("已移除番剧")
  }).catch(() => {})
}

function handleClearAll() {
  ElMessageBox.confirm("确定清空本季度的所有番剧吗？", "清空确认", {
    type: "warning",
    confirmButtonText: "清空",
    cancelButtonText: "取消",
  }).then(() => {
    editingList.value = []
    ElMessage.success("已清空列表")
  }).catch(() => {})
}

function resetSeason() {
  const target = seasons.value.find((season) => season.id === currentSeasonId.value)
  applySeasonMeta(target, target?.list || [])
}

function createNewSeason() {
  form.title = buildSeasonTitle(form.year, form.season)
  form.description = ""
  currentSeasonId.value = `${form.year}-${form.season}`
  editingList.value = []
}

function switchPrevSeason() {
  const list = seasonTabs.value
  if (!list.length) return
  const index = list.findIndex((tab) => tab.id === currentSeasonId.value)
  if (index <= 0) return
  handleSwitchSeason(list[index - 1].id)
}

function switchNextSeason() {
  const list = seasonTabs.value
  if (!list.length) return
  const index = list.findIndex((tab) => tab.id === currentSeasonId.value)
  if (index < 0 || index >= list.length - 1) return
  handleSwitchSeason(list[index + 1].id)
}

async function saveSeason() {
  const payload = {
    seasonId: currentSeasonId.value,
    year: form.year,
    season: form.season,
    title: form.title || buildSeasonTitle(form.year, form.season),
    description: form.description,
    list: editingList.value.map((item) => ({
      contentId: item.contentId,
      type: item.type,
      broadcastStatus: normalizeBroadcastStatus(item.broadcastStatus) || undefined,
      latestEpisode: item.latestEpisode || undefined,
    })),
  }
  isSaving.value = true
  try {
    const data = await saveAdminSeasonAnimeConfig(payload)
    applyResponse(data)
    ElMessage.success("保存成功")
  } catch (error) {
    console.error("保存新番配置失败", error)
    ElMessage.error(error?.message || "保存失败")
  } finally {
    isSaving.value = false
  }
}

async function setActiveSeason() {
  if (!currentSeasonId.value || currentSeasonId.value === activeSeasonId.value) return
  try {
    await ElMessageBox.confirm("确定将当前季度上架为「本季新番」吗？", "上架确认", {
      type: "warning",
      confirmButtonText: "上架",
      cancelButtonText: "取消",
    })
  } catch {
    return
  }
  isPublishing.value = true
  try {
    const data = await setAdminActiveSeasonAnimeConfig(currentSeasonId.value)
    applyResponse(data)
    ElMessage.success("已上架当前季度新番")
  } catch (error) {
    console.error("上架本季新番失败", error)
    ElMessage.error(error?.message || "上架失败")
  } finally {
    isPublishing.value = false
  }
}

async function handleDeleteSeason() {
  if (!currentSeasonId.value) return
  try {
    await ElMessageBox.confirm("确定删除当前季度配置吗？此操作不会删除番剧本身。", "删除季度确认", {
      type: "warning",
      confirmButtonText: "删除",
      cancelButtonText: "取消",
    })
  } catch {
    return
  }
  isLoading.value = true
  try {
    const data = await deleteAdminSeasonAnimeConfig(currentSeasonId.value)
    applyResponse(data)
    ElMessage.success("已删除季度配置")
  } catch (error) {
    console.error("删除季度配置失败", error)
    ElMessage.error(error?.message || "删除失败")
  } finally {
    isLoading.value = false
  }
}

onMounted(loadConfig)
</script>

<style scoped>
.new-anime-manage {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.panel-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}

.panel-header h3 {
  margin: 0;
  font-size: 20px;
  font-weight: 600;
  color: #303133;
}

.muted {
  color: #8c8c8c;
  font-size: 13px;
}

.season-tabs {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.season-tab {
  border: 1px solid #dcdfe6;
  border-radius: 20px;
  padding: 4px 14px;
  background: #fff;
  cursor: pointer;
  color: #606266;
}

.season-tab.active {
  background: #409eff;
  color: #fff;
  border-color: #409eff;
}

.card-panel {
  background: #fff;
  border-radius: 12px;
  padding: 20px;
  box-shadow: 0 2px 8px rgba(15, 23, 42, 0.08);
}

.panel-title {
  font-weight: 600;
  margin-bottom: 16px;
}

.panel-title.with-actions {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  gap: 12px;
  align-items: center;
}

.season-form {
  max-width: 640px;
}

.form-actions {
  display: flex;
  gap: 10px;
}

.action-row {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  align-items: center;
}

.season-switch-row {
  margin-top: 8px;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.anime-card-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: 16px;
  margin-top: 16px;
}

.status-select{
  max-width: 100px;
}

.anime-card {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 12px;
  border: 1px solid #ebeef5;
  border-radius: 12px;
  background: #fafafa;
}

.anime-card-top {
  display: flex;
  gap: 12px;
}

.anime-card-bottom {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 8px;
}

.anime-cover {
  width: 120px;
  aspect-ratio: 16 / 9;
  border-radius: 8px;
  overflow: hidden;
  background: #f2f2f2;
}

.cover-placeholder {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #999;
  font-size: 13px;
}

.anime-info {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.title-row {
  display: flex;
  justify-content: space-between;
  gap: 8px;
  align-items: center;
}

.anime-title {
  font-weight: 600;
  color: #1f2d3d;
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.type-tag {
  border: none;
}

.tag-new {
  background: #ecf5ff;
  color: #409eff;
}

.tag-continue {
  background: #fef0f0;
  color: #f56c6c;
}

.episode-display {
  font-size: 12px;
  color: #606266;
}
.episode-text {
  white-space: nowrap;
}

.empty-wrapper {
  padding: 40px 0;
}

@media (max-width: 768px) {
  .panel-title.with-actions {
    flex-direction: column;
    align-items: flex-start;
  }

  .action-row {
    width: 100%;
  }
}
</style>
