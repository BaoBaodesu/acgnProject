<template>
  <div class="flex flex-col h-full">
    <DirectionControls v-model:modelValue="direction" />
    <div class="flex-1 bg-black">
      <PageList
          :pages="pages"
          :direction="direction"
          :initialPage="currentPage"
          @pageChanged="onPageChanged"
      />
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import DirectionControls from '@/components/comic/DirectionControls.vue'
import PageList from '@/components/comic/PageList.vue'

const props = defineProps({
  comicId: { type: Number, required: true },
  chapterId: { type: Number, required: true }
})

const direction = ref('RTL')
const currentPage = ref(1)
const pages = ref([
  { pageNo: 1, imageUrl: new URL('@/assets/images/Ave Mujica123.png', import.meta.url).href },
  { pageNo: 2, imageUrl: new URL('@/assets/images/Ave Mujica123.png', import.meta.url).href },
  { pageNo: 3, imageUrl: new URL('@/assets/images/Ave Mujica123.png', import.meta.url).href },
  { pageNo: 4, imageUrl: new URL('@/assets/images/Ave Mujica123.png', import.meta.url).href }
])


function onPageChanged(pageNo) {
  currentPage.value = pageNo
  console.log(`当前漫画 ${props.comicId} 章节 ${props.chapterId}，阅读到第 ${pageNo} 页`)
  // TODO：调用 Pinia store 或接口保存进度
}

onMounted(() => {
  console.log(`加载漫画 ${props.comicId} 的章节 ${props.chapterId}`)
  // TODO：可从 store 或接口读取用户之前阅读方向及页码
})
</script>

<style scoped>
/* Tailwind 已处理布局，背景黑色增强阅读体验 */
</style>
