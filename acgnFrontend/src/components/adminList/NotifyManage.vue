<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { adminPublishAnnounce, adminGetAnnounceList } from '@/api/notify'

const list = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(20)
const loading = ref(false)

const dialogVisible = ref(false)
const form = ref({ title: '', content: '', level: 0 })
const submitting = ref(false)

onMounted(() => fetchList())

async function fetchList() {
  loading.value = true
  try {
    const res = await adminGetAnnounceList({ pageNum: pageNum.value, pageSize: pageSize.value })
    list.value = res.data?.records ?? []
    total.value = res.data?.total ?? 0
  } finally {
    loading.value = false
  }
}

async function handlePublish() {
  if (!form.value.title.trim()) {
    ElMessage.warning('请填写公告标题')
    return
  }
  submitting.value = true
  try {
    await adminPublishAnnounce(form.value)
    ElMessage.success('系统公告已发布')
    dialogVisible.value = false
    form.value = { title: '', content: '', level: 0 }
    await fetchList()
  } catch (_) {
    ElMessage.error('发布失败，请重试')
  } finally {
    submitting.value = false
  }
}

function openDialog() {
  form.value = { title: '', content: '', level: 0 }
  dialogVisible.value = true
}
</script>

<template>
  <div class="p-4">
    <div class="flex justify-between items-center mb-4">
      <h2 class="text-base font-semibold">系统公告管理</h2>
      <el-button type="primary" @click="openDialog">发布新公告</el-button>
    </div>

    <el-table :data="list" v-loading="loading" border stripe>
      <el-table-column prop="title" label="标题" min-width="200" />
      <el-table-column prop="content" label="内容摘要" min-width="300" show-overflow-tooltip />
      <el-table-column prop="level" label="级别" width="80">
        <template #default="{ row }">
          <el-tag :type="row.level === 1 ? 'danger' : 'info'" size="small">
            {{ row.level === 1 ? '重要' : '普通' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="发布时间" width="180" />
    </el-table>

    <div class="flex justify-end mt-4">
      <el-pagination
        v-model:current-page="pageNum"
        :page-size="pageSize"
        :total="total"
        layout="total, prev, pager, next"
        @current-change="fetchList"
      />
    </div>

    <el-dialog v-model="dialogVisible" title="发布系统公告" width="520px" draggable>
      <el-form :model="form" label-width="80px">
        <el-form-item label="标题" required>
          <el-input v-model="form.title" placeholder="请输入公告标题" maxlength="128" show-word-limit />
        </el-form-item>
        <el-form-item label="内容">
          <el-input
            v-model="form.content"
            type="textarea"
            :rows="4"
            placeholder="公告正文摘要（选填）"
            maxlength="512"
            show-word-limit
          />
        </el-form-item>
        <el-form-item label="级别">
          <el-radio-group v-model="form.level">
            <el-radio :label="0">普通</el-radio>
            <el-radio :label="1">重要（红色高亮）</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handlePublish">确认发布</el-button>
      </template>
    </el-dialog>
  </div>
</template>
