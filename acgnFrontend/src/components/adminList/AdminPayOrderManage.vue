<template>
  <div class="admin-pay-order-manage">
    <div class="page-header">
      <h3 class="title">支付订单管理</h3>
      <div class="actions">
        <el-button :loading="loading" @click="loadOrders">刷新</el-button>
      </div>
    </div>

    <el-card shadow="never" class="search-card">
      <el-form :inline="true" :model="query" class="search-form">
        <el-form-item label="订单号">
          <el-input
            v-model.trim="query.orderNo"
            clearable
            placeholder="支持模糊搜索"
            style="width: 220px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item label="用户ID">
          <el-input
            v-model.trim="query.uid"
            clearable
            placeholder="精确匹配"
            style="width: 140px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item label="支付状态">
          <el-select v-model="query.payStatus" clearable placeholder="全部" style="width: 140px">
            <el-option label="待支付" :value="0" />
            <el-option label="已支付" :value="1" />
            <el-option label="已关闭" :value="2" />
            <el-option label="支付失败" :value="3" />
          </el-select>
        </el-form-item>
        <el-form-item label="支付渠道">
          <el-select v-model="query.payChannel" clearable placeholder="全部" style="width: 140px">
            <el-option label="ALIPAY" value="ALIPAY" />
          </el-select>
        </el-form-item>
        <el-form-item label="业务类型">
          <el-select v-model="query.bizType" clearable placeholder="全部" style="width: 140px">
            <el-option label="VIP" value="VIP" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-table v-loading="loading" :data="tableData" border stripe style="width: 100%; margin-top: 12px">
      <el-table-column prop="orderNo" label="订单号" min-width="220" />
      <el-table-column prop="uid" label="用户ID" width="100" />
      <el-table-column prop="userNickname" label="昵称" min-width="120" />
      <el-table-column prop="bizType" label="业务类型" width="100" />
      <el-table-column prop="planName" label="套餐名称" min-width="120" />
      <el-table-column label="金额(元)" width="100">
        <template #default="{ row }">
          {{ centToYuan(row.amountCent) }}
        </template>
      </el-table-column>
      <el-table-column prop="payChannel" label="支付渠道" width="100" />
      <el-table-column label="支付状态" width="100">
        <template #default="{ row }">
          <el-tag :type="statusType(row.payStatus)" disable-transitions>
            {{ statusText(row) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="alipayTradeNo" label="支付宝交易号" min-width="180" />
      <el-table-column prop="createTime" label="创建时间" width="170" />
      <el-table-column prop="notifyTime" label="通知时间" width="170" />
      <el-table-column label="操作" width="100" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" link @click="openDetail(row.orderNo)">详情</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pager">
      <el-pagination
        background
        layout="total, sizes, prev, pager, next"
        :current-page="query.page"
        :page-size="query.size"
        :page-sizes="[10, 20, 50, 100]"
        :total="total"
        @current-change="handlePageChange"
        @size-change="handleSizeChange"
      />
    </div>

    <el-drawer v-model="detailVisible" title="订单详情" size="520px">
      <div v-if="detailData" class="detail-wrap">
        <div class="detail-item"><span>订单号：</span>{{ detailData.orderNo }}</div>
        <div class="detail-item"><span>用户ID：</span>{{ detailData.uid }}</div>
        <div class="detail-item"><span>用户昵称：</span>{{ detailData.userNickname || '--' }}</div>
        <div class="detail-item"><span>业务类型：</span>{{ detailData.bizType || '--' }}</div>
        <div class="detail-item"><span>套餐名称：</span>{{ detailData.planName || '--' }}</div>
        <div class="detail-item"><span>金额：</span>¥{{ centToYuan(detailData.amountCent) }}</div>
        <div class="detail-item"><span>币种：</span>{{ detailData.currency || '--' }}</div>
        <div class="detail-item"><span>渠道：</span>{{ detailData.payChannel || '--' }}</div>
        <div class="detail-item"><span>状态：</span>{{ statusText(detailData) }}</div>
        <div class="detail-item"><span>支付宝交易号：</span>{{ detailData.alipayTradeNo || '--' }}</div>
        <div class="detail-item"><span>创建时间：</span>{{ detailData.createTime || '--' }}</div>
        <div class="detail-item"><span>通知时间：</span>{{ detailData.notifyTime || '--' }}</div>
        <div class="detail-item"><span>更新时间：</span>{{ detailData.updateTime || '--' }}</div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { fetchAdminPayOrderDetail, fetchAdminPayOrders } from '@/api/memberApi'

const loading = ref(false)
const total = ref(0)
const tableData = ref([])
const detailVisible = ref(false)
const detailData = ref(null)

const query = reactive({
  page: 1,
  size: 20,
  orderNo: '',
  uid: '',
  payStatus: null,
  payChannel: '',
  bizType: 'VIP'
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

function statusText(row) {
  if (row?.payStatusText) return row.payStatusText
  const status = Number(row?.payStatus)
  if (status === 1) return '已支付'
  if (status === 2) return '已关闭'
  if (status === 3) return '支付失败'
  return '待支付'
}

function statusType(payStatus) {
  const status = Number(payStatus)
  if (status === 1) return 'success'
  if (status === 2) return 'info'
  if (status === 3) return 'danger'
  return 'warning'
}

function centToYuan(value) {
  return ((Number(value) || 0) / 100).toFixed(2)
}

function buildParams() {
  const params = {
    page: query.page,
    size: query.size
  }
  if (query.orderNo) params.orderNo = query.orderNo
  if (query.uid !== '') params.uid = Number(query.uid)
  if (query.payStatus !== null && query.payStatus !== undefined) params.payStatus = query.payStatus
  if (query.payChannel) params.payChannel = query.payChannel
  if (query.bizType) params.bizType = query.bizType
  return params
}

async function loadOrders() {
  loading.value = true
  try {
    const resp = await fetchAdminPayOrders(buildParams())
    const data = unwrapResult(resp) || {}
    tableData.value = Array.isArray(data.records) ? data.records : []
    total.value = Number(data.total || 0)
  } catch (error) {
    ElMessage.error(error?.message || '订单查询失败')
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  query.page = 1
  loadOrders()
}

function handleReset() {
  query.page = 1
  query.size = 20
  query.orderNo = ''
  query.uid = ''
  query.payStatus = null
  query.payChannel = ''
  query.bizType = 'VIP'
  loadOrders()
}

function handlePageChange(page) {
  query.page = Number(page || 1)
  loadOrders()
}

function handleSizeChange(size) {
  query.size = Number(size || 20)
  query.page = 1
  loadOrders()
}

async function openDetail(orderNo) {
  if (!orderNo) return
  try {
    const resp = await fetchAdminPayOrderDetail(orderNo)
    detailData.value = unwrapResult(resp) || null
    detailVisible.value = true
  } catch (error) {
    ElMessage.error(error?.message || '订单详情查询失败')
  }
}

onMounted(() => {
  loadOrders()
})
</script>

<style scoped>
.admin-pay-order-manage {
  padding: 12px;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.title {
  margin: 0;
  font-size: 20px;
  font-weight: 600;
}

.search-card {
  margin-bottom: 10px;
}

.search-form {
  display: flex;
  flex-wrap: wrap;
}

.pager {
  margin-top: 14px;
  display: flex;
  justify-content: flex-end;
}

.detail-wrap {
  font-size: 14px;
  line-height: 1.8;
  color: #334155;
}

.detail-item span {
  color: #64748b;
}
</style>

