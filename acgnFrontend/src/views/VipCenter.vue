<template>
  <div class="min-h-screen bg-gray-50 py-10">
    <div class="max-w-4xl mx-auto px-4 space-y-6">
      <div class="bg-white rounded-2xl shadow-sm p-6 border border-gray-100">
        <div class="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
          <div>
            <p class="text-sm text-gray-500 mb-1">会员状态</p>
            <div class="flex items-center gap-3">
              <span
                :class="[
                  'px-3 py-1 rounded-full text-sm font-semibold',
                  vipStore.isVip ? 'bg-amber-50 text-amber-600 border border-amber-200' : 'bg-gray-100 text-gray-600 border border-gray-200'
                ]"
              >
                {{ vipStore.isVip ? '会员用户' : '普通用户' }}
              </span>
              <span class="text-gray-500 text-sm">到期时间：{{ vipStore.formattedExpireDate }}</span>
            </div>
            <p class="text-gray-500 text-sm mt-3">
              当前点数：<span class="font-semibold text-gray-800">{{ vipStore.pointsBalance }}</span> 点
            </p>
          </div>
          <div class="flex items-center gap-3">
            <div class="px-4 py-2 bg-blue-50 text-blue-600 rounded-lg text-sm font-medium">
              会员信息仅用于展示
            </div>
            <button
              class="px-4 py-2 rounded-lg bg-gray-900 text-white text-sm hover:bg-gray-800 transition"
              :disabled="vipStore.loading"
              @click="vipStore.loadStatus(true)"
            >
              {{ vipStore.loading ? '刷新中...' : '刷新状态' }}
            </button>
          </div>
        </div>
        <div v-if="vipStore.error" class="mt-4 text-sm text-red-500 bg-red-50 border border-red-100 rounded-lg p-3">
          {{ vipStore.error }}
        </div>
      </div>

      <div class="bg-white rounded-2xl shadow-sm p-6 border border-gray-100">
        <h2 class="text-lg font-semibold text-gray-900 mb-3">会员权益说明</h2>
        <p class="text-gray-600 text-sm leading-6">
          当前阶段仅展示会员状态与到期时间，不支持购买、续费或点数变更。如需变更会员状态，请联系管理员或等待后续版本更新。
        </p>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted } from "vue";
import { useVipStore } from "@/stores/vipStore";

const vipStore = useVipStore();

onMounted(() => {
  vipStore.loadStatus();
});
</script>
