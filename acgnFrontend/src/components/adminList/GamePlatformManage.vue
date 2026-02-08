<template>
  <div class="platform-manage admin-card-page">
    <el-card class="admin-card-panel" shadow="hover">
      <div class="card-header">
        <h3 class="card-title">游戏平台管理</h3>
        <el-button type="primary" :icon="Plus" @click="openCreateDialog">新增平台</el-button>
      </div>

      <el-table :data="tableData" border stripe v-loading="loading" style="width: 100%">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="code" label="平台代码" min-width="120" />
        <el-table-column prop="name" label="平台名称" min-width="140" />
        <el-table-column label="LOGO" width="120" align="center">
          <template #default="{ row }">
            <el-image
              v-if="row.logoUrl"
              :src="row.logoUrl"
              fit="cover"
              style="width: 64px; height: 64px; border-radius: 8px"
              :preview-src-list="[row.logoUrl]"
            />
            <div v-else class="thumb-placeholder">暂无</div>
          </template>
        </el-table-column>
        <el-table-column prop="sort" label="排序权重" width="120" />
        <el-table-column label="是否启用" width="120">
          <template #default="{ row }">
            <el-switch v-model="row.enabled" @change="(value) => updateEnable(row, value)" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button size="small" type="primary" :icon="Edit" @click="openEditDialog(row)">编辑</el-button>
            <el-button size="small" type="danger" :icon="Delete" @click="deleteRow(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination">
        <el-pagination
          background
          layout="prev, pager, next, sizes, jumper"
          :total="pagination.total"
          v-model:page-size="pagination.pageSize"
          v-model:current-page="pagination.pageNum"
          @current-change="fetchList"
          @size-change="fetchList"
        />
      </div>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑平台' : '新增平台'" width="640px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="120px">
        <el-form-item label="平台代码" prop="code">
          <el-input v-model="form.code" placeholder="例如 steam / switch" />
        </el-form-item>
        <el-form-item label="平台名称" prop="name">
          <el-input v-model="form.name" placeholder="展示名称" />
        </el-form-item>
        <el-form-item label="LOGO URL" prop="logoUrl">
          <el-input v-model="form.logoUrl" placeholder="LOGO 图片地址" />
        </el-form-item>
        <el-form-item label="主题色">
          <el-color-picker v-model="form.themeColor" />
        </el-form-item>
        <el-form-item label="排序" prop="sort">
          <el-input-number v-model="form.sort" :min="0" :max="9999" />
        </el-form-item>
        <el-form-item label="启用状态">
          <el-switch v-model="form.enabled" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="handleDialogCancel">取消</el-button>
        <el-button type="primary" @click="submitForm">确认</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { Delete, Edit, Plus } from '@element-plus/icons-vue';
import { adminRequest } from '@/api/adminRequest';
import '@/assets/styles/admin-card.css';

const tableData = ref([]);
const loading = ref(false);
const pagination = reactive({
  pageNum: 1,
  pageSize: 10,
  total: 0,
});

const dialogVisible = ref(false);
const isEdit = ref(false);
const currentId = ref(null);
const formRef = ref();

const form = reactive({
  code: '',
  name: '',
  logoUrl: '',
  themeColor: '',
  sort: 0,
  enabled: true,
});

const rules = {
  code: [{ required: true, message: '请输入平台代码', trigger: 'blur' }],
  name: [{ required: true, message: '请输入平台名称', trigger: 'blur' }],
  logoUrl: [{ required: true, message: '请填写LOGO地址', trigger: 'blur' }],
};

const fetchList = async () => {
  loading.value = true;
  try {
    const resp = await adminRequest.get('/game/platform/page', {
      params: { pageNum: pagination.pageNum, pageSize: pagination.pageSize },
    });
    tableData.value = resp?.data?.records || resp?.data?.list || [];
    pagination.total = resp?.data?.total || 0;
  } catch (error) {
    ElMessage.error(error?.message || '获取平台列表失败');
  } finally {
    loading.value = false;
  }
};

const openCreateDialog = () => {
  isEdit.value = false;
  currentId.value = null;
  resetForm();
  dialogVisible.value = true;
};

const openEditDialog = (row) => {
  isEdit.value = true;
  currentId.value = row.id;
  Object.assign(form, {
    code: row.code,
    name: row.name,
    logoUrl: row.logoUrl,
    themeColor: row.themeColor,
    sort: row.sort,
    enabled: row.enabled,
  });
  dialogVisible.value = true;
};

const resetForm = () => {
  formRef.value?.clearValidate();
  Object.assign(form, {
    code: '',
    name: '',
    logoUrl: '',
    themeColor: '',
    sort: 0,
    enabled: true,
  });
};

const handleDialogCancel = () => {
  dialogVisible.value = false;
  resetForm();
};

const submitForm = () => {
  formRef.value?.validate(async (valid) => {
    if (!valid) return;
    try {
      if (isEdit.value && currentId.value) {
        await adminRequest.put(`/game/platform/${currentId.value}`, form);
        ElMessage.success('更新成功');
      } else {
        await adminRequest.post('/game/platform', form);
        ElMessage.success('新增成功');
      }
      dialogVisible.value = false;
      resetForm();
      fetchList();
    } catch (error) {
      ElMessage.error(error?.message || '提交失败');
    }
  });
};

const updateEnable = async (row, value) => {
  try {
    await adminRequest.put(`/game/platform/${row.id}`, { ...row, enabled: value });
    ElMessage.success('状态已更新');
  } catch (error) {
    row.enabled = !value;
    ElMessage.error(error?.message || '更新失败');
  }
};

const deleteRow = async (row) => {
  try {
    await ElMessageBox.confirm(`确认删除平台【${row.name}】吗？`, '提示', { type: 'warning' });
    await adminRequest.delete(`/game/platform/${row.id}`);
    ElMessage.success('删除成功');
    fetchList();
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(error?.message || '删除失败');
    }
  }
};

onMounted(() => {
  fetchList();
});
</script>

<style scoped>
.platform-manage {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.card-title {
  font-size: 20px;
  font-weight: 600;
}

.pagination {
  display: flex;
  justify-content: flex-end;
  padding: 16px 0 4px;
}

.thumb-placeholder {
  width: 64px;
  height: 64px;
  border: 1px dashed #dcdfe6;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #999;
  font-size: 12px;
}
</style>
