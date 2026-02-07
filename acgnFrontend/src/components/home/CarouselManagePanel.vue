<template>
  <div class="p-6">
    <div class="flex items-center justify-between mb-4">
      <div class="flex items-center gap-3">
        <span class="text-lg font-semibold">轮播图管理</span>
        <el-input-number v-model="configId" :min="1" controls-position="right" />
        <el-button type="primary" @click="fetchList">加载</el-button>
      </div>
      <el-button type="success" @click="openCreate">新增轮播图</el-button>
    </div>

    <el-table :data="items" v-loading="loading" border style="width: 100%">
      <el-table-column prop="id" label="ID" width="120" />
      <el-table-column prop="title" label="标题" min-width="200" />
      <el-table-column prop="customImageUrl" label="封面" width="140">
        <template #default="{ row }">
          <img :src="row.customImageUrl" class="w-20 h-12 object-cover rounded" />
        </template>
      </el-table-column>
      <el-table-column prop="sortOrder" label="排序" width="80" />
      <el-table-column prop="enabled" label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.enabled === 1 ? 'success' : 'info'">
            {{ row.enabled === 1 ? '启用' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="260">
        <template #default="{ row }">
          <el-button size="small" @click="openEdit(row)">编辑</el-button>
          <el-button size="small" type="warning" @click="toggle(row)">
            {{ row.enabled === 1 ? '停用' : '启用' }}
          </el-button>
          <el-button size="small" type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="560px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="标题">
          <el-input v-model="form.title" placeholder="请输入标题" />
        </el-form-item>
        <el-form-item label="图片">
          <el-input v-model="form.customImageUrl" placeholder="图片 URL" />
        </el-form-item>
        <el-form-item label="跳转链接">
          <el-input v-model="form.linkTarget" placeholder="站内/外链地址" />
        </el-form-item>
        <el-form-item label="启用">
          <el-switch v-model="form.enabled" :active-value="1" :inactive-value="0" />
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
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getCarouselList,
  addCarouselItem,
  updateCarouselItem,
  deleteCarouselItem,
  toggleCarouselItem
} from '@/api/homeCarouselApi'

const configId = ref(1)
const items = ref([])
const loading = ref(false)
const dialogVisible = ref(false)
const dialogTitle = ref('新增轮播图')
const form = ref({
  id: null,
  title: '',
  customImageUrl: '',
  linkTarget: '',
  enabled: 1
})

const fetchList = async () => {
  loading.value = true
  try {
    const res = await getCarouselList(configId.value)
    if (res.code === 200) {
      items.value = res.data || []
    } else {
      ElMessage.error(res.message || '加载失败')
    }
  } finally {
    loading.value = false
  }
}

const openCreate = () => {
  dialogTitle.value = '新增轮播图'
  form.value = { id: null, title: '', customImageUrl: '', linkTarget: '', enabled: 1 }
  dialogVisible.value = true
}

const openEdit = (row) => {
  dialogTitle.value = '编辑轮播图'
  form.value = { ...row }
  dialogVisible.value = true
}

const submit = async () => {
  const payload = {
    id: form.value.id,
    configId: configId.value,
    title: form.value.title,
    customImageUrl: form.value.customImageUrl,
    linkTarget: form.value.linkTarget,
    enabled: form.value.enabled,
    imageType: 1,
    linkType: 3
  }
  const res = form.value.id
    ? await updateCarouselItem(form.value.id, payload)
    : await addCarouselItem(payload)
  if (res.code === 200) {
    ElMessage.success('保存成功')
    dialogVisible.value = false
    fetchList()
  } else {
    ElMessage.error(res.message || '保存失败')
  }
}

const toggle = async (row) => {
  const res = await toggleCarouselItem(row.id)
  if (res.code === 200) {
    ElMessage.success('状态已更新')
    fetchList()
  } else {
    ElMessage.error(res.message || '操作失败')
  }
}

const remove = async (row) => {
  try {
    await ElMessageBox.confirm('确认删除该轮播图吗？', '提示', { type: 'warning' })
    const res = await deleteCarouselItem(row.id)
    if (res.code === 200) {
      ElMessage.success('删除成功')
      fetchList()
    } else {
      ElMessage.error(res.message || '删除失败')
    }
  } catch (error) {
    // ignore
  }
}

onMounted(fetchList)
</script>
