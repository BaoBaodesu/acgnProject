<template>
  <div class="min-h-screen bg-slate-50 py-8">
    <div class="mx-auto w-full max-w-6xl px-4 sm:px-6 lg:px-8">
      <div class="rounded-2xl bg-white p-6 shadow-sm ring-1 ring-slate-100">
        <div class="flex flex-wrap items-center justify-between gap-3">
          <div class="flex items-center gap-2">
            <CircleStackIcon class="h-6 w-6 text-emerald-600" />
            <div>
              <h1 class="text-2xl font-bold text-slate-900">点数变更记录</h1>
              <p class="text-sm text-slate-500">首版仅展示会员开通赠送点数流水</p>
            </div>
          </div>
          <div class="flex items-center gap-2">
            <button
              type="button"
              class="rounded-lg bg-slate-200 px-4 py-2 text-sm font-medium text-slate-700 transition hover:bg-slate-300"
              @click="goMemberCenter"
            >
              返回会员中心
            </button>
            <button
              type="button"
              class="rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white transition hover:bg-blue-700"
              @click="loadLogs"
            >
              刷新
            </button>
          </div>
        </div>

        <div class="mt-5 rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-700">
          点数仅用于站内权益展示与互动，本页为只读记录，不支持充值或扣减操作。
        </div>

        <div class="mt-5 overflow-x-auto">
          <table class="min-w-full divide-y divide-slate-200">
            <thead class="bg-slate-50">
              <tr>
                <th class="px-4 py-3 text-left text-xs font-semibold uppercase tracking-wide text-slate-500">时间</th>
                <th class="px-4 py-3 text-left text-xs font-semibold uppercase tracking-wide text-slate-500">类型</th>
                <th class="px-4 py-3 text-left text-xs font-semibold uppercase tracking-wide text-slate-500">变更点数</th>
                <th class="px-4 py-3 text-left text-xs font-semibold uppercase tracking-wide text-slate-500">变更后余额</th>
                <th class="px-4 py-3 text-left text-xs font-semibold uppercase tracking-wide text-slate-500">关联订单</th>
                <th class="px-4 py-3 text-left text-xs font-semibold uppercase tracking-wide text-slate-500">备注</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-slate-100 bg-white">
              <tr v-for="row in records" :key="row.id">
                <td class="whitespace-nowrap px-4 py-3 text-sm text-slate-700">{{ formatDate(row.createTime) }}</td>
                <td class="whitespace-nowrap px-4 py-3 text-sm text-slate-700">{{ row.changeTypeText || row.changeType || '--' }}</td>
                <td class="whitespace-nowrap px-4 py-3 text-sm font-semibold text-emerald-700">+{{ Number(row.changePoints || 0) }}</td>
                <td class="whitespace-nowrap px-4 py-3 text-sm text-slate-700">{{ Number(row.balanceAfter || 0) }}</td>
                <td class="whitespace-nowrap px-4 py-3 font-mono text-xs text-slate-700">{{ row.refOrderNo || '--' }}</td>
                <td class="px-4 py-3 text-sm text-slate-700">{{ row.remark || '--' }}</td>
              </tr>
              <tr v-if="!loading && records.length === 0">
                <td colspan="6" class="px-4 py-10 text-center text-sm text-slate-500">暂无点数记录</td>
              </tr>
            </tbody>
          </table>
        </div>

        <div class="mt-5 flex justify-end">
          <el-pagination
            background
            layout="total, sizes, prev, pager, next"
            :current-page="Number(query.page)"
            :page-size="Number(query.size)"
            :page-sizes="[10, 20, 50]"
            :total="Number(total)"
            @size-change="handleSizeChange"
            @current-change="handlePageChange"
          />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { CircleStackIcon } from '@heroicons/vue/24/outline'
import { fetchMemberPointsLogs } from '@/api/memberApi'

const router = useRouter()
const loading = ref(false)
const records = ref([])
const total = ref(0)

const query = reactive({
  page: 1,
  size: 10
})

const requestParams = computed(() => ({
  page: Number(query.page),
  size: Number(query.size),
  changeType: 'BONUS'
}))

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

function formatDate(value) {
  if (!value) return '--'
  return String(value).replace('T', ' ').slice(0, 19)
}

function goMemberCenter() {
  router.push({ name: 'MembershipCenter' })
}

function handlePageChange(page) {
  query.page = Number(page || 1)
  loadLogs()
}

function handleSizeChange(size) {
  query.size = Number(size || 10)
  query.page = 1
  loadLogs()
}

async function loadLogs() {
  loading.value = true
  try {
    const resp = await fetchMemberPointsLogs(requestParams.value)
    const pageData = unwrapResult(resp) || {}
    records.value = Array.isArray(pageData.records) ? pageData.records : []
    total.value = Number(pageData.total || 0)
  } catch (error) {
    ElMessage.error(error?.message || '点数记录加载失败')
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  loadLogs()
})
</script>
