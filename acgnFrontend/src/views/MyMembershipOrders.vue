<template>
  <div class="min-h-screen bg-slate-50 py-8">
    <div class="mx-auto w-full max-w-6xl px-4 sm:px-6 lg:px-8">
      <div class="rounded-2xl bg-white p-6 shadow-sm ring-1 ring-slate-100">
        <div class="flex flex-wrap items-center justify-between gap-3">
          <div class="flex items-center gap-2">
            <DocumentTextIcon class="h-6 w-6 text-blue-600" />
            <div>
              <h1 class="text-2xl font-bold text-slate-900">我的会员订单</h1>
              <p class="text-sm text-slate-500">仅展示当前账号的会员购买订单</p>
            </div>
          </div>
          <div class="flex gap-2">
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
              @click="refreshList"
            >
              刷新
            </button>
          </div>
        </div>

        <div class="mt-5 flex flex-wrap items-center gap-3">
          <label class="text-sm text-slate-600">状态筛选</label>
          <select
            v-model="query.payStatus"
            class="rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm text-slate-700 outline-none ring-blue-500 focus:ring-2"
            @change="handleFilterChange"
          >
            <option value="">全部</option>
            <option value="0">待支付</option>
            <option value="1">已支付</option>
            <option value="2">已关闭</option>
            <option value="3">支付失败</option>
          </select>
        </div>

        <div class="mt-5 overflow-x-auto">
          <table class="min-w-full divide-y divide-slate-200">
            <thead class="bg-slate-50">
              <tr>
                <th class="px-4 py-3 text-left text-xs font-semibold uppercase tracking-wide text-slate-500">订单号</th>
                <th class="px-4 py-3 text-left text-xs font-semibold uppercase tracking-wide text-slate-500">套餐</th>
                <th class="px-4 py-3 text-left text-xs font-semibold uppercase tracking-wide text-slate-500">金额</th>
                <th class="px-4 py-3 text-left text-xs font-semibold uppercase tracking-wide text-slate-500">渠道</th>
                <th class="px-4 py-3 text-left text-xs font-semibold uppercase tracking-wide text-slate-500">状态</th>
                <th class="px-4 py-3 text-left text-xs font-semibold uppercase tracking-wide text-slate-500">创建时间</th>
                <th class="px-4 py-3 text-left text-xs font-semibold uppercase tracking-wide text-slate-500">操作</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-slate-100 bg-white">
              <tr v-for="row in records" :key="row.orderNo">
                <td class="whitespace-nowrap px-4 py-3 font-mono text-xs text-slate-700">{{ row.orderNo }}</td>
                <td class="whitespace-nowrap px-4 py-3 text-sm text-slate-700">{{ row.planName || '--' }}</td>
                <td class="whitespace-nowrap px-4 py-3 text-sm text-slate-700">¥{{ centToYuan(row.amountCent) }}</td>
                <td class="whitespace-nowrap px-4 py-3 text-sm text-slate-700">{{ row.payChannel || '--' }}</td>
                <td class="whitespace-nowrap px-4 py-3">
                  <span class="rounded-full px-2 py-1 text-xs font-semibold" :class="statusClass(row.payStatus)">
                    {{ statusText(row) }}
                  </span>
                </td>
                <td class="whitespace-nowrap px-4 py-3 text-sm text-slate-700">{{ formatDate(row.createTime) }}</td>
                <td class="whitespace-nowrap px-4 py-3 text-sm">
                  <div class="flex items-center gap-3">
                    <button class="text-blue-600 hover:text-blue-700" @click="openDetail(row)">查看详情</button>
                    <button
                      v-if="canManualCancel(row)"
                      class="text-rose-600 hover:text-rose-700 disabled:cursor-not-allowed disabled:text-slate-400"
                      :disabled="cancellingOrderNo === row.orderNo"
                      @click="manualCancelOrder(row)"
                    >
                      {{ cancellingOrderNo === row.orderNo ? '取消中...' : '取消订单' }}
                    </button>
                  </div>
                </td>
              </tr>
              <tr v-if="!loading && records.length === 0">
                <td colspan="7" class="px-4 py-10 text-center text-sm text-slate-500">暂无订单记录</td>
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

    <el-dialog v-model="detailVisible" title="订单详情" width="620px">
      <template v-if="detailRow">
        <div class="space-y-3 text-sm text-slate-700">
          <div class="grid grid-cols-2 gap-3">
            <div><span class="text-slate-500">订单号：</span>{{ detailRow.orderNo }}</div>
            <div><span class="text-slate-500">支付状态：</span>{{ statusText(detailRow) }}</div>
            <div><span class="text-slate-500">套餐名称：</span>{{ detailRow.planName || '--' }}</div>
            <div><span class="text-slate-500">支付渠道：</span>{{ detailRow.payChannel || '--' }}</div>
            <div><span class="text-slate-500">订单金额：</span>¥{{ centToYuan(detailRow.amountCent) }}</div>
            <div><span class="text-slate-500">创建时间：</span>{{ formatDate(detailRow.createTime) }}</div>
            <div class="col-span-2"><span class="text-slate-500">通知时间：</span>{{ formatDate(detailRow.notifyTime) }}</div>
          </div>
          <div
            v-if="Number(detailRow.payStatus) === 0 && isLongPending(detailRow)"
            class="rounded-lg border border-amber-200 bg-amber-50 px-3 py-2 text-amber-700"
          >
            该订单长时间处于待支付状态，系统会在下单后1小时自动关闭，也可手动取消后重新发起购买。
          </div>
        </div>
      </template>
      <template #footer>
        <div class="flex justify-end gap-2">
          <el-button
            v-if="detailRow && canManualCancel(detailRow)"
            type="danger"
            plain
            :loading="cancellingOrderNo === detailRow.orderNo"
            @click="manualCancelOrder(detailRow)"
          >
            取消订单
          </el-button>
          <el-button @click="detailVisible = false">关闭</el-button>
          <el-button type="primary" @click="goMemberCenter">去会员中心</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { DocumentTextIcon } from '@heroicons/vue/24/outline'
