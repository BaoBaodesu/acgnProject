<template>
  <div class="new-anime-manage">
    <div class="header-row">
      <h3 class="list-title">新番管理</h3>
      <el-button type="primary" :loading="isLoading" @click="loadConfig">刷新数据</el-button>
    </div>

    <el-card class="config-card">
      <el-form label-width="80px" class="config-form">
        <el-form-item label="季度标题">
          <el-input v-model="form.title" placeholder="例如：2024 年春季新番" />
        </el-form-item>
        <el-form-item label="季节">
          <el-select v-model="form.seasonKey" placeholder="选择季节">
            <el-option v-for="option in seasonOptions" :key="option.value" :label="option.label" :value="option.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="简介">
          <el-input
              v-model="form.description"
              type="textarea"
              :rows="2"
              placeholder="可选的季度描述"
          />
        </el-form-item>
      </el-form>

      <div class="toolbar">
        <AnimeSelectDialog button-text="添加番剧" @selected="handleAnimeSelected" />
        <el-button @click="handleClearAll" :disabled="!animeItems.length">一键清空</el-button>
        <el-button type="primary" :loading="saving" @click="saveConfig">保存配置</el-button>
      </div>
    </el-card>

    <div class="list-wrapper" v-loading="isLoading">
      <el-empty v-if="!animeItems.length && !isLoading" description="新番列表为空，请先添加" />
      <div v-else class="anime-grid">
        <article v-for="item in animeItems" :key="item.animeId" class="anime-card">
          <div class="cover-wrap">
            <img :src="item.cover || placeholderCover" :alt="item.title" />
            <span class="type-tag" :class="item.tagClass">{{ item.tag }}</span>
          </div>
          <div class="card-body">
            <div class="title-row">
              <p class="anime-title" :title="item.title">{{ item.title }}</p>
              <el-tag size="small" :type="item.type === 'continue' ? 'warning' : 'success'">
                {{ typeTextMap[item.type] || '新作' }}
              </el-tag>
            </div>
            <div class="switch-row">
              <span>作品类型</span>
              <el-switch
                  v-model="item.type"
                  class="type-switch"
                  active-value="continue"
                  inactive-value="new"
                  active-text="续作"
                  inactive-text="新作"
                  @change="() => handleTypeChange(item)"
              />
            </div>
            <div class="card-actions">
              <el-button type="danger" link @click="() => confirmRemove(item)">移除</el-button>
            </div>
          </div>
        </article>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from "vue"
import { ElMessage, ElMessageBox } from "element-plus"
import AnimeSelectDialog from "@/components/video/AnimeSelect.vue"
import { getAdminSeasonAnimeConfig, saveSeasonAnimeConfig } from "@/api/animeApi.js"

const placeholderCover = "/covers/demo.jpg"
const seasonId = ref("")
const isLoading = ref(false)
const saving = ref(false)
const animeItems = ref([])

const form = reactive({
  title: "",
  seasonKey: "spring",
  description: "",
})

const seasonOptions = [
  { value: "winter", label: "冬季" },
  { value: "spring", label: "春季" },
  { value: "summer", label: "夏季" },
  { value: "autumn", label: "秋季" },
]

const typeTagMap = {
  new: { label: "新作", className: "tag-new" },
  continue: { label: "续作", className: "tag-continue" },
}

const typeTextMap = {
  new: "新作",
  continue: "续作",
}

loadConfig()

async function loadConfig() {
  isLoading.value = true
  try {
    const config = await getAdminSeasonAnimeConfig()
    const seasons = Array.isArray(config?.seasons) ? config.seasons : []
    const activeSeason = seasons.find(season => season.id === config?.activeSeasonId) || seasons[0] || null
    seasonId.value = activeSeason?.id || config?.activeSeasonId || `season-${Date.now()}`
    form.title = activeSeason?.title || config?.title || "本季新番"
    form.description = activeSeason?.description || ""
    form.seasonKey = resolveSeasonKey(activeSeason?.seasonKey)
    animeItems.value = (activeSeason?.list || []).map(normalizeItem).filter(Boolean)
  } catch (error) {
    console.error("加载新番配置失败", error)
    ElMessage.error(error?.message || "加载新番配置失败")
  } finally {
    isLoading.value = false
  }
}

function resolveSeasonKey(key) {
  if (seasonOptions.some(option => option.value === key)) {
    return key
  }
  const month = new Date().getMonth()
  const guessIndex = Math.min(seasonOptions.length - 1, Math.floor(month / 3))
  return seasonOptions[guessIndex]?.value || "spring"
}

