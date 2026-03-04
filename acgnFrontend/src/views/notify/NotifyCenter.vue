<template>
  <div class="min-h-screen bg-gray-50">
    <div class="max-w-5xl mx-auto px-4 py-6">
      <h1 class="text-xl font-semibold text-gray-900 mb-4">消息中心</h1>

      <div class="flex items-center justify-between mb-3">
        <div class="flex gap-4 border-b border-gray-200">
          <button
            v-for="tab in tabs"
            :key="tab.value"
            class="pb-2 text-sm border-b-2 -mb-px"
            :class="tab.value === activeTab ? 'border-blue-500 text-blue-600' : 'border-transparent text-gray-500 hover:text-gray-700'"
            @click="changeTab(tab.value)"
          >
            {{ tab.label }}
          </button>
        </div>
        <button class="text-sm text-blue-600" @click="markCurrentTabAllRead">本类全部已读</button>
      </div>

      <div class="bg-white rounded-xl shadow-sm">
        <div v-if="loading" class="p-6 text-sm text-gray-400">加载中...</div>
        <template v-else>
          <div
            v-for="item in items"
            :key="item.inboxId"
            class="flex items-start gap-3 p-4 rounded-lg cursor-pointer hover:bg-gray-50 transition"
            :class="{ 'bg-white': item.read, 'bg-blue-50': !item.read }"
            @click="handleClick(item)">
            <span v-if="!item.read" class="mt-2 w-2 h-2 rounded-full bg-red-500 shrink-0"></span>
            <span v-else class="mt-2 w-2 h-2 rounded-full bg-transparent shrink-0"></span>

            <div class="flex-1 min-w-0">
              <div class="flex items-center gap-2">
                <span v-if="item.level === 1" class="text-xs px-1.5 py-0.5 rounded bg-red-100 text-red-600 font-medium">重要</span>
                <p class="text-sm font-medium text-gray-800 truncate">{{ item.title || '通知' }}</p>
              </div>
              <p class="text-xs text-gray-500 mt-0.5 line-clamp-2">{{ item.content }}</p>
              <p v-if="item.bizType === 'COMMENT_LIKE' && (item.aggregateCount || 1) > 1" class="text-xs text-orange-500 mt-0.5">
                共 {{ item.aggregateCount }} 人赞了你的评论
              </p>
              <p class="text-xs text-gray-400 mt-1">{{ formatTime(item.createTime) }}</p>
            </div>
          </div>
          <div v-if="items.length === 0" class="text-center text-gray-400 text-sm py-16">暂无消息</div>
        </template>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watchEffect } from "vue";
import { useRoute, useRouter } from "vue-router";
import { useNotifyStore } from "@/stores/notifyStore";

const route = useRoute();
const router = useRouter();
const notifyStore = useNotifyStore();
const loading = ref(false);
const tabs = [
  { label: "全部", value: 0 },
  { label: "更新", value: 1 },
  { label: "互动", value: 2 },
  { label: "系统", value: 3 }
];
const activeTab = ref(0);

const items = computed(() => notifyStore.inboxItems);

function toCategory(tab: number) {
  return tab === 0 ? undefined : tab;
}

async function load() {
  loading.value = true;
  await notifyStore.fetchPage({ category: toCategory(activeTab.value), page: 1, size: 20 }).finally(() => {
    loading.value = false;
  });
}

async function changeTab(tab: number) {
  activeTab.value = tab;
  await load();
}

async function markCurrentTabAllRead() {
  await notifyStore.markAllRead(toCategory(activeTab.value));
  await load();
}

async function handleClick(item: any) {
  if (!item.read) {
    await notifyStore.markRead([item.inboxId]).catch(() => void 0);
  }
  let payload: any = {};
  try {
    payload = item.payload ? JSON.parse(item.payload) : {};
  } catch (_) {
    payload = {};
  }
  if (item.bizType === "COMMENT_REPLY" || item.bizType === "COMMENT_LIKE") {
    const commentId = payload.replyCommentId ?? payload.commentId;
    const hash = commentId != null ? "#comment-" + commentId : "";
    const targetType = payload.targetType;
    const targetId = payload.targetId;
    const contentId = payload.contentId ?? targetId;
    if (targetType === 1) {
      router.push({ path: "/player/" + contentId, query: { episodeId: String(targetId) }, hash });
      return;
    }
    if (targetType === 2) {
      router.push({ path: "/anime/" + targetId, hash: hash || undefined });
      return;
    }
    if (targetType === 3) {
      router.push({ path: "/comic/" + targetId, hash: hash || undefined });
      return;
    }
    if (targetType === 4) {
      router.push({ path: "/comic/" + contentId + "/read", query: { chapterId: String(targetId) }, hash });
      return;
    }
    if (targetType === 5 || targetType === 6) {
      router.push({ path: "/novel/" + targetId, hash: hash || undefined });
      return;
    }
    if (targetType === 7) {
      router.push({ path: "/game/" + targetId, hash: hash || undefined });
      return;
    }
    if (targetType == null && payload.contentType != null && contentId != null) {
      const legacyPath: Record<number, string> = { 1: "/anime", 2: "/comic", 3: "/novel", 5: "/game", 6: "/anime" };
      const base = legacyPath[payload.contentType as number] ?? "/";
      router.push({ path: base + "/" + contentId, hash: hash || undefined });
      return;
    }
    router.push({ path: "/", hash: hash || undefined });
    return;
  }
  if (item.bizType === "CONTENT_UPDATE") {
    if (payload.route) {
      router.push(payload.route);
      return;
    }
    const typeMap: any = { 1: "/anime", 3: "/comic", 4: "/novel", 5: "/game", 6: "/music" };
    const base = typeMap[payload.contentType] || "/";
    router.push(base + "/" + payload.contentId);
    return;
  }
  if (payload.route) {
    router.push(payload.route);
  }
}

function formatTime(t?: string | number) {
  if (t == null) return "";
  if (typeof t === "number") return new Date(t).toISOString().replace("T", " ").slice(0, 16);
  return String(t).replace("T", " ").slice(0, 16);
}

watchEffect(() => {
  const queryTab = Number(route.query.tab || 0);
  if (!Number.isNaN(queryTab) && queryTab >= 0 && queryTab <= 3) {
    activeTab.value = queryTab;
  }
});

load();
</script>
