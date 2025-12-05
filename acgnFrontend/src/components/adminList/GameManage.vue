<template>
  <div class="game-manage admin-card-page">
    <el-card class="admin-card-panel" shadow="hover">
      <div class="card-header">
        <h3 class="card-title">游戏列表管理</h3>
        <el-button type="primary" :icon="Plus" @click="openCreateDialog">新增游戏</el-button>
      </div>

      <el-table :data="tableData" v-loading="loading" border stripe style="width: 100%">
        <el-table-column prop="id" label="ID" width="100" />
        <el-table-column label="封面" width="120" align="center">
          <template #default="{ row }">
            <el-image
              v-if="row.coverUrl"
              :src="row.coverUrl"
              fit="cover"
              style="width: 80px; height: 80px; border-radius: 8px"
              :preview-src-list="[row.coverUrl]"
            />
            <div v-else class="thumb-placeholder">暂无</div>
          </template>
        </el-table-column>
        <el-table-column prop="name" label="游戏名称" min-width="160" show-overflow-tooltip />
        <el-table-column label="平台" min-width="160">
          <template #default="{ row }">
            <el-space wrap>
              <el-tag v-for="item in row.platforms || []" :key="item" type="info">{{ item }}</el-tag>
            </el-space>
          </template>
        </el-table-column>
        <el-table-column prop="releaseDate" label="发售日期" width="140" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 'online' ? 'success' : 'info'">
              {{ row.status === 'online' ? '上架' : '下架' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="heat" label="热度" width="120" />
        <el-table-column prop="createdAt" label="创建时间" min-width="160" />
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <el-button size="small" type="primary" :icon="Edit" @click="openEditDialog(row)">编辑</el-button>
            <el-button
              size="small"
              type="warning"
              :icon="Switch"
              @click="toggleStatus(row)"
            >
              {{ row.status === 'online' ? '下架' : '上架' }}
            </el-button>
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

    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑游戏' : '新增游戏'" width="720px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
        <el-form-item label="游戏名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入游戏名称" />
        </el-form-item>
        <el-form-item label="介绍">
          <el-input v-model="form.description" type="textarea" rows="2" placeholder="游戏简介" />
        </el-form-item>
        <el-form-item label="封面 URL" prop="coverUrl">
          <el-input v-model="form.coverUrl" placeholder="粘贴封面图片链接" />
        </el-form-item>
        <el-form-item label="所属平台" prop="platforms">
          <el-select v-model="form.platforms" multiple placeholder="选择平台" filterable clearable>
            <el-option v-for="item in platformOptions" :key="item.code || item" :label="item.name || item" :value="item.code || item" />
          </el-select>
        </el-form-item>
        <el-form-item label="发售日期">
          <el-date-picker v-model="form.releaseDate" type="date" placeholder="选择发售日期" style="width: 100%" />
        </el-form-item>
        <el-form-item label="标签">
          <el-select v-model="form.tags" multiple placeholder="选择标签" filterable clearable>
            <el-option v-for="item in tagOptions" :key="item" :label="item" :value="item" />
          </el-select>
        </el-form-item>
        <el-form-item label="简要描述">
          <el-input v-model="form.summary" type="textarea" rows="3" placeholder="一句话描述" />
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
import { computed, onMounted, reactive, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { Delete, Edit, Plus, Switch } from '@element-plus/icons-vue';
import request from '@/api/request';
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
  name: '',
  description: '',
  coverUrl: '',
  platforms: [],
  releaseDate: '',
  tags: [],
  summary: '',
  status: 'online',
});

const rules = {
  name: [{ required: true, message: '请输入游戏名称', trigger: 'blur' }],
  coverUrl: [{ required: true, message: '请填写封面地址', trigger: 'blur' }],
  platforms: [{ type: 'array', required: true, message: '请选择平台', trigger: 'change' }],
};

const platformOptions = ref([]);
const tagOptions = ref(['动作', '角色扮演', '策略', '射击', '独立', '冒险']);

const fetchList = async () => {
  loading.value = true;
  try {
    const resp = await request.get('/admin/game/page', {
      params: {
        pageNum: pagination.pageNum,
        pageSize: pagination.pageSize,
      },
    });
    tableData.value = resp?.data?.records || resp?.data?.list || [];
    pagination.total = resp?.data?.total || 0;
  } catch (error) {
    ElMessage.error(error?.message || '获取游戏列表失败');
  } finally {
    loading.value = false;
  }
};

const fetchPlatforms = async () => {
  try {
    const resp = await request.get('/admin/game/platform/page', { params: { pageNum: 1, pageSize: 100 } });
    platformOptions.value = resp?.data?.records || resp?.data?.list || [];
  } catch (error) {
    console.error(error);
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
    name: row.name,
    description: row.description,
    coverUrl: row.coverUrl,
    platforms: row.platforms ? [...row.platforms] : [],
    releaseDate: row.releaseDate,
    tags: row.tags ? [...row.tags] : [],
    summary: row.summary,
    status: row.status,
  });
  dialogVisible.value = true;
};

const resetForm = () => {
  formRef.value?.clearValidate();
  Object.assign(form, {
    name: '',
    description: '',
    coverUrl: '',
    platforms: [],
    releaseDate: '',
    tags: [],
    summary: '',
    status: 'online',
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
        await request.put(`/admin/game/${currentId.value}`, form);
        ElMessage.success('更新成功');
      } else {
        await request.post('/admin/game', form);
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

const toggleStatus = async (row) => {
  const targetStatus = row.status === 'online' ? 'offline' : 'online';
  try {
    await request.put(`/admin/game/${row.id}/status`, { status: targetStatus });
    ElMessage.success('状态已更新');
    fetchList();
  } catch (error) {
    ElMessage.error(error?.message || '更新状态失败');
  }
};

const deleteRow = async (row) => {
  try {
    await ElMessageBox.confirm(`确定要删除【${row.name}】吗？`, '提示', { type: 'warning' });
    await request.delete(`/admin/game/${row.id}`);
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
  fetchPlatforms();
});

const hasData = computed(() => tableData.value.length > 0);
</script>

<style scoped>
.game-manage {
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
  width: 80px;
  height: 80px;
  border: 1px dashed #dcdfe6;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #999;
  font-size: 12px;
}
</style>
