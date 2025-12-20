<template>
  <div class="space-y-4">
    <div class="flex items-center justify-between">
      <div>
        <h2 class="text-lg font-semibold text-gray-900">会员套餐配置</h2>
        <p class="text-sm text-gray-500">配置月度、季度、年度等套餐价格与赠送点数。</p>
      </div>
      <el-button type="primary" @click="openCreate">新增套餐</el-button>
    </div>

    <el-table :data="plans" v-loading="loading" border>
      <el-table-column prop="name" label="名称" min-width="140" />
      <el-table-column prop="durationDays" label="天数" width="100" />
      <el-table-column prop="priceCent" label="价格(分)" width="120" />
      <el-table-column prop="bonusPoints" label="赠送点数" width="120" />
      <el-table-column label="状态" width="120">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'info'">
            {{ row.status === 1 ? '启用' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="description" label="描述" min-width="200" show-overflow-tooltip />
      <el-table-column label="操作" width="180">
        <template #default="{ row }">
          <el-button type="primary" size="small" @click="openEdit(row)">编辑</el-button>
          <el-popconfirm title="确认删除该套餐吗？" @confirm="removePlan(row.id)">
            <template #reference>
              <el-button type="danger" size="small">删除</el-button>
            </template>
          </el-popconfirm>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑套餐' : '新增套餐'" width="520px">
      <el-form :model="form" label-width="100px">
        <el-form-item label="名称">
          <el-input v-model="form.name" placeholder="如：月度会员" />
        </el-form-item>
        <el-form-item label="时长(天)">
          <el-input-number v-model="form.durationDays" :min="1" />
        </el-form-item>
        <el-form-item label="价格(分)">
          <el-input-number v-model="form.priceCent" :min="0" />
        </el-form-item>
        <el-form-item label="赠送点数">
          <el-input-number v-model="form.bonusPoints" :min="0" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status" placeholder="请选择状态">
            <el-option label="启用" :value="1" />
            <el-option label="停用" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="form.description" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="savePlan">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { reactive, ref, toRaw } from "vue";
import { ElMessage } from "element-plus";
import request from "@/api/request";

const plans = ref([]);
const loading = ref(false);
const dialogVisible = ref(false);
const form = reactive({
  id: null,
  name: "",
  durationDays: 30,
  priceCent: 0,
  bonusPoints: 0,
  status: 1,
  description: "",
});

const resetForm = () => {
  form.id = null;
  form.name = "";
  form.durationDays = 30;
  form.priceCent = 0;
  form.bonusPoints = 0;
  form.status = 1;
  form.description = "";
};

const loadPlans = async () => {
  loading.value = true;
  try {
    const res = await request.get("/admin/vip/plans");
    if (res.code === 200) {
      plans.value = Array.isArray(res.data) ? res.data : [];
    }
  } finally {
    loading.value = false;
  }
};

const openCreate = () => {
  resetForm();
  dialogVisible.value = true;
};

const openEdit = (row) => {
  Object.assign(form, row);
  dialogVisible.value = true;
};

const savePlan = async () => {
  const payload = toRaw({ ...form });
  const isUpdate = !!payload.id;
  const url = isUpdate ? `/admin/vip/plans/${payload.id}` : "/admin/vip/plans";
  const method = isUpdate ? "put" : "post";
  const res = await request[method](url, payload);
  if (res.code === 200) {
    ElMessage.success("保存成功");
    dialogVisible.value = false;
    await loadPlans();
  } else {
    ElMessage.error(res.message || "保存失败");
  }
};

const removePlan = async (id) => {
  const res = await request.delete(`/admin/vip/plans/${id}`);
  if (res.code === 200) {
    ElMessage.success("已删除");
    await loadPlans();
  } else {
    ElMessage.error(res.message || "删除失败");
  }
};

loadPlans();
</script>
