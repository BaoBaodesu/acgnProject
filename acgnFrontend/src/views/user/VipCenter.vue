<template>
  <div class="min-h-screen bg-slate-50">
    <div class="mx-auto max-w-6xl px-4 py-8 space-y-6">
      <div class="flex flex-col gap-3">
        <h1 class="text-2xl font-bold text-slate-900">会员中心</h1>
        <p class="text-sm text-slate-600">
          开通会员享受会员专属内容，或充值点数解锁单片内容。支付使用支付宝沙箱，微信支付按钮暂未开放。
        </p>
      </div>

      <div class="grid gap-4 md:grid-cols-3">
        <div class="md:col-span-2 rounded-xl bg-white p-5 shadow-sm ring-1 ring-slate-100">
          <div class="flex flex-col gap-2 md:flex-row md:items-center md:justify-between">
            <div>
              <p class="text-sm text-slate-500">当前会员状态</p>
              <div class="mt-1 flex items-center gap-2">
                <span
                  class="inline-flex items-center rounded-full px-3 py-1 text-sm font-semibold"
                  :class="status?.vip ? 'bg-amber-100 text-amber-700' : 'bg-slate-100 text-slate-600'"
                >
                  {{ status?.vip ? '已开通会员' : '未开通会员' }}
                </span>
                <span class="text-xs text-slate-500" v-if="status?.vipExpireTime">
                  到期时间：{{ vipExpireLabel }}
                </span>
              </div>
            </div>
            <div class="text-right">
              <p class="text-sm text-slate-500">点数余额</p>
              <p class="text-2xl font-bold text-slate-900">{{ status?.pointsBalance ?? 0 }}</p>
            </div>
          </div>
        </div>

        <div class="rounded-xl bg-gradient-to-br from-amber-400 to-orange-500 p-5 text-white shadow-sm">
          <p class="text-sm opacity-90">沙箱环境</p>
          <p class="mt-1 text-xl font-semibold">支付宝沙箱</p>
          <p class="mt-2 text-sm opacity-90">
            目前仅支持支付宝沙箱支付。微信支付按钮保留展示，未开通实际支付能力。
          </p>
        </div>
      </div>

      <div class="rounded-xl bg-white p-5 shadow-sm ring-1 ring-slate-100">
        <div class="flex flex-col gap-3 md:flex-row md:items-center md:justify-between">
          <div>
            <h2 class="text-lg font-semibold text-slate-900">会员套餐</h2>
            <p class="text-sm text-slate-500">选择合适的周期，完成沙箱支付即可开通。</p>
          </div>
          <button
            class="inline-flex items-center gap-2 rounded-lg border border-slate-200 px-3 py-1.5 text-sm text-slate-600 hover:bg-slate-50"
            @click="loadData"
          >
            刷新
          </button>
        </div>

        <div class="mt-4 grid gap-3 md:grid-cols-3">
          <div
            v-for="plan in plans"
            :key="plan.id"
            class="flex flex-col rounded-xl border border-slate-100 bg-slate-50/80 p-4 shadow-sm"
          >
            <div class="flex items-center justify-between">
              <h3 class="text-lg font-semibold text-slate-900">{{ plan.name }}</h3>
              <span class="rounded-full bg-amber-100 px-2 py-0.5 text-xs text-amber-700">
                {{ plan.durationDays }} 天
              </span>
            </div>
            <p class="mt-2 text-2xl font-bold text-slate-900">
              ¥ {{ ((plan.priceCent || 0) / 100).toFixed(2) }}
            </p>
            <p class="mt-1 text-xs text-slate-500" v-if="plan.bonusPoints">
              赠送点数：{{ plan.bonusPoints }}
            </p>
            <div class="mt-4 flex gap-3">
              <button
                class="flex-1 rounded-lg border border-blue-500 px-3 py-2 text-sm font-medium text-blue-600 transition hover:bg-blue-50"
                @click="handleBuyVip(plan.id)"
              >
                支付宝沙箱支付
              </button>
              <button
                class="flex-1 rounded-lg border border-slate-200 px-3 py-2 text-sm text-slate-400"
                disabled
                title="微信支付暂未开放"
              >
                微信支付（暂未开放）
              </button>
            </div>
          </div>
        </div>
      </div>

      <div class="rounded-xl bg-white p-5 shadow-sm ring-1 ring-slate-100">
        <div class="flex flex-col gap-2 md:flex-row md:items-center md:justify-between">
          <div>
            <h2 class="text-lg font-semibold text-slate-900">点数充值</h2>
            <p class="text-sm text-slate-500">1 点数 = 1 分（人民币分），充值后可用于解锁单片内容。</p>
          </div>
        </div>
        <div class="mt-4 flex flex-col gap-3 md:flex-row md:items-center">
          <div class="flex items-center gap-2">
            <input
              type="number"
              min="1"
              class="w-32 rounded-lg border border-slate-200 px-3 py-2 text-sm outline-none focus:border-blue-500 focus:ring-2 focus:ring-blue-100"
              v-model.number="rechargePoints"
            />
            <span class="text-sm text-slate-500">点</span>
          </div>
          <div class="flex gap-3">
            <button
              class="rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white shadow-sm transition hover:bg-blue-700 disabled:opacity-60"
              :disabled="rechargePoints <= 0"
              @click="handleBuyPoints"
            >
              支付宝沙箱支付
            </button>
            <button
              class="rounded-lg border border-slate-200 px-4 py-2 text-sm text-slate-400"
              disabled
              title="微信支付暂未开放"
            >
              微信支付（暂未开放）
            </button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from "vue";
import { createPointsOrder, createVipOrder, fetchVipPlans, fetchVipStatus } from "@/api/vip";

const status = ref<any>(null);
const plans = ref<any[]>([]);
const rechargePoints = ref<number>(100);

const vipExpireLabel = computed(() => {
  if (!status.value?.vipExpireTime) return "-";
  const date = new Date(status.value.vipExpireTime);
  return isNaN(date.getTime()) ? "-" : date.toLocaleString();
});

function openAlipayForm(html: string) {
  const w = window.open("", "_blank");
  if (!w) return;
  w.document.write(html);
  w.document.close();
}

async function loadData() {
  const [s, p] = await Promise.all([fetchVipStatus(), fetchVipPlans()]);
  if (s?.code === 200) {
    status.value = s.data;
  }
  if (p?.code === 200) {
    plans.value = Array.isArray(p.data) ? p.data : [];
  }
}

async function handleBuyVip(id: number) {
  const res = await createVipOrder(id);
  if (res?.code === 200) {
    openAlipayForm(res.data);
  }
}

async function handleBuyPoints() {
  if (!rechargePoints.value || rechargePoints.value <= 0) return;
  const res = await createPointsOrder(rechargePoints.value);
  if (res?.code === 200) {
    openAlipayForm(res.data);
  }
}

onMounted(loadData);
</script>