function normalizeItem(item) {
  if (!item) return null
  const normalizedType = typeTagMap[item.type] ? item.type : "new"
  const meta = typeTagMap[normalizedType]
  return {
    id: item.id || item.animeId,
    animeId: item.animeId || item.id,
    title: item.title || "未命名番剧",
    cover: item.cover || item.coverUrl || placeholderCover,
    type: normalizedType,
    tag: item.tag || meta.label,
    tagClass: item.tagClass || meta.className,
    desc: item.desc || "",
  }
}

function handleAnimeSelected(anime) {
  if (!anime) return
  if (animeItems.value.some(item => item.animeId === anime.id)) {
    ElMessage.warning("该番剧已在新番列表中")
    return
  }
  const meta = typeTagMap.new
  animeItems.value.push({
    id: anime.id,
    animeId: anime.id,
    title: anime.title,
    cover: anime.cover,
    type: "new",
    tag: meta.label,
    tagClass: meta.className,
    desc: anime.summary || "",
  })
}

function handleTypeChange(item) {
  if (!item) return
  const typeKey = item.type === "continue" ? "continue" : "new"
  const meta = typeTagMap[typeKey]
  item.type = typeKey
  item.tag = meta.label
  item.tagClass = meta.className
}

async function confirmRemove(item) {
  try {
    await ElMessageBox.confirm(`确认将【${item.title}】移出新番列表吗？`, "提示", {
      type: "warning",
      confirmButtonText: "确认",
      cancelButtonText: "取消",
    })
    animeItems.value = animeItems.value.filter(entry => entry.animeId !== item.animeId)
  } catch (error) {
    if (error && error !== "cancel" && error !== "close") {
      console.warn(error)
    }
  }
}

async function handleClearAll() {
  if (!animeItems.value.length) return
  try {
    await ElMessageBox.confirm("确认清空当前新番列表吗？", "提示", {
      type: "warning",
      confirmButtonText: "清空",
      cancelButtonText: "取消",
    })
    animeItems.value = []
  } catch (error) {
    if (error && error !== "cancel" && error !== "close") {
      console.warn(error)
    }
  }
}

async function saveConfig() {
  if (!form.title.trim()) {
    ElMessage.warning("请填写季度标题")
    return
  }
  saving.value = true
  try {
    const payload = {
      title: form.title.trim(),
      activeSeasonId: seasonId.value,
      seasons: [
        {
          id: seasonId.value,
          title: form.title.trim(),
          description: form.description,
          seasonKey: form.seasonKey,
          list: animeItems.value.map(item => ({
            id: item.animeId,
            animeId: item.animeId,
            title: item.title,
            cover: item.cover,
            type: item.type,
            tag: item.tag,
            tagClass: item.tagClass,
            desc: item.desc,
          })),
        },
      ],
    }
    await saveSeasonAnimeConfig(payload)
    ElMessage.success("保存成功")
  } catch (error) {
    console.error("保存新番配置失败", error)
    ElMessage.error(error?.message || "保存失败")
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
.new-anime-manage {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.header-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.config-card {
  border-radius: 12px;
}

.config-form {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(240px, 1fr));
  gap: 12px 24px;
}

.toolbar {
  margin-top: 16px;
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}

.list-wrapper {
  min-height: 200px;
}

.anime-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 16px;
}

.anime-card {
  border: 1px solid #ebeef5;
  border-radius: 12px;
  overflow: hidden;
  background: #fff;
  display: flex;
  flex-direction: column;
}

.cover-wrap {
  position: relative;
  width: 100%;
  padding-top: 56%;
  overflow: hidden;
}

.cover-wrap img {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.type-tag {
  position: absolute;
  top: 12px;
  left: 12px;
  padding: 2px 10px;
  border-radius: 999px;
  font-size: 12px;
  color: #fff;
  background: rgba(16, 185, 129, 0.9);
}

.type-tag.tag-continue {
  background: rgba(245, 158, 11, 0.95);
}

.type-tag.tag-new {
  background: rgba(59, 130, 246, 0.95);
}

.card-body {
  padding: 12px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.title-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
}

.anime-title {
  font-weight: 600;
  font-size: 15px;
  flex: 1;
  margin: 0;
  color: #1f2937;
}

.switch-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 13px;
  color: #6b7280;
}

.card-actions {
  display: flex;
  justify-content: flex-end;
}

.type-switch {
  --el-switch-on-color: #f59e0b;
  --el-switch-off-color: #10b981;
}
</style>
