<template>
  <div class="admin-card-page">
    <el-card class="admin-card-panel" shadow="hover">
      <div class="card-header">
        <h3 class="card-title">会员套餐</h3>
        <el-button type="primary" :icon="Plus" @click="openCreate">新增套餐</el-button>
      </div>

      <el-table :data="plans" v-loading="loading" stripe>
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="name" label="名称" />
        <el-table-column prop="durationDays" label="时长(天)" width="120" />
        <el-table-column label="价格(元)" width="120">
          <template #default="{ row }">
            {{ (row.priceCent / 100).toFixed(2) }}
          </template>
        </el-table-column>
        <el-table-column prop="bonusPoints" label="赠送点数" width="120" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'">
              {{ row.status === 1 ? '启用' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button size="small" type="primary" :icon="Edit" @click="openEdit(row)">编辑</el-button>
            <el-button size="small" type="danger" :icon="Delete" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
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

    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑套餐' : '新增套餐'" width="520px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="120px">
        <el-form-item label="套餐编码" prop="code">
          <el-input v-model="form.code" placeholder="唯一编码，用于业务标识" />
        </el-form-item>
        <el-form-item label="名称" prop="name">
          <el-input v-model="form.name" placeholder="会员套餐名称" />
        </el-form-item>
        <el-form-item label="时长(天)" prop="durationDays">
          <el-input-number v-model="form.durationDays" :min="1" />
        </el-form-item>
        <el-form-item label="价格(分)" prop="priceCent">
          <el-input-number v-model="form.priceCent" :min="1" />
        </el-form-item>
        <el-form-item label="赠送点数" prop="bonusPoints">
          <el-input-number v-model="form.bonusPoints" :min="0" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio :label="1">启用</el-radio>
            <el-radio :label="0">停用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { Delete, Edit, Plus } from '@element-plus/icons-vue';
import request from '@/api/request';
import '@/assets/styles/admin-card.css';

const plans = ref([]);
const loading = ref(false);
const pageNum = ref(1);
const pageSize = ref(10);
const total = ref(0);

const dialogVisible = ref(false);
const isEdit = ref(false);
const formRef = ref();
const form = reactive({
  id: null,
  code: '',
  name: '',
  durationDays: 30,
  priceCent: 0,
  bonusPoints: 0,
  status: 1,
});

const rules = {
  code: [{ required: true, message: '请输入套餐编码', trigger: 'blur' }],
  name: [{ required: true, message: '请输入套餐名称', trigger: 'blur' }],
  durationDays: [{ required: true, message: '请输入时长', trigger: 'change' }],
  priceCent: [{ required: true, message: '请输入价格', trigger: 'change' }],
};

const load = async () => {
  loading.value = true;
  try {
    const resp = await request.get('/admin/vip/plan/list', { params: { pageNum: pageNum.value, pageSize: pageSize.value } });
    plans.value = resp?.data?.records || resp?.data?.list || [];
    total.value = resp?.data?.total || 0;
  } catch (e) {
    ElMessage.error(e?.message || '加载失败');
  } finally {
    loading.value = false;
  }
};

const openCreate = () => {
  isEdit.value = false;
  Object.assign(form, { id: null, code: '', name: '', durationDays: 30, priceCent: 0, bonusPoints: 0, status: 1 });
  dialogVisible.value = true;
};

const openEdit = (row) => {
  isEdit.value = true;
  Object.assign(form, row);
  dialogVisible.value = true;
};

const submit = () => {
  formRef.value.validate(async (valid) => {
    if (!valid) return;
    try {
      if (isEdit.value) {
        await request.put(`/admin/vip/plan/update/${form.id}`, form);
      } else {
        await request.post('/admin/vip/plan/create', form);
      }
      ElMessage.success('操作成功');
      dialogVisible.value = false;
      load();
    } catch (e) {
      ElMessage.error(e?.message || '保存失败');
    }
  });
};

const remove = (row) => {
  ElMessageBox.confirm('确认删除该套餐？', '提示', { type: 'warning' }).then(async () => {
    await request.delete(`/admin/vip/plan/delete/${row.id}`);
    ElMessage.success('已删除');
    load();
  }).catch(() => {});
};

onMounted(load);
</script>
