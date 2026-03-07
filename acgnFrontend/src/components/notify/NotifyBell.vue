<template>
  <div ref="rootRef" class="relative" @keyup.esc="closePanel">
    <button
      class="relative inline-flex items-center justify-center w-9 h-9 rounded-full hover:bg-gray-100 focus:outline-none cursor-pointer"
      @click="togglePanel"
    >
      <BellIcon class="w-5 h-5 text-white" />
      <span
        v-if="notifyStore.unreadCount > 0"
        class="absolute -top-0.5 -right-0.5 min-w-[18px] h-[18px] px-1 rounded-full bg-red-500 text-white text-[10px] leading-[18px] text-center"
      >
        {{ notifyStore.unreadCount > 99 ? "99+" : notifyStore.unreadCount }}
      </span>
    </button>

    <transition name="fade">
      <div
        v-if="open"
        class="absolute right-0 mt-2 w-80 bg-white rounded-xl shadow-lg border border-gray-100 z-40"
      >
        <div class="flex items-center justify-between px-4 py-2 border-b border-gray-100">
          <span class="text-sm font-semibold text-gray-800">最近通知</span>
          <button class="text-xs text-blue-500 hover:text-blue-600" @click="handleReadAll">全部已读</button>
        </div>
        <div class="max-h-96 overflow-y-auto">
          <div v-if="loading" class="p-4 text-xs text-gray-400">加载中...</div>
          <div v-else-if="notifyStore.latestItems.length === 0" class="p-4 text-xs text-gray-400">暂无新的消息</div>
          <div
            v-else
            v-for="item in notifyStore.latestItems"
            :key="item.inboxId"
            class="px-4 py-3 border-b border-gray-50 cursor-pointer hover:bg-gray-50"
            @click="handleClick(item)"
          >
            <div class="flex items-start gap-2">
              <span class="mt-0.5">
                <ChatBubbleLeftRightIcon v-if="item.bizType === 'COMMENT_REPLY'" class="w-4 h-4 text-blue-500" />
                <HandThumbUpIcon v-else-if="item.bizType === 'COMMENT_LIKE'" class="w-4 h-4 text-orange-400" />
                <BellIcon v-else-if="item.bizType === 'CONTENT_UPDATE'" class="w-4 h-4 text-green-500" />
                <MegaphoneIcon v-else class="w-4 h-4 text-gray-400" />
              </span>
              <span class="mt-1 w-2 h-2 rounded-full" :class="item.read ? 'bg-transparent border border-gray-300' : 'bg-blue-500'" />
              <div class="flex-1 min-w-0">
                <p class="text-xs text-gray-500">{{ item.title || '通知' }}</p>
                <p class="mt-1 text-sm text-gray-800 truncate">{{ item.content }}</p>
                <p class="mt-1 text-[11px] text-gray-400">{{ formatTime(item.createTime) }}</p>
              </div>
            </div>
          </div>
        </div>
        <div class="px-4 py-2 text-center text-xs text-blue-500 border-t border-gray-100">
          <RouterLink to="/notify">查看全部</RouterLink>
        </div>
      </div>
    </transition>
  </div>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from "vue";
import { RouterLink, useRouter } from "vue-router";
import { BellIcon, ChatBubbleLeftRightIcon, HandThumbUpIcon, MegaphoneIcon } from "@heroicons/vue/24/outline";
import { useNotifyStore } from "@/stores/notifyStore";

const router = useRouter();
const rootRef = ref<HTMLElement | null>(null);
const open = ref(false);
const notifyStore = useNotifyStore();
const loading = ref(false);

async function loadData() {
  loading.value = true;
  await Promise.all([notifyStore.fetchUnreadCount(), notifyStore.fetchLatest()]).finally(() => {
    loading.value = false;
  });
}

function togglePanel() {
  open.value = !open.value;
  if (open.value) {
    loadData();
  }
}

function closePanel() {
  open.value = false;
}

function onDocumentPointerDown(event: MouseEvent) {
  if (!open.value) return;
  const root = rootRef.value;
  const target = event.target as Node | null;
  if (!root || !target) return;
  if (!root.contains(target)) {
    closePanel();
  }
}

async function handleReadAll() {
  await notifyStore.markAllRead().catch(() => void 0);
}

async function handleClick(item: any) {
  if (!item.read) {
    await notifyStore.markRead([item.inboxId]).catch(() => void 0);
  }

  try {
    const payload = item.payload ? JSON.parse(item.payload) : {};
    if (payload.route) {
      router.push(payload.route);
    }
  } catch (e) {
    // ignore parse errors
  }
}

function formatTime(t?: string | number) {
  if (t == null) return "";
  if (typeof t === "number") return new Date(t).toISOString().replace("T", " ").slice(0, 16);
  return String(t).replace("T", " ").slice(0, 16);
}

onMounted(() => {
  loadData();
  notifyStore.fetchUnreadCount();
  notifyStore.connectSSE();
  document.addEventListener("pointerdown", onDocumentPointerDown);
});

onBeforeUnmount(() => {
  document.removeEventListener("pointerdown", onDocumentPointerDown);
});
</script>

<style scoped>
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.15s ease;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
</style>
