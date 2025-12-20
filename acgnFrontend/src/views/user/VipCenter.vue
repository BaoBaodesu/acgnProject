<template>
  <div class="vip-center min-h-screen bg-slate-50 py-8">
    <div class="mx-auto max-w-6xl px-4">
      <div class="grid gap-6 lg:grid-cols-3">
        <section class="lg:col-span-2 rounded-2xl bg-white p-6 shadow-sm">
          <header class="flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between">
            <div>
              <p class="text-sm text-slate-500">会员状态</p>
              <h2 class="text-2xl font-semibold text-slate-900">
                {{ vipStatus.vip ? "已开通会员" : "未开通会员" }}
              </h2>
              <p class="text-sm text-slate-500" v-if="vipStatus.vipExpireTime">
                到期时间：{{ formatDate(vipStatus.vipExpireTime) }}
              </p>
            </div>
            <div class="rounded-full bg-indigo-50 px-4 py-2 text-sm font-medium text-indigo-600">
              点数余额：{{ pointsBalance }} 点
            </div>
          </header>

          <div class="mt-6 grid gap-4 md:grid-cols-2">
            <article
              v-for="plan in plans"
              :key="plan.id"
              class="flex flex-col justify-between rounded-xl border border-slate-200 p-5 shadow-sm transition hover:-translate-y-0.5 hover:shadow-md"
            >
              <div class="space-y-2">
                <div class="flex items-center justify-between">
                  <h3 class="text-lg font-semibold text-slate-900">
                    {{ plan.name }}
                  </h3>
                  <span class="rounded-full bg-amber-50 px-3 py-1 text-xs font-medium text-amber-600">
                    {{ plan.durationDays }} 天
                  </span>
                </div>
                <p class="text-2xl font-bold text-indigo-600">
                  ¥ {{ (plan.priceCent / 100).toFixed(2) }}
                </p>
                <p class="text-sm text-slate-500">
                  赠送点数：{{ plan.bonusPoints || 0 }} 点
                </p>
              </div>

              <div class="mt-4">
                <div class="flex gap-3">
                  <button
                    class="flex-1 rounded-lg border border-blue-500 px-4 py-2 text-sm font-medium text-blue-600 transition hover:bg-blue-50"
                    @click="buyVip(plan.id)"
                  >
                    使用支付宝沙箱支付
                  </button>
                  <button
                    class="flex-1 rounded-lg border border-slate-200 px-4 py-2 text-sm font-medium text-slate-400"
                    disabled
                    title="微信支付暂未开放"
                  >
                    微信支付（暂未开放）
                  </button>
                </div>
              </div>
            </article>
          </div>
        </section>

        <aside class="space-y-6">
          <section class="rounded-2xl bg-white p-6 shadow-sm">
            <header class="flex items-center justify-between">
              <h3 class="text-lg font-semibold text-slate-900">点数充值</h3>
              <span class="text-xs text-slate-500">1 点 = ¥0.01</span>
            </header>
            <div class="mt-4 space-y-3">
              <label class="text-sm text-slate-600">购买点数</label>
              <input
                v-model.number="buyPointsInput"
                type="number"
                min="1"
                class="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-100"
                placeholder="输入需要购买的点数"
              />
              <div class="text-sm text-slate-500">
                预计支付：¥ {{ ((buyPointsInput || 0) / 100).toFixed(2) }}
              </div>
              <div class="flex gap-3">
                <button
                  class="flex-1 rounded-lg border border-blue-500 px-4 py-2 text-sm font-medium text-blue-600 transition hover:bg-blue-50"
                  @click="buyPoints"
                >
                  支付宝充值
                </button>
                <button
                  class="flex-1 rounded-lg border border-slate-200 px-4 py-2 text-sm font-medium text-slate-400"
                  disabled
                  title="微信支付暂未开放"
                >
                  微信支付（暂未开放）
                </button>
              </div>
            </div>
          </section>

          <section class="rounded-2xl bg-gradient-to-br from-indigo-500 to-blue-500 p-6 text-white shadow-sm">
            <h4 class="text-xl font-semibold">会员权益</h4>
            <ul class="mt-4 space-y-2 text-sm text-indigo-50">
              <li>· 专享内容无限看</li>
              <li>· 高速下载与无广告</li>
              <li>· 点数优惠充值</li>
            </ul>
          </section>
        </aside>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from "vue";
import request from "@/api/request";
import dayjs from "dayjs";

const vipStatus = ref({ vip: false, vipExpireTime: null });
const plans = ref([]);
const pointsBalance = ref(0);
const buyPointsInput = ref(100);

const formatDate = (val) => (val ? dayjs(val).format("YYYY-MM-DD HH:mm") : "");

const openAlipayForm = (formHtml) => {
  const w = window.open("", "_blank");
  if (!w) return;
  w.document.write(formHtml);
  w.document.close();
};

const loadData = async () => {
  const [statusResp, planResp, profileResp] = await Promise.all([
    request.get("/vip/status"),
    request.get("/vip/plans"),
    request.get("/user/info", { headers: {} }),
  ]);
  if (statusResp?.data) vipStatus.value = statusResp.data;
  plans.value = planResp?.data || [];
  pointsBalance.value = statusResp?.data?.pointsBalance ?? profileResp?.data?.pointsBalance ?? 0;
};

const buyVip = async (planId) => {
  const res = await request.post("/vip/buy", null, { params: { planId } });
  if (res?.data) openAlipayForm(res.data);
};

const buyPoints = async () => {
  if (!buyPointsInput.value || buyPointsInput.value <= 0) return;
  const res = await request.post("/vip/points/buy", null, { params: { points: buyPointsInput.value } });
  if (res?.data) openAlipayForm(res.data);
};

onMounted(loadData);
</script>
