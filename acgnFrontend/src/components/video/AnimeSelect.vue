<template>
  <div>
    <!-- 打开按钮 -->
    <el-button type="primary" @click="openDialog">
      {{ (props.displaySelectedTitle && selectedAnime) ? selectedAnime.title : props.buttonText }}
    </el-button>

    <!-- 弹窗 -->
    <el-dialog
        v-model="visible"
        width="880px"
        :show-close="false"
        :close-on-click-modal="true"
        @closed="resetSearch"
    >
      <!-- 头部 -->
      <template #header>
        <div class="dialog-header">
          <h3>关联番剧</h3>
          <el-button type="text" @click="visible = false">关闭</el-button>
        </div>
      </template>

      <!-- 搜索栏 -->
      <div class="search-bar">
        <el-input
            v-model="keyword"
            placeholder="搜索番剧标题"
            clearable
            prefix-icon="el-icon-search"
            @keyup.enter="handleSearch"
        />
        <el-button style="margin-left: 8px" type="primary" @click="handleSearch">搜索</el-button>
      </div>

      <!-- 卡片展示区 -->
      <div class="anime-grid" v-loading="loading">
        <div
            v-for="anime in animeList"
            :key="anime.id"
            class="anime-card"
            @click="selectAnime(anime)"
        >
          <AnimeCard
              :cover="anime.cover"
              :title="anime.title"
              :date="anime.releaseDate"
              :region="anime.region"
              :desc="anime.summary"
          />
        </div>
        <div v-if="!loading && animeList.length === 0" class="empty">
          暂无匹配番剧
        </div>
      </div>

      <!-- 分页 -->
      <div class="pagination" v-if="total > pageSize">
        <el-pagination
            layout="prev, pager, next, jumper"
            background
            :total="total"
            :current-page="currentPage"
            :page-size="pageSize"
            @current-change="handlePageChange"
        />
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref } from "vue"
import { ElMessage } from "element-plus"
import { getAnimeList } from "@/api/animeApi.js"
import AnimeCard from "@/components/anime/AnimeCard.vue"

const emit = defineEmits(["selected"])
const props = defineProps({
  buttonText: {
    type: String,
    default: "选择关联番剧",
  },
  displaySelectedTitle: {
    type: Boolean,
    default: true,
  },
})
const visible = ref(false)
const keyword = ref("")
const animeList = ref([])
const selectedAnime = ref(null)
const loading = ref(false)

// 分页数据
const currentPage = ref(1)
const pageSize = ref(8)
const total = ref(0)

// 打开弹窗
function openDialog() {
  visible.value = true
  currentPage.value = 1
  fetchAnimeList()
}

defineExpose({
  openDialog,
})

// 搜索
function handleSearch() {
  currentPage.value = 1
  fetchAnimeList()
}

// 翻页
function handlePageChange(page) {
  currentPage.value = page
  fetchAnimeList()
}

// 关闭时重置
function resetSearch() {
  keyword.value = ""
  animeList.value = []
  total.value = 0
  currentPage.value = 1
}

// 获取番剧数据
async function fetchAnimeList() {
  loading.value = true
  try {
    const { items, total: totalCount } = await getAnimeList({
      page: currentPage.value,
      pageSize: pageSize.value,
      keyword: keyword.value || undefined,
    })
    animeList.value = (items || []).map(a => ({
      id: a.id,
      title: a.title,
      cover: a.cover,
      releaseDate: a.releaseDate,
      region: a.region,
      summary: a.summary,
    }))
    total.value = totalCount || animeList.value.length
  } catch (err) {
    console.error("加载番剧列表失败", err)
    ElMessage.error("加载番剧失败")
  } finally {
    loading.value = false
  }
}

// 选择番剧
function selectAnime(anime) {
  selectedAnime.value = anime
  emit("selected", anime)
  visible.value = false
}
</script>

<style scoped>
.dialog-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 8px;
}

.search-bar {
  display: flex;
  align-items: center;
  margin: 10px 0 20px;
}

.anime-grid {
  padding: 10px;
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  min-height: 320px;
  max-height: 520px;
  overflow-y: auto;
}

.anime-card {
  cursor: pointer;
}

.anime-card:hover {
  transform: translateY(-2px);
  transition: 0.2s;
}

.empty {
  text-align: center;
  color: #999;
  padding: 40px 0;
}

.pagination {
  display: flex;
  justify-content: center;
  margin-top: 16px;
}
</style>
