<template>
  <div class="min-h-screen bg-slate-50 py-8">
    <div class="mx-auto w-full max-w-6xl px-4 sm:px-6 lg:px-8">
      <div class="rounded-2xl bg-white p-6 shadow-sm ring-1 ring-slate-100">
        <div class="flex flex-wrap items-center justify-between gap-4">
          <div>
            <h1 class="text-2xl font-bold text-slate-900">{{ TEXT.TITLE }}</h1>
            <p class="mt-1 text-sm text-slate-500">{{ TEXT.SUBTITLE }}</p>
            <p
              v-if="isVipUser"
              class="mt-2 inline-flex items-center rounded-full px-3 py-1 text-xs font-medium"
              :class="memberInfo.vipActive ? 'bg-emerald-50 text-emerald-700' : 'bg-amber-50 text-amber-700'"
            >
              <template v-if="memberInfo.vipActive">
                {{ memberInfo.vipExpireTime ? `${TEXT.VIP_VALID_UNTIL} ${formatDate(memberInfo.vipExpireTime, '--')}` : '永久会员' }}
              </template>
              <template v-else>
                {{ TEXT.VIP_INACTIVE_USER }}
              </template>
            </p>
          </div>

          <div class="flex flex-wrap items-center gap-2">
            <button
              type="button"
              class="rounded-lg bg-slate-200 px-3 py-2 text-sm font-medium text-slate-700 transition hover:bg-slate-300"
              @click="goMyOrders"
            >
              {{ TEXT.MY_ORDERS }}
            </button>
            <button
              type="button"
              class="rounded-lg bg-slate-200 px-3 py-2 text-sm font-medium text-slate-700 transition hover:bg-slate-300"
              @click="goPointsLogs"
            >
              {{ TEXT.POINTS_LOGS }}
            </button>
            <button
              v-if="isActiveVip && !showPurchaseArea"
              type="button"
              class="rounded-lg bg-blue-600 px-3 py-2 text-sm font-medium text-white transition hover:bg-blue-700"
              @click="showPurchaseArea = true"
            >
              续费会员
            </button>
            <span
              class="inline-flex items-center gap-2 rounded-full px-3 py-1 text-sm font-medium"
              :class="isVipUser ? 'bg-blue-50 text-blue-700' : 'bg-slate-100 text-slate-600'"
            >
              <ShieldCheckIcon class="h-4 w-4" />
              {{ isVipUser ? TEXT.VIP_USER : TEXT.NORMAL_USER }}
            </span>
          </div>
        </div>

        <div class="mt-6 grid gap-4 sm:grid-cols-4">
          <div class="rounded-xl border border-slate-200 bg-slate-50 p-4">
            <p class="text-xs text-slate-500">{{ TEXT.MEMBER_STATUS }}</p>
            <p class="mt-2 text-lg font-semibold text-slate-900">{{ memberStatusText }}</p>
          </div>
          <div class="rounded-xl border border-slate-200 bg-slate-50 p-4">
            <p class="text-xs text-slate-500">{{ TEXT.EXPIRE_TIME }}</p>
            <p class="mt-2 text-lg font-semibold text-slate-900">{{ vipExpireDisplay }}</p>
          </div>
          <div class="rounded-xl border border-slate-200 bg-slate-50 p-4">
            <p class="text-xs text-slate-500">{{ TEXT.POINTS_BALANCE }}</p>
            <p class="mt-2 text-lg font-semibold text-slate-900">{{ memberInfo.pointsBalance || 0 }}</p>
          </div>
          <div class="rounded-xl border border-slate-200 bg-slate-50 p-4">
            <p class="text-xs text-slate-500">{{ TEXT.PAID_ORDERS }}</p>
            <p class="mt-2 text-lg font-semibold text-slate-900">{{ orderSummary.paidCount }}</p>
            <p class="mt-1 text-xs text-slate-500">{{ TEXT.LATEST_OPEN }}{{ formatDate(orderSummary.latestPaidTime, '--') }}</p>
          </div>
        </div>
      </div>

      <div
        v-if="showPurchaseArea"
        class="mt-6 rounded-2xl bg-white p-6 shadow-sm ring-1 ring-slate-100"
      >
        <div class="flex items-center justify-between gap-2">
          <div class="flex items-center gap-2">
            <BanknotesIcon class="h-5 w-5 text-amber-600" />
            <h2 class="text-lg font-semibold text-slate-900">{{ TEXT.PLANS_TITLE }}</h2>
          </div>
          <button
            v-if="isActiveVip"
            type="button"
            class="inline-flex items-center rounded-full border border-slate-200 px-2 py-1 text-xs text-slate-500 hover:bg-slate-50"
            @click="showPurchaseArea = false"
          >
            <XMarkIcon class="h-4 w-4 mr-1" />
            收起
          </button>
        </div>
        <div class="mt-4 grid gap-4 md:grid-cols-3">
          <button
            v-for="plan in displayPlans"
            :key="plan.id || plan.code"
            type="button"
            :disabled="plan.disabled"
            @click="selectPlan(plan)"
            class="group rounded-xl border p-4 text-left transition"
            :class="[
              plan.disabled
                ? 'cursor-not-allowed border-slate-200 bg-slate-50 text-slate-400'
                : selectedPlanId === plan.id
                  ? 'border-blue-500 bg-blue-50 shadow-sm'
                  : 'border-slate-200 bg-white hover:border-blue-300'
            ]"
          >
            <div class="flex items-center justify-between">
              <p class="text-base font-semibold">{{ plan.name }}</p>
              <CheckCircleIcon v-if="selectedPlanId === plan.id" class="h-5 w-5 text-blue-600" />
            </div>
            <p class="mt-2 text-sm">{{ plan.durationText }}</p>
            <p class="mt-3 text-2xl font-bold">{{ TEXT.CURRENCY_SYMBOL }}{{ plan.priceYuan }}</p>
            <p class="mt-1 text-xs">{{ TEXT.BONUS_POINTS_PREFIX }}{{ plan.bonusPoints }}</p>
          </button>
        </div>

        <div class="mt-4 rounded-xl border border-amber-200 bg-amber-50 px-4 py-3">
          <p class="text-sm font-medium text-amber-700">{{ TEXT.BONUS_TIP_TITLE }}</p>
          <p class="mt-1 text-sm text-amber-700">{{ bonusPointsTip }}</p>
        </div>
      </div>

      <div class="mt-6">
        <div v-if="showPurchaseArea" class="grid gap-6 lg:grid-cols-2">
          <div class="rounded-2xl bg-white p-6 shadow-sm ring-1 ring-slate-100">
            <div class="flex items-center gap-2">
              <SparklesIcon class="h-5 w-5 text-violet-600" />
              <h2 class="text-lg font-semibold text-slate-900">{{ privilegeConfig.title }}</h2>
            </div>
            <p class="mt-1 text-sm text-slate-500">{{ privilegeConfig.subtitle }}</p>
            <ul class="mt-4 space-y-2">
              <li v-for="item in privilegeConfig.items" :key="item" class="flex items-center gap-2 text-sm text-slate-700">
                <CheckCircleIcon class="h-4 w-4 text-emerald-600" />
                <span>{{ item }}</span>
              </li>
            </ul>
          </div>

          <div class="rounded-2xl bg-white p-6 shadow-sm ring-1 ring-slate-100">
            <div class="flex items-center gap-2">
              <CreditCardIcon class="h-5 w-5 text-blue-600" />
              <h2 class="text-lg font-semibold text-slate-900">{{ TEXT.PAYMENT_TITLE }}</h2>
            </div>
            <div class="mt-4 grid gap-3 sm:grid-cols-2">
              <div
                v-for="channel in paymentChannels"
                :key="channel.key"
                class="rounded-xl border border-slate-200 bg-slate-50 p-4"
              >
                <div class="flex items-center gap-2">
                  <img :src="channel.icon" :alt="channel.label" class="h-5 w-5" />
                  <p class="text-sm font-semibold text-slate-900">{{ channel.label }}</p>
                </div>
                <p class="mt-2 text-xs text-slate-500">{{ channel.tip }}</p>
                <button
                  type="button"
                  class="mt-3 w-full rounded-lg px-3 py-2 text-sm font-medium transition"
                  :class="channel.disabled ? 'cursor-not-allowed bg-slate-200 text-slate-500' : 'bg-blue-600 text-white hover:bg-blue-700'"
                  :disabled="channel.disabled || payBusy"
                  @click="onPay(channel)"
                >
                  {{ payBusy && channel.key === 'alipay' ? TEXT.PAY_REDIRECTING : channel.buttonText }}
                </button>
              </div>
            </div>
          </div>
        </div>

        <div v-else class="rounded-2xl bg-white p-6 shadow-sm ring-1 ring-slate-100">
          <div class="flex items-center gap-2">
            <SparklesIcon class="h-5 w-5 text-violet-600" />
            <h2 class="text-lg font-semibold text-slate-900">{{ privilegeConfig.title }}</h2>
          </div>
          <p class="mt-1 text-sm text-slate-500">{{ privilegeConfig.subtitle }}</p>
          <ul class="mt-4 space-y-2">
            <li v-for="item in privilegeConfig.items" :key="item" class="flex items-center gap-2 text-sm text-slate-700">
              <CheckCircleIcon class="h-4 w-4 text-emerald-600" />
              <span>{{ item }}</span>
            </li>
          </ul>
        </div>
      </div>
    </div>

    <div
      v-if="openingAlipay"
      class="fixed inset-0 z-[1100] flex items-center justify-center bg-slate-900/45 px-4"
    >
      <div class="w-full max-w-md rounded-2xl bg-white p-6 shadow-xl ring-1 ring-slate-200">
        <h3 class="text-base font-semibold text-slate-900">
          {{ TEXT.ALIPAY_OPENING_TITLE }}
        </h3>
        <p class="mt-2 text-sm text-slate-600">
          {{ openTimeout ? TEXT.ALIPAY_OPEN_TIMEOUT_TIP : TEXT.ALIPAY_OPENING_TIP }}
        </p>
        <div v-if="openTimeout" class="mt-5 flex justify-end">
          <button
            type="button"
            class="rounded-lg bg-slate-200 px-4 py-2 text-sm font-medium text-slate-700 transition hover:bg-slate-300"
            @click="onManualCloseOpening"
          >
            {{ TEXT.MANUAL_CLOSE }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  BanknotesIcon,
  CheckCircleIcon,
  CreditCardIcon,
  ShieldCheckIcon,
  SparklesIcon,
  XMarkIcon
} from '@heroicons/vue/24/outline'
import {
  createMemberOrder,
  fetchMemberMe,
  reportMemberOrderTimeout,
  fetchMemberPlans,
  fetchMyMemberOrders,
  fetchPortalMemberConfig
} from '@/api/memberApi'
import alipayIcon from '@/assets/icons/alipay.svg'
import wechatPayIcon from '@/assets/icons/wechat-pay.svg'

