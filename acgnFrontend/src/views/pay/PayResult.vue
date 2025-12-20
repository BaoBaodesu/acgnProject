<template>
  <div class="min-h-screen bg-slate-50 py-10">
    <div class="mx-auto max-w-3xl rounded-2xl bg-white p-8 shadow-sm">
      <div class="flex items-center gap-4">
        <div
          class="flex h-12 w-12 items-center justify-center rounded-full"
          :class="status === 'success' ? 'bg-emerald-100 text-emerald-600' : 'bg-amber-100 text-amber-600'"
        >
          <span class="text-xl">{{ status === 'success' ? '✓' : '…' }}</span>
        </div>
        <div>
          <h1 class="text-2xl font-semibold text-slate-900">
            {{ status === 'success' ? '支付成功' : '支付结果待确认' }}
          </h1>
          <p class="text-sm text-slate-500">订单号：{{ orderNo || '未知' }}</p>
        </div>
      </div>

      <div class="mt-6 rounded-xl bg-slate-50 p-4 text-sm text-slate-600" v-if="orderInfo">
        <p>支付渠道：{{ orderInfo.channel }}</p>
        <p>金额：¥ {{ ((orderInfo.amountCent || 0) / 100).toFixed(2) }}</p>
        <p>业务类型：{{ orderInfo.bizType }}</p>
        <p v-if="orderInfo.notifyTime">通知时间：{{ formatDate(orderInfo.notifyTime) }}</p>
      </div>

      <div class="mt-8 flex flex-wrap gap-3">
        <button class="rounded-lg bg-indigo-600 px-4 py-2 text-sm font-medium text-white hover:bg-indigo-500" @click="$router.back()">
          返回上一页
        </button>
        <button class="rounded-lg border border-slate-200 px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50" @click="goVipCenter">
          前往会员中心
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import request from "@/api/request";
import dayjs from "dayjs";

const route = useRoute();
const router = useRouter();
const status = ref(route.query.status || "pending");
const orderNo = ref(route.query.orderNo || "");
const orderInfo = ref(null);

const formatDate = (val) => (val ? dayjs(val).format("YYYY-MM-DD HH:mm:ss") : "");

const fetchOrder = async () => {
  if (!orderNo.value) return;
  const resp = await request.get("/pay/order/detail", { params: { orderNo: orderNo.value } });
  if (resp?.data) {
    orderInfo.value = resp.data;
    if (resp.data.status === 1) status.value = "success";
  }
};

const goVipCenter = () => router.push("/vip-center");

onMounted(fetchOrder);
</script>
