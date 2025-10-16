<!-- src/views/AnimeList.vue -->
<template>
  <div class="anime-page">
    <div class="center-container">
      <div class="module-box">
        <!-- 所有番剧模块 -->
        <section class="content-section">
          <div class="section-header">
            <h3 class="page-title">所有番剧</h3>
          </div>
          <!-- 筛选区 -->
          <div class="filter-section" ref="filterRef">
            <!-- 第一层：搜索框 -->
            <div class="search-row">
              <input
                  type="text"
                  v-model="keyword"
                  class="search-input"
                  placeholder="请输入关键词搜索..."
              />
            </div>

            <!-- 第二层：筛选与排序 -->
            <div class="filter-row">
              <!-- 标签选择 -->
              <div class="tag-selector">
                <div class="selected-tags">
                  <button type="button" class="add-tag-btn" @click.stop="toggleTagMenu">标签 ▾</button>
                  <span class="tag" v-for="tag in selectedTags" :key="tag">
          {{ tag }}
          <span class="remove-tag" @click="removeTag(tag)">×</span>
        </span>
                </div>
              </div>

              <!-- 类型选择 -->
              <div class="type-selector">
                <div class="selected-types">
                  <button type="button" class="add-type-btn" @click.stop="toggleTypeMenu">类型 ▾</button>
                  <span class="tag" v-for="type in selectedTypes" :key="type">
          {{ type }}
          <span class="remove-tag" @click="removeType(type)">×</span>
        </span>
                </div>
              </div>

              <!-- 排序 -->
              <div class="sort-buttons">
                <span>排序：</span>
                <button
                    v-for="field in sortFields"
                    :key="field.value"
                    type="button"
                    :class="{ active: sortBy === field.value }"
                    @click="sortBy = field.value"
                >{{ field.label }}</button>
                <button type="button" :class="{ active: sortOrder === 'asc' }"  @click="sortOrder = 'asc'">升序</button>
                <button type="button" :class="{ active: sortOrder === 'desc' }" @click="sortOrder = 'desc'">降序</button>
                <button type="button" class="reset-btn" @click="resetFilters">重置</button>
              </div>
            </div>

            <!-- 展开区域根节点加 .stop，避免同次点击被外层监听关闭 -->
            <div v-if="showTagMenu || showTypeMenu" class="expand-panel" @click.stop>
              <!-- 标签选择 -->
              <div v-if="showTagMenu" class="expand-section">
                <h4>选择标签</h4>
                <div class="options">
                  <button
                      v-for="tag in tags"
                      :key="tag"
                      type="button"
                      :class="{ active: tempSelectedTags.includes(tag) }"
                      @click="toggleTempTag(tag)"
                  >{{ tag }}</button>
                </div>
                <div class="actions">
                  <button class="confirm-btn" type="button" @click="confirmTags">确认</button>
                  <button class="cancel-btn"  type="button" @click="cancelTags">取消</button>
                </div>
              </div>

              <!-- 类型选择 -->
              <div v-if="showTypeMenu" class="expand-section">
                <h4>选择类型</h4>
                <div class="options">
                  <button
                      v-for="type in types"
                      :key="type"
                      type="button"
                      :class="{ active: tempSelectedTypes.includes(type) }"
                      @click="toggleTempType(type)"
                  >{{ type }}</button>
                </div>
                <div class="actions">
                  <button class="confirm-btn" type="button" @click="confirmTypes">确认</button>
                  <button class="cancel-btn"  type="button" @click="cancelTypes">取消</button>
                </div>
              </div>
            </div>
          </div>


          <!-- 卡片区 -->
          <div class="anime-list">
            <AnimeCard
                v-for="anime in filteredAllAnime"
                :key="anime.id"
                :cover="anime.cover"
                :title="anime.title"
                :date="anime.date"
                :region="anime.region"
                :desc="anime.desc"
                :tag="anime.tag"
                :score="anime.score"
                @click="goDetail(anime.id)"
            />
          </div>

        </section>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import AnimeCard from '@/components/anime/AnimeCard.vue'
import { allAnimeData /*, getAnimeList */ } from '@/js/animeApi.js'

const router = useRouter()

