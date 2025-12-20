<template>
  <div class="space-y-4">
    <div class="flex items-center justify-between">
      <div>
        <h2 class="text-lg font-semibold text-gray-900">支付订单列表</h2>
        <p class="text-sm text-gray-500">查看支付宝沙箱订单记录，支持按业务类型和状态筛选。</p>
      </div>
    </div>

    <el-form :inline="true" :model="filters" class="space-x-2">
      <el-form-item label="业务类型">
        <el-select v-model="filters.bizType" placeholder="全部" clearable style="width: 160px">
          <el-option label="VIP" value="VIP" />
          <el-option label="POINTS" value="POINTS" />
          <el-option label="CONTENT_UNLOCK" value="CONTENT_UNLOCK" />
        </el-select>
      </el-form-item>
      <el-form-item label="支付状态">
        <el-select v-model="filters.payStatus" placeholder="全部" clearable style="width: 160px">
          <el-option label="待支付" :value="0" />
          <el-option label="已支付" :value="1" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="loadOrders">查询</el-button>
        <el-button @click="resetFilters">重置</el-button>
      </el-form-item>
    </el-form>

    <el-table :data="orders" border v-loading="loading">
      <el-table-column prop="orderNo" label="订单号" min-width="180" />
      <el-table-column prop="uid" label="用户ID" width="100" />
      <el-table-column prop="bizType" label="业务类型" width="140" />
      <el-table-column prop="bizId" label="业务ID/数量" width="140" />
      <el-table-column label="金额" width="120">
        <template #default="{ row }">
          ¥ {{ ((row.amountCent || 0) / 100).toFixed(2) }}
        </template>
      </el-table-column>
      <el-table-column label="状态" width="120">
        <template #default="{ row }">
          <el-tag :type="row.payStatus === 1 ? 'success' : 'info'">
            {{ row.payStatus === 1 ? '已支付' : '待支付' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="payChannel" label="渠道" width="120" />
      <el-table-column prop="alipayTradeNo" label="支付宝流水号" min-width="180" show-overflow-tooltip />
      <el-table-column prop="createTime" label="创建时间" min-width="160" />
      <el-table-column prop="payTime" label="支付时间" min-width="160" />
    </el-table>

    <div class="flex justify-end">
      <el-pagination
        v-model:current-page="pagination.page"
        v-model:page-size="pagination.pageSize"
        :total="pagination.total"
        layout="prev, pager, next, jumper"
        @current-change="loadOrders"
      />
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from "vue";
import request from "@/api/request";

const filters = reactive({
  bizType: "",
  payStatus: null,
});

const pagination = reactive({
  page: 1,
  pageSize: 10,
  total: 0,
});

const orders = ref([]);
const loading = ref(false);

const resetFilters = () => {
  filters.bizType = "";
  filters.payStatus = null;
  pagination.page = 1;
  loadOrders();
};

const loadOrders = async () => {
  loading.value = true;
  try {
    const res = await request.get("/admin/vip/orders", {
      params: {
        pageNum: pagination.page,
        pageSize: pagination.pageSize,
        bizType: filters.bizType || undefined,
        payStatus: filters.payStatus,
      },
    });
    if (res.code === 200) {
      const data = res.data || {};
      orders.value = Array.isArray(data.records) ? data.records : [];
      pagination.total = data.total || 0;
    }
  } finally {
    loading.value = false;
  }
};

loadOrders();
</script>