const TEXT = {
  TITLE: '\u4F1A\u5458\u4E2D\u5FC3',
  SUBTITLE: '\u67E5\u770B\u4F1A\u5458\u72B6\u6001\u3001\u6743\u76CA\u8BF4\u660E\u5E76\u5B8C\u6210\u4F1A\u5458\u8D2D\u4E70',
  MY_ORDERS: '\u6211\u7684\u4F1A\u5458\u8BA2\u5355',
  POINTS_LOGS: '\u70B9\u6570\u8BB0\u5F55',
  VIP_USER: 'VIP \u7528\u6237',
  NORMAL_USER: '\u666E\u901A\u7528\u6237',
  VIP_VALID: '\u4F1A\u5458\u6709\u6548',
  VIP_EXPIRED: '\u4F1A\u5458\u5DF2\u8FC7\u671F',
  VIP_VALID_UNTIL: '\u4F1A\u5458\u6709\u6548\u671F\u81F3',
  VIP_INACTIVE_USER: 'VIP \u7528\u6237\uFF08\u5F53\u524D\u672A\u5728\u6709\u6548\u671F\uFF09',
  MEMBER_STATUS: '\u4F1A\u5458\u72B6\u6001',
  EXPIRE_TIME: '\u5230\u671F\u65F6\u95F4',
  POINTS_BALANCE: '\u5F53\u524D\u70B9\u6570\u4F59\u989D',
  PAID_ORDERS: '\u5DF2\u652F\u4ED8\u8BA2\u5355',
  LATEST_OPEN: '\u6700\u8FD1\u5F00\u901A\uFF1A',
  PLANS_TITLE: '\u4F1A\u5458\u5957\u9910',
  BONUS_POINTS_PREFIX: '\u8D60\u9001\u70B9\u6570\uFF1A',
  BONUS_TIP_TITLE: '\u8D60\u9001\u70B9\u6570\u8BF4\u660E',
  PAYMENT_TITLE: '\u652F\u4ED8\u65B9\u5F0F',
  CURRENCY_SYMBOL: '\u00A5',
  PAY_REDIRECTING: '\u8DF3\u8F6C\u652F\u4ED8\u4E2D...',
  ALIPAY_OPENING_TITLE: '\u6B63\u5728\u6253\u5F00\u652F\u4ED8\u5B9D\u652F\u4ED8',
  ALIPAY_OPENING_TIP: '\u8BF7\u7A0D\u540E\uFF0C\u6B63\u5728\u4E3A\u4F60\u6253\u5F00\u652F\u4ED8\u9875\u9762...',
  ALIPAY_OPEN_TIMEOUT_TIP: '\u6253\u5F00\u652F\u4ED8\u9875\u9762\u8D85\u65F6\u3002\u4F60\u53EF\u4EE5\u624B\u52A8\u5173\u95ED\u540E\u91CD\u8BD5\uFF0C\u7CFB\u7EDF\u5DF2\u4E0A\u62A5\u8D85\u65F6\u5F02\u5E38\u3002',
  MANUAL_CLOSE: '\u624B\u52A8\u5173\u95ED',
  MEMBER_DATA_FAILED: '\u4F1A\u5458\u6570\u636E\u52A0\u8F7D\u5931\u8D25',
  REQUEST_FAILED: '\u8BF7\u6C42\u5931\u8D25',
  PAY_FORM_FAILED: '\u652F\u4ED8\u8868\u5355\u751F\u6210\u5931\u8D25',
  CHANNEL_CLOSED: '\u8BE5\u652F\u4ED8\u65B9\u5F0F\u6682\u672A\u5F00\u653E',
  PLAN_REQUIRED: '\u8BF7\u5148\u9009\u62E9\u4F1A\u5458\u5957\u9910',
  CREATE_ORDER_FAILED: '\u521B\u5EFA\u652F\u4ED8\u8BA2\u5355\u5931\u8D25',
  DATE_FALLBACK: '\u672A\u5F00\u901A',
  PLAN_PLACEHOLDER: '\u5957\u9910\u5F85\u914D\u7F6E',
  BONUS_TIP_TEMPLATE_PREFIX: '\u5F53\u524D\u9009\u4E2D\u5957\u9910\u652F\u4ED8\u6210\u529F\u540E\u5C06\u8D60\u9001 ',
  BONUS_TIP_TEMPLATE_SUFFIX: ' \u70B9\uFF0C\u8D60\u9001\u70B9\u6570\u4F1A\u4E0E\u4F1A\u5458\u6743\u76CA\u4E00\u5E76\u5230\u8D26\u3002',
  BONUS_TIP_DEFAULT: '\u5F00\u901A\u4F1A\u5458\u540E\u5C06\u6839\u636E\u5957\u9910\u89C4\u5219\u8D60\u9001\u70B9\u6570\uFF0C\u70B9\u6570\u53D8\u5316\u53EF\u5728\u201C\u70B9\u6570\u8BB0\u5F55\u201D\u4E2D\u67E5\u770B\u3002',
  MONTH_CARD: '\u6708\u5361 \u00B7 30\u5929',
  SEASON_CARD: '\u5B63\u5361 \u00B7 90\u5929',
  YEAR_CARD: '\u5E74\u5361 \u00B7 365\u5929',
  DAY_SUFFIX: '\u5929',
  ALIPAY_LABEL: '\u652F\u4ED8\u5B9D',
  ALIPAY_TIP: '\u63A8\u8350\u4F7F\u7528\u652F\u4ED8\u5B9D\u5B8C\u6210\u652F\u4ED8',
  WECHAT_LABEL: '\u5FAE\u4FE1\u652F\u4ED8',
  WECHAT_TIP: '\u656C\u8BF7\u671F\u5F85',
  NOT_OPEN: '\u6682\u672A\u5F00\u653E',
  ALIPAY_BUY: '\u652F\u4ED8\u5B9D\u5F00\u901A',
  WECHAT_BUY: '\u5FAE\u4FE1\u5F00\u901A',
  COMING_SOON: '\u656C\u8BF7\u671F\u5F85',
  PRIVILEGE_TITLE: '\u4F1A\u5458\u6743\u76CA',
  PRIVILEGE_SUBTITLE: '\u5F00\u901A\u4F1A\u5458\u540E\u53EF\u89E3\u9501\u4EE5\u4E0B\u6743\u76CA',
  PRIVILEGE_ITEM_1: '\u514D\u5E7F\u544A',
  PRIVILEGE_ITEM_2: '\u4F1A\u5458\u6807\u8BC6',
  PRIVILEGE_ITEM_3: '\u4F1A\u5458\u4E13\u4EAB\u5185\u5BB9',
  PRIVILEGE_ITEM_4: '\u5F00\u901A\u8D60\u9001\u70B9\u6570'
}

