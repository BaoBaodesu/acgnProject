<template>
  <div class="relative" @keyup.esc="closePanel">
    <button
      class="relative inline-flex items-center justify-center w-9 h-9 rounded-full hover:bg-gray-100 focus:outline-none cursor-pointer"
      @click="togglePanel"
    >
      <BellIcon class="w-5 h-5 text-white" />
      <span
        v-if="unreadCount > 0"
        class="absolute -top-0.5 -right-0.5 min-w-[18px] h-[18px] px-1 rounded-full bg-red-500 text-white text-[10px] leading-[18px] text-center"
      >
        {{ unreadCount > 99 ? "99+" : unreadCount }}
      </span>
    </button>

    <transition name="fade">
      <div
        v-if="open"
        class="absolute right-0 mt-2 w-80 bg-white rounded-xl shadow-lg border border-gray-100 z-40"
      >
        <div class="flex items-center justify-between px-4 py-2 border-b border-gray-100">
          <span class="text-sm font-semibold text-gray-800">消息通知</span>
          <button
            class="text-xs text-blue-500 hover:text-blue-600"
            @click="handleReadAll"
          >
            全部标记为已读
          </button>
        </div>
        <div class="max-h-96 overflow-y-auto">
          <div v-if="loading" class="p-4 text-xs text-gray-400">加载中...</div>
          <div v-else-if="items.length === 0" class="p-4 text-xs text-gray-400">
            暂无新的消息
          </div>
          <div
            v-else
            v-for="item in items"
            :key="item.inboxId"
            class="px-4 py-3 border-b border-gray-50 cursor-pointer hover:bg-gray-50"
            @click="handleClick(item)"
          >
            <div class="flex items-start gap-2">
              <span
                class="mt-1 w-2 h-2 rounded-full"
                :class="item.read ? 'bg-transparent border border-gray-300' : 'bg-blue-500'"
              />
              <div class="flex-1 min-w-0">
                <p class="text-xs text-gray-500">{{ item.title || '通知' }}</p>
                <p class="mt-1 text-sm text-gray-800 truncate">
                  {{ item.content }}
                </p>
                <p class="mt-1 text-[11px] text-gray-400">
                  {{ formatTime(item.createTime) }}
                </p>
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
import { BellIcon } from "@heroicons/vue/24/outline";
import {
  fetchNotifyList,
  fetchUnreadCount,
  markAllNotifyRead,
  markNotifyRead,
  type NotifyItem,
} from "@/api/notify";
import { useNotifyStore } from "@/stores/notifyStore";
import { toIdString } from "@/js/id";

const router = useRouter();
const open = ref(false);
const notifyStore = useNotifyStore();
const unreadCount = ref(0);
const items = ref<NotifyItem[]>([]);
let pollingTimer: number | undefined;
const loading = ref(false);

function loadData() {
  loading.value = true;
  fetchUnreadCount()
    .then((res: any) => {
      unreadCount.value = res?.data ?? 0;
      notifyStore.unreadCount = unreadCount.value;
    })
    .catch(() => {
      unreadCount.value = 0;
    });

  fetchNotifyList({ page: 1, size: 10 })
    .then((res: any) => {
      const records = res?.data?.items || res?.data || [];
      items.value = records as NotifyItem[];
      loading.value = false;
    })
    .catch(() => {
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

function handleReadAll() {
  markAllNotifyRead()
    .then(() => {
      unreadCount.value = 0;
      items.value = items.value.map((it) => ({ ...it, read: true }));
    })
    .catch(() => void 0);
}

function handleClick(item: NotifyItem) {
  if (!item.read) {
    markNotifyRead([item.inboxId])
      .then(() => {
        item.read = true;
        if (unreadCount.value > 0) {
          unreadCount.value -= 1;
        }
      })
      .catch(() => void 0);
  }

  try {
    const payload = item.payload ? JSON.parse(item.payload) : {};
    if (payload.contentType && payload.contentId) {
      router.push({
        name: payload.routeName || "AnimePlay",
        params: { id: toIdString(payload.contentId) },
        query: payload.epNo ? { ep: payload.epNo } : undefined,
      });
    } else if (payload.commentId) {
      router.push({ name: "CommentDetail", query: { id: toIdString(payload.commentId) } });
    } else if (payload.jumpUrl) {
      router.push(payload.jumpUrl);
    }
  } catch (e) {
    // ignore parse errors
  }
}

function formatTime(t?: string) {
  if (!t) return "";
  return t.replace("T", " ").slice(0, 16);
}

onMounted(() => {
  loadData();
  pollingTimer = window.setInterval(() => {
    notifyStore.fetchUnreadCount().then((count) => {
      unreadCount.value = count;
    }).catch(() => void 0);
  }, 45000);
});

onBeforeUnmount(() => {
  if (pollingTimer) {
    window.clearInterval(pollingTimer);
  }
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
