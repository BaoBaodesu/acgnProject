<template>
  <div class="news-manage admin-card-page">
    <el-card class="admin-card-panel" shadow="hover">
      <div class="card-header">
        <h3 class="card-title">游戏新闻管理</h3>
      </div>

      <div class="filter-bar">
        <el-input v-model="filters.keyword" placeholder="新闻标题关键字" clearable style="width: 220px" />
        <el-select v-model="filters.gameId" placeholder="所属游戏" clearable filterable style="width: 200px">
          <el-option v-for="item in gameOptions" :key="item.id" :label="item.name" :value="item.id" />
        </el-select>
        <el-select v-model="filters.category" placeholder="新闻类型" clearable style="width: 180px">
          <el-option v-for="item in categoryOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-button type="primary" @click="fetchList">查询</el-button>
        <el-button @click="resetFilters">重置</el-button>
        <el-button type="success" :icon="Plus" @click="openCreateDialog">新增新闻</el-button>
      </div>

      <el-table :data="tableData" border stripe v-loading="loading" style="width: 100%">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column label="封面" width="120" align="center">
          <template #default="{ row }">
            <el-image
              v-if="row.coverUrl"
              :src="row.coverUrl"
              fit="cover"
              style="width: 90px; height: 54px; border-radius: 8px"
              :preview-src-list="[row.coverUrl]"
            />
            <div v-else class="thumb-placeholder">暂无</div>
          </template>
        </el-table-column>
        <el-table-column prop="title" label="标题" min-width="180" show-overflow-tooltip />
        <el-table-column prop="gameName" label="所属游戏" min-width="140" />
        <el-table-column label="分类" width="120">
          <template #default="{ row }">
            <el-tag type="info">{{ row.category }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="source" label="来源" width="120" />
        <el-table-column prop="publishTime" label="发布时间" min-width="160" />
        <el-table-column prop="views" label="浏览量" width="100" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 'published' ? 'success' : 'warning'">
              {{ row.status === 'published' ? '发布' : '草稿' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="240" fixed="right">
          <template #default="{ row }">
            <el-button size="small" type="primary" :icon="Edit" @click="openEditDialog(row)">编辑</el-button>
            <el-button size="small" type="info" :icon="View" @click="previewRow(row)">预览</el-button>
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

    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑新闻' : '新增新闻'" width="760px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="120px">
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" placeholder="新闻标题" />
        </el-form-item>
        <el-form-item label="封面 URL" prop="coverUrl">
          <el-input v-model="form.coverUrl" placeholder="封面图片地址" />
        </el-form-item>
        <el-form-item label="所属游戏" prop="gameId">
          <el-select v-model="form.gameId" placeholder="选择关联游戏" filterable clearable>
            <el-option v-for="item in gameOptions" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="分类" prop="category">
          <el-select v-model="form.category" placeholder="选择分类">
            <el-option v-for="item in categoryOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="来源">
          <el-input v-model="form.source" placeholder="新闻来源" />
        </el-form-item>
        <el-form-item label="发布时间">
          <el-date-picker v-model="form.publishTime" type="datetime" placeholder="选择时间" style="width: 100%" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-select v-model="form.status">
            <el-option label="发布" value="published" />
            <el-option label="草稿" value="draft" />
          </el-select>
        </el-form-item>
        <el-form-item label="正文内容" prop="content">
          <el-input v-model="form.content" type="textarea" :rows="6" placeholder="富文本内容占位" />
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
import { Delete, Edit, Plus, View } from '@element-plus/icons-vue';
import { adminRequest } from '@/api/adminRequest';
import '@/assets/styles/admin-card.css';

const loading = ref(false);
const tableData = ref([]);
const gameOptions = ref([]);
const categoryOptions = [
  { label: '官方公告', value: '官方公告' },
  { label: '活动', value: '活动' },
  { label: '评测', value: '评测' },
  { label: '其它', value: '其它' },
];

const filters = reactive({
  keyword: '',
  gameId: null,
  category: '',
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
  coverUrl: '',
  gameId: null,
  category: '',
  source: '',
  publishTime: '',
  status: 'draft',
  content: '',
});

const rules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  coverUrl: [{ required: true, message: '请填写封面链接', trigger: 'blur' }],
  gameId: [{ required: true, message: '请选择关联游戏', trigger: 'change' }],
  category: [{ required: true, message: '请选择分类', trigger: 'change' }],
  content: [{ required: true, message: '请输入内容', trigger: 'blur' }],
};

const fetchGameOptions = async () => {
  try {
    const resp = await adminRequest.get('/game/page', { params: { pageNum: 1, pageSize: 100 } });
    gameOptions.value = resp?.data?.records || resp?.data?.list || [];
  } catch (error) {
    console.error(error);
  }
};

const fetchList = async () => {
  loading.value = true;
  try {
    const resp = await adminRequest.get('/game/news/page', {
      params: {
        pageNum: pagination.pageNum,
        pageSize: pagination.pageSize,
        keyword: filters.keyword,
        gameId: filters.gameId,
        category: filters.category,
      },
    });
    tableData.value = resp?.data?.records || resp?.data?.list || [];
    pagination.total = resp?.data?.total || 0;
  } catch (error) {
    ElMessage.error(error?.message || '获取新闻列表失败');
  } finally {
    loading.value = false;
  }
};

const resetFilters = () => {
  filters.keyword = '';
  filters.gameId = null;
  filters.category = '';
  pagination.pageNum = 1;
  fetchList();
};

const openCreateDialog = () => {
  isEdit.value = false;
  currentId.value = null;
  resetForm();
  dialogVisible.value = true;
};

const openEditDialog = async (row) => {
  isEdit.value = true;
  currentId.value = row.id;
  try {
    const resp = await adminRequest.get(`/game/news/${row.id}`);
    const data = resp?.data || row;
    Object.assign(form, {
      title: data.title,
      coverUrl: data.coverUrl,
      gameId: data.gameId,
      category: data.category,
      source: data.source,
      publishTime: data.publishTime,
      status: data.status,
      content: data.content,
    });
    dialogVisible.value = true;
  } catch (error) {
    ElMessage.error(error?.message || '获取详情失败');
  }
};

const resetForm = () => {
  formRef.value?.clearValidate();
  Object.assign(form, {
    title: '',
    coverUrl: '',
    gameId: null,
    category: '',
    source: '',
    publishTime: '',
    status: 'draft',
    content: '',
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
        await adminRequest.put(`/game/news/${currentId.value}`, form);
        ElMessage.success('更新成功');
      } else {
        await adminRequest.post('/game/news', form);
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

const previewRow = (row) => {
  ElMessage.info(`预览：${row.title}`);
};

const deleteRow = async (row) => {
  try {
    await ElMessageBox.confirm(`确认删除新闻【${row.title}】吗？`, '提示', { type: 'warning' });
    await adminRequest.delete(`/game/news/${row.id}`);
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
  fetchGameOptions();
});
</script>

<style scoped>
.news-manage {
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

.thumb-placeholder {
  width: 90px;
  height: 54px;
  border: 1px dashed #dcdfe6;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #999;
  font-size: 12px;
}
</style>
