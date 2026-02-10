<template>
  <div class="min-h-screen bg-gray-50">
    <div class="max-w-5xl mx-auto px-4 py-6">
      <h1 class="text-xl font-semibold text-gray-900 mb-4">消息中心</h1>

      <div class="flex gap-4 mb-4 border-b border-gray-200">
        <button
          v-for="tab in tabs"
          :key="tab.value"
          class="pb-2 text-sm border-b-2 -mb-px"
          :class="tab.value === activeTab
            ? 'border-blue-500 text-blue-600'
            : 'border-transparent text-gray-500 hover:text-gray-700'"
          @click="changeTab(tab.value)"
        >
          {{ tab.label }}
        </button>
      </div>

      <div class="bg-white rounded-xl shadow-sm divide-y divide-gray-100">
        <div
          v-if="loading"
          class="p-6 text-sm text-gray-400"
        >
          加载中...
        </div>
        <div
          v-else-if="items.length === 0"
          class="p-6 text-sm text-gray-400"
        >
          暂无消息
        </div>
        <div
          v-else
          v-for="item in items"
          :key="item.inboxId"
          class="px-6 py-4 hover:bg-gray-50 cursor-pointer"
          @click="handleClick(item)"
        >
          <div class="flex">
            <div class="mr-3 mt-1">
              <span
                class="inline-block w-2 h-2 rounded-full"
                :class="item.read ? 'bg-gray-300' : 'bg-blue-500'"
              />
            </div>
            <div class="flex-1 min-w-0">
              <p class="text-sm font-medium text-gray-900 truncate">
                {{ item.title || '通知' }}
              </p>
              <p class="mt-1 text-sm text-gray-600 line-clamp-2">
                {{ item.content }}
              </p>
              <p class="mt-1 text-xs text-gray-400">
                {{ formatTime(item.createTime) }}
              </p>
            </div>
          </div>
        </div>
      </div>

    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, watchEffect } from "vue";
import { useRoute, useRouter } from "vue-router";
import { markNotifyRead, type NotifyItem } from "@/api/notify";
import { useNotifyStore } from "@/stores/notifyStore";
import { toIdString } from "@/js/id";

const route = useRoute();
const router = useRouter();

const notifyStore = useNotifyStore();

const tabs = [
  { label: "全部", value: 0 },
  { label: "更新", value: 1 },
  { label: "互动", value: 2 },
  { label: "系统", value: 3 }
];

const activeTab = ref<number>(Number(route.query.category || 0));
const items = ref<NotifyItem[]>([]);
const loading = ref(false);

function loadData() {
  loading.value = true;
  const category = activeTab.value === 0 ? undefined : activeTab.value;
  notifyStore.fetchInbox({ category, page: 1, size: 30 })
    .then((records: any) => {
      items.value = records as NotifyItem[];
      loading.value = false;
    })
    .catch(() => {
      loading.value = false;
    });
}

function changeTab(val: number) {
  activeTab.value = val;
  router.replace({ query: { category: val || undefined } });
  loadData();
}

function handleClick(item: NotifyItem) {
  if (!item.read) {
    markNotifyRead([item.inboxId]).catch(() => void 0);
    item.read = true;
  }
  try {
    const payload = item.payload ? JSON.parse(item.payload) : {};
    if (payload.contentType === 6 && payload.contentId) {
      router.push({
        name: "AnimePlay",
        params: { id: toIdString(payload.contentId) },
        query: payload.epNo ? { ep: payload.epNo } : undefined
      });
    } else if (payload.commentId) {
      router.push({ name: "CommentDetail", query: { id: toIdString(payload.commentId) } });
    } else if (payload.jumpUrl) {
      router.push(payload.jumpUrl);
    }
  } catch (e) {
    // ignore
  }
}

function formatTime(t?: string) {
  if (!t) return "";
  return t.replace("T", " ").slice(0, 16);
}

watchEffect(loadData);
</script>
