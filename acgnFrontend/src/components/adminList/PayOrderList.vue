<template>
  <div class="admin-card-page">
    <el-card class="admin-card-panel" shadow="hover">
      <div class="card-header">
        <h3 class="card-title">支付订单</h3>
      </div>

      <div class="mb-4 flex flex-wrap items-center gap-3">
        <el-select v-model="filters.bizType" placeholder="业务类型" clearable style="width: 160px">
          <el-option label="VIP" value="VIP" />
          <el-option label="POINTS" value="POINTS" />
          <el-option label="CONTENT_UNLOCK" value="CONTENT_UNLOCK" />
        </el-select>
        <el-select v-model="filters.payStatus" placeholder="支付状态" clearable style="width: 160px">
          <el-option label="待支付" :value="0" />
          <el-option label="已支付" :value="1" />
          <el-option label="已关闭" :value="2" />
          <el-option label="失败" :value="3" />
        </el-select>
        <el-button type="primary" @click="load">筛选</el-button>
      </div>

      <el-table :data="orders" v-loading="loading" border>
        <el-table-column prop="orderNo" label="订单号" min-width="200" />
        <el-table-column prop="uid" label="用户ID" width="100" />
        <el-table-column prop="bizType" label="业务类型" width="140" />
        <el-table-column prop="bizId" label="业务ID" width="120" />
        <el-table-column label="金额(元)" width="120">
          <template #default="{ row }">
            {{ (row.amountCent / 100).toFixed(2) }}
          </template>
        </el-table-column>
        <el-table-column prop="payChannel" label="渠道" width="120" />
        <el-table-column label="状态" width="120">
          <template #default="{ row }">
            <el-tag :type="row.payStatus === 1 ? 'success' : row.payStatus === 0 ? 'info' : 'warning'">
              {{ statusText(row.payStatus) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="alipayTradeNo" label="交易号" min-width="200" />
        <el-table-column prop="createTime" label="创建时间" min-width="180" />
      </el-table>

      <div class="pagination">
        <el-pagination
          background
          layout="prev, pager, next, sizes, jumper"
          :total="total"
          v-model:page-size="pageSize"
          v-model:current-page="pageNum"
          @current-change="load"
          @size-change="load"
        />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue';
import request from '@/api/request';
import '@/assets/styles/admin-card.css';

const orders = ref([]);
const loading = ref(false);
const pageNum = ref(1);
const pageSize = ref(10);
const total = ref(0);
const filters = reactive({
  bizType: '',
  payStatus: null,
});

const statusText = (v) => {
  switch (v) {
    case 1: return '已支付';
    case 0: return '待支付';
    case 2: return '已关闭';
    case 3: return '失败';
    default: return '未知';
  }
};

const load = async () => {
  loading.value = true;
  try {
    const resp = await request.get('/admin/pay/order/list', {
      params: {
        pageNum: pageNum.value,
        pageSize: pageSize.value,
        bizType: filters.bizType || undefined,
        payStatus: filters.payStatus,
      },
    });
    orders.value = resp?.data?.records || resp?.data?.list || [];
    total.value = resp?.data?.total || 0;
  } finally {
    loading.value = false;
  }
};

onMounted(load);
</script>
