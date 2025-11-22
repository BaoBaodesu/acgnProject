<!-- src/components/novel/RecentUpdateNovel.vue -->
<template>
  <section class="mb-10">
    <!-- 标题 + 时间范围切换 -->
    <div class="flex items-center justify-between mb-4">
      <h2 class="text-lg font-semibold text-gray-900">最近更新小说</h2>

      <div v-if="showRangeToggle" class="flex items-center gap-1 text-xs">
        <button
            v-for="item in rangeOptions"
            :key="item.value"
            class="px-2.5 py-1 rounded-full border transition
                 hover:border-blue-400 hover:text-blue-600"
            :class="
            range === item.value
              ? 'bg-blue-50 text-blue-600 border-blue-400'
              : 'bg-gray-50 text-gray-700 border-gray-200'
          "
            @click="changeRange(item.value)"
        >
          {{ item.label }}
        </button>
      </div>
    </div>

    <!-- 按日期分组的更新列表 -->
    <div class="space-y-4">
      <div
          v-for="group in groupedList"
          :key="group.label"
          class="bg-white/80 rounded-xl border border-gray-100 shadow-sm overflow-hidden"
      >
        <!-- 分组标题：今天 / 昨天 / 更早 -->
        <div class="flex items-center justify-between px-4 py-2 border-b border-gray-100">
          <div class="flex items-center gap-2">
            <span class="text-sm font-medium text-gray-900">
              {{ group.label }}
            </span>
            <span v-if="group.date" class="text-xs text-gray-500">
              {{ group.date }}
            </span>
          </div>
          <span class="text-[11px] text-gray-400">
            共 {{ group.items.length }} 部小说有更新
          </span>
        </div>

        <!-- 具体小说列表 -->
        <ul class="divide-y divide-gray-100">
          <li
              v-for="item in group.items"
              :key="item.id"
              class="px-4 py-2.5 flex items-center gap-3 hover:bg-gray-50 cursor-pointer"
              @click="enterNovel(item.id)"
          >
            <!-- 书名和最新章节 -->
            <div class="flex-1 min-w-0">
              <p
                  class="text-sm font-medium text-gray-900 truncate hover:text-blue-600"
                  :title="item.title"
              >
                {{ item.title }}
              </p>
              <p class="text-xs text-gray-600 mt-0.5 line-clamp-1">
                最新：{{ item.latestChapter }}
              </p>
            </div>

            <!-- 状态、时间 -->
            <div class="flex flex-col items-end gap-1 text-right">
              <div class="flex items-center gap-1">
                <span
                    v-if="item.status"
                    class="px-1.5 py-0.5 text-[11px] rounded-full
                         border border-gray-200 text-gray-600 bg-gray-50"
                >
                  {{ item.status }}
                </span>
                <span
                    v-if="item.updateType"
                    class="px-1.5 py-0.5 text-[11px] rounded-full
                         bg-blue-50 text-blue-600"
                >
                  {{ item.updateType }}
                </span>
              </div>
              <span class="text-[11px] text-gray-500">
                {{ item.updatedAt }}
              </span>
            </div>
          </li>
        </ul>
      </div>
    </div>
  </section>
</template>

<script setup>
import { computed, ref } from 'vue'

const props = defineProps({
  // 列表数据：
  // { id, title, latestChapter, updatedAt, status, updateType, groupLabel, groupDate }
  list: {
    type: Array,
    default: () => []
  },
  showRangeToggle: {
    type: Boolean,
    default: true
  }
})

const emit = defineEmits(['enter', 'range-change'])

// 时间范围：近 7 日 / 近 30 日
const rangeOptions = [
  { label: '近 7 日', value: '7d' },
  { label: '近 30 日', value: '30d' }
]
const range = ref('7d')

// 静态测试数据（开发阶段使用）
const fallbackList = [
  {
    id: 201,
    title: '葬送的芙莉莲：旅途的起点',
    latestChapter: '第 12 章 北境的雪',
    updatedAt: '今天 18:32',
    status: '连载',
    updateType: '多章连更',
    groupLabel: '今天',
    groupDate: '2025-11-18'
  },
  {
    id: 202,
    title: '葬送的芙莉莲：千年之后',
    latestChapter: '第 5 章 再会',
    updatedAt: '今天 10:12',
    status: '连载',
    updateType: '单章更新',
    groupLabel: '今天',
    groupDate: '2025-11-18'
  },
  {
    id: 203,
    title: '葬送的芙莉莲：勇者的回忆录',
    latestChapter: '最终章 勇者',
    updatedAt: '昨天 21:05',
    status: '完结',
    updateType: '完结卷',
    groupLabel: '昨天',
    groupDate: '2025-11-17'
  },
  {
    id: 204,
    title: '葬送的芙莉莲：魔法都市物语',
    latestChapter: '第 3 章 古书店',
    updatedAt: '前天 15:40',
    status: '连载',
    updateType: '单章更新',
    groupLabel: '更早',
    groupDate: '2025-11-16'
  }
]

// 数据源：优先使用父组件传入
const sourceList = computed(() =>
    props.list && props.list.length ? props.list : fallbackList
)

// 根据 groupLabel 分组：今天 / 昨天 / 更早
const groupedList = computed(() => {
  const groupsMap = new Map()

  for (const item of sourceList.value) {
    const label = item.groupLabel || '更早'
    if (!groupsMap.has(label)) {
      groupsMap.set(label, {
        label,
        date: item.groupDate || '',
        items: []
      })
    }
    groupsMap.get(label).items.push(item)
  }

  // 保持顺序：今天 > 昨天 > 更早 > 其他
  const order = ['今天', '昨天', '更早']
  const result = []

  for (const key of order) {
    if (groupsMap.has(key)) {
      result.push(groupsMap.get(key))
      groupsMap.delete(key)
    }
  }
  for (const [_, value] of groupsMap) {
    result.push(value)
  }
  return result
})

function enterNovel(id) {
  if (id == null) return
  emit('enter', id)
}

function changeRange(value) {
  if (range.value === value) return
  range.value = value
  emit('range-change', value)
}
</script>
