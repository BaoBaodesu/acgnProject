<template>
  <div class="min-h-screen bg-slate-50 py-10">
    <div class="mx-auto w-full max-w-3xl px-4 sm:px-6 lg:px-8">
      <div class="rounded-2xl bg-white p-8 shadow-sm ring-1 ring-slate-100">
        <div class="flex items-center gap-3">
          <ClockIcon v-if="viewStatus === 'processing'" class="h-8 w-8 text-amber-500" />
          <CheckCircleIcon v-else-if="viewStatus === 'success'" class="h-8 w-8 text-emerald-500" />
          <XCircleIcon v-else class="h-8 w-8 text-rose-500" />
          <div>
            <h1 class="text-2xl font-bold text-slate-900">{{ titleText }}</h1>
            <p class="mt-1 text-sm text-slate-500">{{ subtitleText }}</p>
          </div>
        </div>

        <div class="mt-6 rounded-xl border border-slate-200 bg-slate-50 p-4">
          <p class="text-sm text-slate-500">订单号</p>
          <p class="mt-1 break-all font-mono text-sm text-slate-800">{{ orderNo || '--' }}</p>
          <p class="mt-3 text-sm text-slate-500">订单状态</p>
          <p class="mt-1 text-base font-semibold text-slate-900">{{ payStatusText }}</p>
        </div>

        <div
          v-if="pollTimeout && viewStatus === 'processing'"
          class="mt-4 rounded-xl border border-amber-200 bg-amber-50 p-3 text-sm text-amber-700"
        >
          当前订单长时间仍为待支付。你可以返回会员中心重新发起购买，系统会在下单后1小时自动关闭未支付订单。
        </div>

        <div class="mt-6 flex flex-wrap gap-3">
          <button
            type="button"
            class="rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white transition hover:bg-blue-700"
            @click="goMemberCenter"
          >
            返回会员中心
          </button>
          <button
            type="button"
            class="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-medium text-white transition hover:bg-emerald-700"
            @click="goMyOrders"
          >
            查看我的订单
          </button>
          <button
            type="button"
            class="rounded-lg bg-slate-200 px-4 py-2 text-sm font-medium text-slate-700 transition hover:bg-slate-300"
            @click="manualRefresh"
          >
            刷新状态
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { CheckCircleIcon, ClockIcon, XCircleIcon } from '@heroicons/vue/24/outline'
import { fetchMemberOrder } from '@/api/memberApi'

const route = useRoute()
const router = useRouter()

const orderNo = ref(String(route.query.orderNo || sessionStorage.getItem('latestVipOrderNo') || ''))
const orderInfo = ref(null)
const viewStatus = ref('processing')
const pollCount = ref(0)
const pollTimeout = ref(false)
const maxPollCount = 30
let timer = null

const titleText = computed(() => {
  if (viewStatus.value === 'success') return '支付成功'
  if (viewStatus.value === 'failed') return '支付失败'
  return '支付处理中'
})

const subtitleText = computed(() => {
  if (viewStatus.value === 'success') return '会员权益和赠送点数将很快到账。'
  if (viewStatus.value === 'failed') return '订单未完成支付，可返回会员中心重新发起购买。'
  if (pollTimeout.value) return '支付结果确认较慢，请稍后刷新，或到“我的会员订单”查看最新状态。'
  return '请勿重复支付，系统正在确认支付宝支付结果。'
})

const payStatusText = computed(() => {
  if (orderInfo.value?.payStatusText) return orderInfo.value.payStatusText
  const status = Number(orderInfo.value?.payStatus)
  if (status === 1) return '已支付'
  if (status === 2) return '已关闭'
  if (status === 3) return '支付失败'
  if (status === 0) return '待支付'
  return '处理中'
})

function unwrapResult(resp) {
  const body = resp?.data ?? resp ?? {}
  if (Object.prototype.hasOwnProperty.call(body, 'code')) {
    if (body.code !== 200) {
      throw new Error(body.message || '请求失败')
    }
    return body.data
  }
  return body
}

async function queryOrderStatus() {
  if (!orderNo.value) {
    viewStatus.value = 'failed'
    return
  }
  const resp = await fetchMemberOrder(orderNo.value)
  const data = unwrapResult(resp) || {}
  orderInfo.value = data

  if (Number(data.payStatus) === 1) {
    viewStatus.value = 'success'
    pollTimeout.value = false
    stopPolling()
    return
  }
  if (Number(data.payStatus) === 2 || Number(data.payStatus) === 3) {
    viewStatus.value = 'failed'
    pollTimeout.value = false
    stopPolling()
    return
  }
  viewStatus.value = 'processing'
}

function startPolling() {
  stopPolling()
  timer = window.setInterval(async () => {
    if (pollCount.value >= maxPollCount) {
      pollTimeout.value = true
      stopPolling()
      return
    }
    pollCount.value += 1
    try {
      await queryOrderStatus()
    } catch (_) {
      // ignore transient polling errors
    }
  }, 3000)
}

function stopPolling() {
  if (timer) {
    window.clearInterval(timer)
    timer = null
  }
}

function goMemberCenter() {
  router.push({ name: 'MembershipCenter' })
}

function goMyOrders() {
  router.push({ name: 'MyMembershipOrders' })
}

async function manualRefresh() {
  try {
    await queryOrderStatus()
  } catch (error) {
    ElMessage.error(error?.message || '订单状态查询失败')
  }
}

onMounted(async () => {
  if (!orderNo.value) {
    viewStatus.value = 'failed'
    ElMessage.warning('未找到订单号')
    return
  }
  sessionStorage.setItem('latestVipOrderNo', orderNo.value)
  try {
    await queryOrderStatus()
  } catch (error) {
    ElMessage.error(error?.message || '订单状态查询失败')
  }
  if (viewStatus.value === 'processing') {
    startPolling()
  }
})

onBeforeUnmount(() => {
  stopPolling()
})
</script>