const router = useRouter()
const planList = ref([])
const selectedPlanId = ref(null)
const paySubmitting = ref(false)
const openingAlipay = ref(false)
const openTimeout = ref(false)
const openingOrderNo = ref('')
const timeoutReported = ref(false)
const pageLeaving = ref(false)
let openTimer = null
const ALIPAY_OPEN_TIMEOUT_MS = 10000

const memberInfo = ref({
  vip: 0,
  vipActive: false,
  vipExpireTime: null,
  pointsBalance: 0
})

const orderSummary = ref({
  paidCount: 0,
  latestPaidTime: null
})

const portalConfig = ref({
  memberPrivilegeConfig: null,
  paymentChannelConfig: null
})

const defaultPrivilegeConfig = {
  title: TEXT.PRIVILEGE_TITLE,
  subtitle: TEXT.PRIVILEGE_SUBTITLE,
  items: [TEXT.PRIVILEGE_ITEM_1, TEXT.PRIVILEGE_ITEM_2, TEXT.PRIVILEGE_ITEM_3, TEXT.PRIVILEGE_ITEM_4]
}

const defaultPaymentConfig = {
  alipay: { label: TEXT.ALIPAY_LABEL, enabled: true, available: true, tip: TEXT.ALIPAY_TIP },
  wechat: { label: TEXT.WECHAT_LABEL, enabled: false, available: false, tip: TEXT.WECHAT_TIP }
}

