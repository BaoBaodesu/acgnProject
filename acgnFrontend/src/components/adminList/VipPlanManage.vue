<template>
  <div class="vip-plan-manage">
    <div class="header">
      <h3 class="title">会员套餐管理</h3>
      <div class="actions">
        <el-button type="primary" @click="openCreateDialog">新增套餐</el-button>
        <el-button :loading="loading" @click="fetchPlans">刷新</el-button>
      </div>
    </div>

    <el-table :data="tableData" border stripe v-loading="loading" style="width: 100%">
      <el-table-column prop="id" label="ID" width="90" />
      <el-table-column prop="code" label="编码" min-width="130" />
      <el-table-column prop="name" label="名称" min-width="140" />
      <el-table-column prop="durationDays" label="时长(天)" width="100" />
      <el-table-column label="价格" width="120">
        <template #default="{ row }">¥{{ toYuan(row.priceCent) }}</template>
      </el-table-column>
      <el-table-column prop="bonusPoints" label="赠送点数" width="110" />
      <el-table-column label="状态" width="120">
        <template #default="{ row }">
          <el-switch
            :model-value="Number(row.status)"
            :active-value="1"
            :inactive-value="0"
            active-text="启用"
            inactive-text="停用"
            @change="(val) => handleStatusChange(row, val)"
          />
        </template>
      </el-table-column>
      <el-table-column label="操作" width="120" fixed="right">
        <template #default="{ row }">
          <el-button size="small" @click="openEditDialog(row)">编辑</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog
      v-model="dialogVisible"
      :title="dialogMode === 'create' ? '新增会员套餐' : '编辑会员套餐'"
      width="560px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
        <el-form-item label="套餐编码" prop="code">
          <el-input v-model="form.code" placeholder="如 month_vip" maxlength="32" />
        </el-form-item>
        <el-form-item label="套餐名称" prop="name">
          <el-input v-model="form.name" placeholder="如 月卡" maxlength="64" />
        </el-form-item>
        <el-form-item label="有效天数" prop="durationDays">
          <el-input-number v-model="form.durationDays" :min="1" :max="5000" />
        </el-form-item>
        <el-form-item label="价格(分)" prop="priceCent">
          <el-input-number v-model="form.priceCent" :min="1" :max="10000000" />
        </el-form-item>
        <el-form-item label="赠送点数" prop="bonusPoints">
          <el-input-number v-model="form.bonusPoints" :min="0" :max="10000000" />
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
        <el-button type="primary" :loading="saving" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import {
  createAdminMemberPlan,
  fetchAdminMemberPlans,
  updateAdminMemberPlan,
  updateAdminMemberPlanStatus
} from '@/api/memberApi'

const loading = ref(false)
const saving = ref(false)
const tableData = ref([])
const dialogVisible = ref(false)
const dialogMode = ref('create')
const editId = ref(null)
const formRef = ref(null)

const form = reactive({
  code: '',
  name: '',
  durationDays: 30,
  priceCent: 1200,
  bonusPoints: 0,
  status: 1
})

const rules = {
  code: [{ required: true, message: '请输入套餐编码', trigger: 'blur' }],
  name: [{ required: true, message: '请输入套餐名称', trigger: 'blur' }],
  durationDays: [{ required: true, message: '请输入有效天数', trigger: 'change' }],
  priceCent: [{ required: true, message: '请输入价格', trigger: 'change' }],
  bonusPoints: [{ required: true, message: '请输入赠送点数', trigger: 'change' }],
  status: [{ required: true, message: '请选择状态', trigger: 'change' }]
}

function unwrapResult(resp) {
  const body = resp?.data ?? resp ?? {}
  if (Object.prototype.hasOwnProperty.call(body, 'code')) {
    if (body.code !== 200) {
      throw new Error(body.message || '请求失败')
    }
    return body.data
  }
  return body
}

function toYuan(priceCent) {
  return ((Number(priceCent) || 0) / 100).toFixed(2)
}

function resetForm() {
  form.code = ''
  form.name = ''
  form.durationDays = 30
  form.priceCent = 1200
  form.bonusPoints = 0
  form.status = 1
  formRef.value?.clearValidate()
}

function openCreateDialog() {
  dialogMode.value = 'create'
  editId.value = null
  resetForm()
  dialogVisible.value = true
}

function openEditDialog(row) {
  dialogMode.value = 'edit'
  editId.value = row.id
  form.code = row.code
  form.name = row.name
  form.durationDays = Number(row.durationDays) || 30
  form.priceCent = Number(row.priceCent) || 1
  form.bonusPoints = Number(row.bonusPoints) || 0
  form.status = Number(row.status) === 0 ? 0 : 1
  dialogVisible.value = true
}

async function fetchPlans() {
  loading.value = true
  try {
    const resp = await fetchAdminMemberPlans()
    const list = unwrapResult(resp)
    tableData.value = Array.isArray(list) ? list : []
  } catch (error) {
    ElMessage.error(error?.message || '获取套餐列表失败')
  } finally {
    loading.value = false
  }
}

async function handleStatusChange(row, nextStatus) {
  const oldStatus = Number(row.status) === 0 ? 0 : 1
  row.status = nextStatus
  try {
    await updateAdminMemberPlanStatus(row.id, Number(nextStatus))
    ElMessage.success('状态更新成功')
  } catch (error) {
    row.status = oldStatus
    ElMessage.error(error?.message || '状态更新失败')
  }
}

function submitForm() {
  formRef.value?.validate(async (valid) => {
    if (!valid) return
    saving.value = true
    const payload = {
      code: String(form.code || '').trim(),
      name: String(form.name || '').trim(),
      durationDays: Number(form.durationDays) || 0,
      priceCent: Number(form.priceCent) || 0,
      bonusPoints: Number(form.bonusPoints) || 0,
      status: Number(form.status) === 0 ? 0 : 1
    }
    try {
      if (dialogMode.value === 'create') {
        await createAdminMemberPlan(payload)
        ElMessage.success('新增成功')
      } else {
        await updateAdminMemberPlan(editId.value, payload)
        ElMessage.success('更新成功')
      }
      dialogVisible.value = false
      await fetchPlans()
    } catch (error) {
      ElMessage.error(error?.message || '保存失败')
    } finally {
      saving.value = false
    }
  })
}

onMounted(() => {
  fetchPlans()
})
</script>

<style scoped>
.vip-plan-manage {
  padding: 12px;
}

.header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.title {
  margin: 0;
  font-size: 20px;
  font-weight: 600;
}

.actions {
  display: flex;
  gap: 8px;
}
</style>

