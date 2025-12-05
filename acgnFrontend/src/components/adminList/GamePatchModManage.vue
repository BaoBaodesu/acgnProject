<template>
  <div class="patch-mod-manage admin-card-page">
    <el-card class="admin-card-panel" shadow="hover">
      <div class="card-header">
        <h3 class="card-title">补丁 / Mod 管理</h3>
      </div>

      <div class="filter-bar">
        <el-select v-model="filters.gameId" placeholder="关联游戏" clearable filterable style="width: 200px">
          <el-option v-for="item in gameOptions" :key="item.id" :label="item.name" :value="item.id" />
        </el-select>
        <el-select v-model="filters.type" placeholder="类型" clearable style="width: 180px">
          <el-option v-for="item in typeOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-select v-model="filters.platform" placeholder="平台" clearable multiple collapse-tags style="width: 220px">
          <el-option v-for="item in platformOptions" :key="item.code || item" :label="item.name || item" :value="item.code || item" />
        </el-select>
        <el-button type="primary" @click="fetchList">查询</el-button>
        <el-button @click="resetFilters">重置</el-button>
        <el-button type="success" :icon="Plus" @click="openCreateDialog">新增记录</el-button>
      </div>

      <el-table :data="tableData" border stripe v-loading="loading" style="width: 100%">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="title" label="标题" min-width="200" show-overflow-tooltip />
        <el-table-column prop="gameName" label="关联游戏" min-width="140" />
        <el-table-column label="类型" width="140">
          <template #default="{ row }">
            <el-tag :type="typeTagType(row.type)">{{ row.type }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="version" label="版本号" width="120" />
        <el-table-column label="适用平台" min-width="180">
          <template #default="{ row }">
            <el-space wrap>
              <el-tag v-for="item in row.platforms || []" :key="item" type="info">{{ item }}</el-tag>
            </el-space>
          </template>
        </el-table-column>
        <el-table-column prop="updateTime" label="更新时间" min-width="160" />
        <el-table-column label="外部链接" min-width="180">
          <template #default="{ row }">
            <a v-if="row.link" :href="row.link" class="link" target="_blank" rel="noopener">前往</a>
            <span v-else>--</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="220" fixed="right">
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

    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑记录' : '新增记录'" width="720px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="120px">
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" placeholder="补丁 / Mod 标题" />
        </el-form-item>
        <el-form-item label="关联游戏" prop="gameId">
          <el-select v-model="form.gameId" placeholder="选择游戏" filterable clearable>
            <el-option v-for="item in gameOptions" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="类型" prop="type">
          <el-select v-model="form.type" placeholder="选择类型">
            <el-option v-for="item in typeOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="版本号" prop="version">
          <el-input v-model="form.version" placeholder="版本号" />
        </el-form-item>
        <el-form-item label="适用平台" prop="platforms">
          <el-select v-model="form.platforms" multiple placeholder="选择平台" filterable clearable>
            <el-option v-for="item in platformOptions" :key="item.code || item" :label="item.name || item" :value="item.code || item" />
          </el-select>
        </el-form-item>
        <el-form-item label="下载页 URL">
          <el-input v-model="form.link" placeholder="外部下载链接" />
        </el-form-item>
        <el-form-item label="简要描述">
          <el-input v-model="form.description" type="textarea" rows="4" placeholder="描述信息" />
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
import request from '@/api/request';
import '@/assets/styles/admin-card.css';

const loading = ref(false);
const tableData = ref([]);
const gameOptions = ref([]);
const platformOptions = ref([]);

const typeOptions = [
  { label: '官方补丁', value: '官方补丁' },
  { label: 'Mod', value: 'Mod' },
  { label: '汉化补丁', value: '汉化补丁' },
  { label: '其它', value: '其它' },
];

const filters = reactive({
  gameId: null,
  type: '',
  platform: [],
});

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
  title: '',
  gameId: null,
  type: '',
  version: '',
  platforms: [],
  link: '',
  description: '',
});

const rules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  gameId: [{ required: true, message: '请选择关联游戏', trigger: 'change' }],
  type: [{ required: true, message: '请选择类型', trigger: 'change' }],
  version: [{ required: true, message: '请输入版本号', trigger: 'blur' }],
};

const fetchGameOptions = async () => {
  try {
    const resp = await request.get('/admin/game/page', { params: { pageNum: 1, pageSize: 100 } });
    gameOptions.value = resp?.data?.records || resp?.data?.list || [];
  } catch (error) {
    console.error(error);
  }
};

const fetchPlatformOptions = async () => {
  try {
    const resp = await request.get('/admin/game/platform/page', { params: { pageNum: 1, pageSize: 100 } });
    platformOptions.value = resp?.data?.records || resp?.data?.list || [];
  } catch (error) {
    console.error(error);
  }
};

const fetchList = async () => {
  loading.value = true;
  try {
    const resp = await request.get('/admin/game/patch-mod/page', {
      params: {
        pageNum: pagination.pageNum,
        pageSize: pagination.pageSize,
        gameId: filters.gameId,
        type: filters.type,
        platform: (filters.platform || []).join(','),
      },
    });
    tableData.value = resp?.data?.records || resp?.data?.list || [];
    pagination.total = resp?.data?.total || 0;
  } catch (error) {
    ElMessage.error(error?.message || '获取数据失败');
  } finally {
    loading.value = false;
  }
};

const resetFilters = () => {
  filters.gameId = null;
  filters.type = '';
  filters.platform = [];
  pagination.pageNum = 1;
  fetchList();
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
    title: row.title,
    gameId: row.gameId,
    type: row.type,
    version: row.version,
    platforms: row.platforms ? [...row.platforms] : [],
    link: row.link,
    description: row.description,
  });
  dialogVisible.value = true;
};

const resetForm = () => {
  formRef.value?.clearValidate();
  Object.assign(form, {
    title: '',
    gameId: null,
    type: '',
    version: '',
    platforms: [],
    link: '',
    description: '',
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
        await request.put(`/admin/game/patch-mod/${currentId.value}`, form);
        ElMessage.success('更新成功');
      } else {
        await request.post('/admin/game/patch-mod', form);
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

const deleteRow = async (row) => {
  try {
    await ElMessageBox.confirm(`确认删除记录【${row.title}】吗？`, '提示', { type: 'warning' });
    await request.delete(`/admin/game/patch-mod/${row.id}`);
    ElMessage.success('删除成功');
    fetchList();
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(error?.message || '删除失败');
    }
  }
};

const typeTagType = (type) => {
  if (type === '官方补丁') return 'success';
  if (type === 'Mod') return 'warning';
  if (type === '汉化补丁') return 'info';
  return 'default';
};

onMounted(() => {
  fetchGameOptions();
  fetchPlatformOptions();
  fetchList();
});
</script>

<style scoped>
.patch-mod-manage {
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

.filter-bar {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
  align-items: center;
  margin-bottom: 12px;
}

.pagination {
  display: flex;
  justify-content: flex-end;
  padding: 16px 0 4px;
}

.link {
  color: #409eff;
}
</style>