const isVipUser = computed(() => Number(memberInfo.value.vip) === 1)

const memberStatusText = computed(() => {
  if (!isVipUser.value) {
    return TEXT.NORMAL_USER
  }
  return memberInfo.value.vipActive ? TEXT.VIP_VALID : TEXT.VIP_EXPIRED
})

const vipExpireDisplay = computed(() => {
  if (!isVipUser.value) {
    return TEXT.DATE_FALLBACK
  }
  if (!memberInfo.value.vipExpireTime) {
    return '永久会员'
  }
  return formatDate(memberInfo.value.vipExpireTime, '永久会员')
})

const isActiveVip = computed(() => isVipUser.value && !!memberInfo.value.vipActive)
const showPurchaseArea = ref(false)
const payBusy = computed(() => paySubmitting.value || openingAlipay.value)

const privilegeConfig = computed(() => {
  const conf = portalConfig.value?.memberPrivilegeConfig || {}
  return {
    title: conf.title || defaultPrivilegeConfig.title,
    subtitle: conf.subtitle || defaultPrivilegeConfig.subtitle,
    items: Array.isArray(conf.items) && conf.items.length ? conf.items : defaultPrivilegeConfig.items
  }
})

const paymentChannels = computed(() => {
  const conf = portalConfig.value?.paymentChannelConfig || defaultPaymentConfig
  const alipay = conf.alipay || defaultPaymentConfig.alipay
  const wechat = conf.wechat || defaultPaymentConfig.wechat
  const wechatEnabled = Boolean(wechat.enabled && wechat.available)

  return [
    {
      key: 'alipay',
      icon: alipayIcon,
      label: alipay.label || TEXT.ALIPAY_LABEL,
      tip: alipay.tip || TEXT.ALIPAY_TIP,
      disabled: !alipay.enabled || !alipay.available,
      buttonText: (!alipay.enabled || !alipay.available) ? TEXT.NOT_OPEN : TEXT.ALIPAY_BUY
    },
    {
      key: 'wechat',
      icon: wechatPayIcon,
      label: wechat.label || TEXT.WECHAT_LABEL,
      tip: wechatEnabled ? (wechat.tip || TEXT.COMING_SOON) : TEXT.COMING_SOON,
      disabled: !wechatEnabled,
      buttonText: wechatEnabled ? TEXT.WECHAT_BUY : TEXT.COMING_SOON
    }
  ]
})