// 列表数据
const rawList = ref(Array.isArray(allAnimeData) ? allAnimeData : [])
const normalizedList = computed(() =>
    (rawList.value || []).map((it, idx) => ({
      ...it,
      _dateValue: Number.isFinite(it._dateValue) ? it._dateValue : (Date.parse(it.date || '') || 0),
      type: it.type ?? ['TV', 'OVA', '剧场版', '短篇'][idx % 4],
      tags: Array.isArray(it.tags) ? it.tags : (it.tag ? [it.tag] : []),
      hot: it.hot ?? 0,
      views: it.views ?? 0,
    }))
)

// 状态
const keyword = ref("")
const sortFields = [
  { label: "默认排序", value: "default" },
  { label: "热度", value: "hot" },
  { label: "播放量", value: "views" },
  { label: "首播时间", value: "date" }
]
const sortBy = ref("default")
const sortOrder = ref("desc")

const tags = ["冒险", "校园", "奇幻", "恋爱", "战斗", "治愈", "热血", "搞笑", "日常", "科幻"]
const types = ["TV", "OVA", "剧场版", "短篇"]

const selectedTags = ref([])
const tempSelectedTags = ref([])
const selectedTypes = ref([])
const tempSelectedTypes = ref([])

const showTagMenu = ref(false)
const showTypeMenu = ref(false)

// 用于“点外部关闭”的容器 ref
const filterRef = ref(null)

// 开关
const toggleTagMenu = () => {
  showTagMenu.value = !showTagMenu.value
  if (showTagMenu.value) {
    showTypeMenu.value = false
    tempSelectedTags.value = [...selectedTags.value]
  }
}
const toggleTypeMenu = () => {
  showTypeMenu.value = !showTypeMenu.value
  if (showTypeMenu.value) {
    showTagMenu.value = false
    tempSelectedTypes.value = [...selectedTypes.value]
  }
}

// 标签操作
const toggleTempTag = (tag) => {
  tempSelectedTags.value = tempSelectedTags.value.includes(tag)
      ? tempSelectedTags.value.filter(t => t !== tag)
      : [...tempSelectedTags.value, tag]
}
const confirmTags = () => { selectedTags.value = [...tempSelectedTags.value]; showTagMenu.value = false }
const cancelTags  = () => { tempSelectedTags.value = []; showTagMenu.value = false }
const removeTag   = (tag) => { selectedTags.value = selectedTags.value.filter(t => t !== tag) }

// 类型操作
const toggleTempType = (type) => {
  tempSelectedTypes.value = tempSelectedTypes.value.includes(type)
      ? tempSelectedTypes.value.filter(t => t !== type)
      : [...tempSelectedTypes.value, type]
}
const confirmTypes = () => { selectedTypes.value = [...tempSelectedTypes.value]; showTypeMenu.value = false }
const cancelTypes  = () => { tempSelectedTypes.value = []; showTypeMenu.value = false }
const removeType   = (type) => { selectedTypes.value = selectedTypes.value.filter(t => t !== type) }

// 点外部关闭（基于 contains，更稳定）
const handleClickOutside = (e) => {
  const el = filterRef.value
  if (!el) return
  if (!el.contains(e.target)) {
    showTagMenu.value = false
    showTypeMenu.value = false
  }
}
onMounted(() => document.addEventListener('click', handleClickOutside))
onBeforeUnmount(() => document.removeEventListener('click', handleClickOutside))

// 列表
const filteredAllAnime = computed(() => {
  let result = [...normalizedList.value]

  if (keyword.value.trim()) {
    const kw = keyword.value.trim()
    result = result.filter(item =>
        (item.title && item.title.includes(kw)) ||
        (item.originalTitle && item.originalTitle.includes(kw)) ||
        (item.desc && item.desc.includes(kw))
    )
  }

  if (selectedTags.value.length > 0) {
    result = result.filter(item =>
        (Array.isArray(item.tags) && item.tags.some(t => selectedTags.value.includes(t))) ||
        (item.tag && selectedTags.value.includes(item.tag))
    )
  }

  if (selectedTypes.value.length > 0) {
    result = result.filter(item => selectedTypes.value.includes(item.type))
  }

  result.sort((a, b) => {
    let va = 0, vb = 0
    switch (sortBy.value) {
      case 'hot':   va = a.hot;        vb = b.hot;        break
      case 'views': va = a.views;      vb = b.views;      break
      case 'date':  va = a._dateValue; vb = b._dateValue; break
      default:      va = a.hot;        vb = b.hot;        break
    }
    return sortOrder.value === 'asc' ? va - vb : vb - va
  })

  return result
})

// 路由跳转
const goDetail = (id) => router.push(`/anime/${id}`)

