<template>
  <div class="min-h-screen bg-slate-50 py-12">
    <div class="mx-auto w-full max-w-3xl px-4 sm:px-6 lg:px-8">
      <div class="rounded-2xl bg-white p-10 text-center shadow-sm ring-1 ring-slate-100">
        <div class="mx-auto flex h-16 w-16 items-center justify-center rounded-full bg-emerald-50">
          <QrCodeIcon class="h-8 w-8 text-emerald-600" />
        </div>
        <h1 class="mt-6 text-3xl font-bold text-slate-900">微信支付敬请期待</h1>
        <p class="mt-3 text-sm text-slate-500">
          当前版本仅接入支付宝沙箱支付。微信支付入口已预留，后续版本将开放。
        </p>

        <div class="mt-8 rounded-xl border border-slate-200 bg-slate-50 p-4 text-left text-sm text-slate-600">
          你可以先选择支付宝完成会员开通，支付成功后会员有效期与赠送点数会自动到账。
        </div>

        <button
          type="button"
          class="mt-8 rounded-lg bg-blue-600 px-5 py-2.5 text-sm font-medium text-white transition hover:bg-blue-700"
          @click="goBack"
        >
          返回会员中心
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'
import { QrCodeIcon } from '@heroicons/vue/24/outline'

const router = useRouter()

function goBack() {
  router.push({ name: 'MembershipCenter' })
}
</script>