const selectedPlan = computed(() => {
  return (planList.value || []).find((item) => item.id === selectedPlanId.value) || null
})

const bonusPointsTip = computed(() => {
  if (selectedPlan.value) {
    return `${TEXT.BONUS_TIP_TEMPLATE_PREFIX}${selectedPlan.value.bonusPoints || 0}${TEXT.BONUS_TIP_TEMPLATE_SUFFIX}`
  }
  return TEXT.BONUS_TIP_DEFAULT
})

const displayPlans = computed(() => {
  const mapped = (planList.value || []).slice(0, 3).map((plan) => ({
    ...plan,
    durationText: formatDuration(plan.durationDays),
    priceYuan: ((plan.priceCent || 0) / 100).toFixed(2),
    bonusPoints: plan.bonusPoints || 0,
    disabled: false
  }))

  while (mapped.length < 3) {
    mapped.push({
      id: `placeholder-${mapped.length}`,
      code: `placeholder-${mapped.length}`,
      name: TEXT.PLAN_PLACEHOLDER,
      durationText: '--',
      priceYuan: '--',
      bonusPoints: 0,
      disabled: true
    })
  }
  return mapped
})

function formatDuration(days) {
  if (days === 30) return TEXT.MONTH_CARD
  if (days === 90) return TEXT.SEASON_CARD
  if (days === 365) return TEXT.YEAR_CARD
  return `${days || 0}${TEXT.DAY_SUFFIX}`
}