// 重置
const resetFilters = () => {
  keyword.value = ""
  sortBy.value = "default"
  sortOrder.value = "desc"
  selectedTags.value = []
  selectedTypes.value = []
  showTagMenu.value = false
  showTypeMenu.value = false
}
</script>

<style scoped>
*{
  margin: 0;
  padding: 0;
}

h2{
  margin: 5px 0;
  color: #333;
}

.anime-page {
  max-width: 100%;
  margin: 0 auto;
  padding: 0 20px;
}

/* 公共模块样式 */
.module-box {
  margin-top: 10px;
  background: #fff;
  padding: 10px;
  border-radius: 8px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.content-section {
  margin-bottom: 20px;
}
.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}
.page-title {
  font-size: 22px;
  font-weight: bold;
}
.more-btn {
  background: #fff;
  color: #333;
  border: 1px solid #ccc;
  border-radius: 999px;
  padding: 6px 16px;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.2s ease;
}
.more-btn:hover {
  background: #f0f0f0;
  border-color: #999;
  transform: scale(1.05);
}

/* 筛选区整体 */
.filter-section {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-bottom: 10px;
}

/* 第一层：搜索框 */
.search-row {
  display: flex;
}
.search-input {
  flex: 1;
  padding: 6px 10px;
  border: 1px solid #ccc;
  border-radius: 4px;
  max-width: 260px;
  min-width: 160px;
}

/* 第二层：筛选行 */
.filter-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 15px;
}

/* 排序按钮 */
.sort-buttons {
  display: flex;
  align-items: center;
  gap: 8px;
}
.sort-buttons span {
  font-size: 14px;
  margin-right: 6px;
}
.sort-buttons button {
  padding: 4px 10px;
  border: 1px solid #ccc;
  border-radius: 6px;
  background: #fff;
  cursor: pointer;
  transition: transform 0.3s ease;
}
.sort-buttons button:hover {
  transform: scale(1.05);
  background: #f0f0f0;
}
.sort-buttons button.active {
  background: #ffcc00;
  border-color: #ffcc00;
}

/* 标签 / 类型选择器 */
.tag-selector,
.type-selector {
  flex: 1;
}
.selected-tags,
.selected-types {
  display: flex;
  align-items: center;
  gap: 8px;
}
.add-tag-btn,
.add-type-btn {
  padding: 4px 10px;
  border: 1px solid #333;
  border-radius: 6px;
  background: #fff;
  cursor: pointer;
  transition: transform 0.3s ease;
}
.add-tag-btn:hover,
.add-type-btn:hover {
  transform: scale(1.05);
  background: #f0f0f0;
}

.tag {
  display: inline-flex;
  align-items: center;
  padding: 4px 8px;
  border: 1px solid #333;
  border-radius: 6px;
  background: #fff;
  font-size: 13px;
}
.remove-tag {
  margin-left: 4px;
  cursor: pointer;
}

/* 展开区域 */
.expand-panel {
  margin: 15px 0;
  padding: 15px;
  background: #f5f5f5;
  border-radius: 6px;
}
.expand-section {
  margin-bottom: 15px;
}
.expand-section h4 {
  font-size: 14px;
  margin-bottom: 8px;
}
.options {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 10px;
}
.options button {
  padding: 4px 10px;
  border: 1px solid #ccc;
  border-radius: 6px;
  background: #fff;
  cursor: pointer;
  transition: transform 0.3s ease;
}
.options button:hover{
  transform: scale(1.05);
  background: #f0f0f0;
}
.options button.active {
  background: #ffcc00;
  border-color: #ffcc00;
}

.actions {
  display: flex;
  gap: 10px;
}

/* 确认/取消按钮 */
.confirm-btn,
.cancel-btn,
.reset-btn {
  padding: 4px 12px;
  border: 1px solid #999;
  border-radius: 6px;
  background: #fff;
  cursor: pointer;
  transition: all 0.2s ease;
}
.confirm-btn:hover {
  background: #ffcc00;
  border-color: #ffcc00;
}
.cancel-btn:hover,
.reset-btn:hover {
  background: #f0f0f0;
}

/* 卡片区 */
.anime-list {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 15px;
}
@media (max-width: 1200px) {
  .anime-list { grid-template-columns: repeat(3, 1fr); }
}
@media (max-width: 820px) {
  .anime-list { grid-template-columns: repeat(2, 1fr); }
}
</style>