import { cancelMemberOrder, fetchMyMemberOrders } from '@/api/memberApi'

const router = useRouter()

const loading = ref(false)
const records = ref([])
const total = ref(0)
const detailVisible = ref(false)
const detailRow = ref(null)
const cancellingOrderNo = ref('')

const query = reactive({
  page: 1,
  size: 10,
  payStatus: ''
})

const requestParams = computed(() => {
  const params = {
    page: Number(query.page),
    size: Number(query.size)
  }
  if (query.payStatus !== '' && query.payStatus !== null && query.payStatus !== undefined) {
    params.payStatus = Number(query.payStatus)
  }
  return params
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

function centToYuan(value) {
  return ((Number(value) || 0) / 100).toFixed(2)
}

function statusText(row) {
  if (row?.payStatusText) return row.payStatusText
  const status = Number(row?.payStatus)
  if (status === 1) return '已支付'
  if (status === 2) return '已关闭'
  if (status === 3) return '支付失败'
  return '待支付'
}

function statusClass(payStatus) {
  const status = Number(payStatus)
  if (status === 1) return 'bg-emerald-50 text-emerald-700'
  if (status === 2) return 'bg-slate-100 text-slate-600'
  if (status === 3) return 'bg-rose-50 text-rose-700'
  return 'bg-amber-50 text-amber-700'
}

function formatDate(value) {
  if (!value) return '--'
  return String(value).replace('T', ' ').slice(0, 19)
}

function isLongPending(row) {
  if (!row || Number(row.payStatus) !== 0 || !row.createTime) return false
  const createAt = new Date(row.createTime).getTime()
  if (Number.isNaN(createAt)) return false
  return Date.now() - createAt > 60 * 60 * 1000
}

function canManualCancel(row) {
  return Number(row?.payStatus) === 0
}

async function loadOrders() {
  loading.value = true
  try {
    const resp = await fetchMyMemberOrders(requestParams.value)
    const pageData = unwrapResult(resp) || {}
    records.value = Array.isArray(pageData.records) ? pageData.records : []
    total.value = Number(pageData.total || 0)
  } catch (error) {
    ElMessage.error(error?.message || '订单列表加载失败')
  } finally {
    loading.value = false
  }
}

function handleFilterChange() {
  query.page = 1
  loadOrders()
}

function handlePageChange(page) {
  query.page = Number(page || 1)
  loadOrders()
}

function handleSizeChange(size) {
  query.size = Number(size || 10)
  query.page = 1
  loadOrders()
}

function openDetail(row) {
  detailRow.value = row
  detailVisible.value = true
}

async function manualCancelOrder(row) {
  if (!row?.orderNo || !canManualCancel(row) || cancellingOrderNo.value) return
  try {
    await ElMessageBox.confirm('确认取消该订单吗？', '取消订单', {
      type: 'warning',
      confirmButtonText: '确认取消',
      cancelButtonText: '暂不取消'
    })
  } catch (_) {
    return
  }

  cancellingOrderNo.value = row.orderNo
  try {
    const resp = await cancelMemberOrder(row.orderNo)
    unwrapResult(resp)
    ElMessage.success('订单已取消')
    await loadOrders()
    if (detailRow.value?.orderNo === row.orderNo) {
      detailRow.value = records.value.find((item) => item.orderNo === row.orderNo) || null
    }
  } catch (error) {
    ElMessage.error(error?.message || '取消订单失败')
  } finally {
    cancellingOrderNo.value = ''
  }
}

function goMemberCenter() {
  router.push({ name: 'MembershipCenter' })
}

function refreshList() {
  loadOrders()
}

onMounted(() => {
  loadOrders()
})
</script>