function formatDate(value, fallback = TEXT.DATE_FALLBACK) {
  if (!value) return fallback
  return String(value).replace('T', ' ').slice(0, 19)
}

function unwrapResult(resp) {
  const body = resp?.data ?? resp ?? {}
  if (Object.prototype.hasOwnProperty.call(body, 'code')) {
    if (body.code !== 200) {
      throw new Error(body.message || TEXT.REQUEST_FAILED)
    }
    return body.data
  }
  return body
}

function goMyOrders() {
  router.push({ name: 'MyMembershipOrders' })
}

function goPointsLogs() {
  router.push({ name: 'MyPointsLogs' })
}

function selectPlan(plan) {
  if (!plan || plan.disabled) return
  selectedPlanId.value = plan.id
}

function submitPayForm(htmlForm) {
  const containerId = '__alipay_form_container__'
  let container = document.getElementById(containerId)
  if (!container) {
    container = document.createElement('div')
    container.id = containerId
    container.style.display = 'none'
    document.body.appendChild(container)
  }
  container.innerHTML = htmlForm
  const form = container.querySelector('form')
  if (!form) {
    throw new Error(TEXT.PAY_FORM_FAILED)
  }
  form.submit()
}

function clearOpenTimer() {
  if (openTimer) {
    window.clearTimeout(openTimer)
    openTimer = null
  }
}

function handlePageBeforeUnload() {
  pageLeaving.value = true
  clearOpenTimer()
}

function clearOpeningState() {
  clearOpenTimer()
  openingAlipay.value = false
  openTimeout.value = false
  openingOrderNo.value = ''
  timeoutReported.value = false
  window.removeEventListener('beforeunload', handlePageBeforeUnload)
}

async function reportOpenTimeoutIfNeeded(orderNo) {
  if (timeoutReported.value || !orderNo) return
  timeoutReported.value = true
  try {
    await reportMemberOrderTimeout(orderNo, {
      reason: 'OPEN_ALIPAY_PAGE_TIMEOUT',
      timeoutMs: ALIPAY_OPEN_TIMEOUT_MS
    })
  } catch (_) {
    // ignore report error
  }
}

function startOpenGuard(orderNo) {
  pageLeaving.value = false
  openingAlipay.value = true
  openTimeout.value = false
  openingOrderNo.value = String(orderNo || '')
  timeoutReported.value = false
  window.addEventListener('beforeunload', handlePageBeforeUnload)
  clearOpenTimer()

  openTimer = window.setTimeout(async () => {
    if (pageLeaving.value) return
    openTimeout.value = true
    paySubmitting.value = false
    await reportOpenTimeoutIfNeeded(openingOrderNo.value)
  }, ALIPAY_OPEN_TIMEOUT_MS)
}

function onManualCloseOpening() {
  clearOpeningState()
  paySubmitting.value = false
}

function openAlipayFormWithGuard(htmlForm, orderNo) {
  startOpenGuard(orderNo)
  try {
    submitPayForm(htmlForm)
  } catch (error) {
    clearOpeningState()
    throw error
  }
}

async function onPay(channel) {
  if (!channel) return

  if (channel.key === 'wechat') {
    router.push({ name: 'WechatPayComingSoon' })
    return
  }

  if (channel.disabled) {
    ElMessage.info(TEXT.CHANNEL_CLOSED)
    return
  }

  if (!selectedPlan.value || selectedPlan.value.disabled) {
    ElMessage.warning(TEXT.PLAN_REQUIRED)
    return
  }

  if (payBusy.value) return
  paySubmitting.value = true
  let openedAlipay = false
  try {
    const resp = await createMemberOrder({
      planId: selectedPlan.value.id,
      channel: 'ALIPAY'
    })
    const data = unwrapResult(resp) || {}
    if (!data.htmlForm) {
      throw new Error(TEXT.PAY_FORM_FAILED)
    }
    if (data.orderNo) {
      sessionStorage.setItem('latestVipOrderNo', data.orderNo)
    }
    openAlipayFormWithGuard(data.htmlForm, data.orderNo || '')
    openedAlipay = true
  } catch (error) {
    ElMessage.error(error?.message || TEXT.CREATE_ORDER_FAILED)
  } finally {
    if (!openedAlipay) {
      paySubmitting.value = false
    }
  }
}

async function initData() {
  try {
    const [meResult, plansResult, configResult, orderResult] = await Promise.allSettled([
      fetchMemberMe(),
      fetchMemberPlans(),
      fetchPortalMemberConfig(),
      fetchMyMemberOrders({ page: 1, size: 1, payStatus: 1 })
    ])

    if (meResult.status !== 'fulfilled' || plansResult.status !== 'fulfilled') {
      throw new Error(TEXT.MEMBER_DATA_FAILED)
    }

    memberInfo.value = {
      ...memberInfo.value,
      ...(unwrapResult(meResult.value) || {})
    }

    const plans = unwrapResult(plansResult.value) || []
    planList.value = Array.isArray(plans) ? plans : []
    if (planList.value.length > 0) {
      selectedPlanId.value = planList.value[0].id
    }

    const configData = configResult.status === 'fulfilled'
      ? (unwrapResult(configResult.value) || {})
      : {}
    portalConfig.value = {
      memberPrivilegeConfig: configData.memberPrivilegeConfig || defaultPrivilegeConfig,
      paymentChannelConfig: configData.paymentChannelConfig || defaultPaymentConfig
    }

    const orderData = orderResult.status === 'fulfilled'
      ? (unwrapResult(orderResult.value) || {})
      : {}
    const orderList = Array.isArray(orderData.records) ? orderData.records : []
    orderSummary.value = {
      paidCount: Number(orderData.total || 0),
      latestPaidTime: orderList.length ? orderList[0].notifyTime : null
    }

    // 已经是生效中的会员时，默认收起购买区域；否则展开方便开通/续费
    showPurchaseArea.value = !isActiveVip.value
  } catch (error) {
    ElMessage.error(error?.message || TEXT.MEMBER_DATA_FAILED)
  }
}

onMounted(() => {
  initData()
})

onBeforeUnmount(() => {
  clearOpeningState()
})
</script>
