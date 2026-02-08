<template>
  <div class="admin-manage">
    <h3 class="list-title">管理员管理</h3>
    <el-alert
        v-if="!isSuperAdmin"
        class="permission-alert"
        type="warning"
        show-icon
        title="只有超级管理员可以执行管理员管理相关操作"
    />
    <div class="toolbar">
      <el-input
          v-model="searchText"
          placeholder="搜索用户名/昵称/邮箱"
          clearable
          style="width: 220px;"
          @keyup.enter="handleSearch"
      />
      <el-button type="primary" @click="handleSearch">查询</el-button>
      <el-button @click="resetSearch">重置</el-button>
      <el-select
          v-model="roleFilter"
          placeholder="选择角色"
          style="width: 160px;"
          @change="handleSearch"
      >
        <el-option value="all" label="全部管理员" />
        <el-option :value="1" label="管理员" />
        <el-option :value="2" label="超级管理员" />
      </el-select>
      <el-button type="success" @click="openAddDialog" :disabled="!isSuperAdmin">添加管理员</el-button>
    </div>

    <el-table :data="adminList" border stripe v-loading="isLoading">
      <el-table-column prop="uid" label="UID" width="80" />
      <el-table-column prop="username" label="账号" width="120" />
      <el-table-column prop="nickname" label="昵称" width="120" />
      <el-table-column prop="email" label="邮箱" min-width="160" />
      <el-table-column prop="role" label="角色" width="120">
        <template #default="scope">
          <el-tag type="warning" v-if="scope.row.role === 1">管理员</el-tag>
          <el-tag type="danger" v-else>超级管理员</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="100">
        <template #default="scope">
          <el-switch
              v-model="scope.row.status"
              :active-value="1"
              :inactive-value="0"
              :disabled="!isSuperAdmin"
              @change="val => updateStatus(scope.row, val)"
          />
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="创建时间" width="180" />
      <el-table-column label="操作" width="220" fixed="right">
        <template #default="scope">
          <el-button type="primary" size="small" @click="editAdmin(scope.row)" :disabled="!isSuperAdmin">编辑</el-button>
          <el-button type="danger" size="small" @click="deleteAdmin(scope.row)" :disabled="!isSuperAdmin">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pagination">
      <el-pagination
          v-model:current-page="currentPage"
          v-model:page-size="pageSize"
          layout="prev, pager, next, jumper"
          :total="total"
      />
    </div>

    <el-dialog
        v-model="dialogVisible"
        :title="dialogMode === 'create' ? '添加管理员' : '编辑管理员'"
        width="520px"
        destroy-on-close
    >
      <el-form :model="form" label-width="110px">
        <el-form-item label="账号">
          <el-input v-model="form.username" :disabled="dialogMode === 'edit'" />
        </el-form-item>
        <el-form-item v-if="dialogMode === 'create'" label="密码">
          <el-input v-model="form.password" type="password" show-password />
        </el-form-item>
        <el-form-item label="昵称">
          <el-input v-model="form.nickname" />
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input v-model="form.email" />
        </el-form-item>
        <el-form-item label="角色">
          <el-select v-model="form.role" style="width: 100%" :disabled="!isSuperAdmin">
            <el-option :value="1" label="管理员" />
            <el-option :value="2" label="超级管理员" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" :disabled="!isSuperAdmin" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveAdmin" :disabled="!isSuperAdmin">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, watch, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminRequest } from '@/api/adminRequest'

const searchText = ref('')
const roleFilter = ref('all')
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const adminList = ref([])
const isLoading = ref(false)

const dialogVisible = ref(false)
const dialogMode = ref('create')
const form = reactive({
  uid: null,
  username: '',
  password: '',
  nickname: '',
  email: '',
  role: 1,
  status: 1,
})

const currentUserRole = ref(Number(localStorage.getItem('role') || 0))
const isSuperAdmin = computed(() => currentUserRole.value === 2)

function ensureSuperAdmin() {
  if (!isSuperAdmin.value) {
    ElMessage.warning('该操作仅超级管理员可用')
    return false
  }
  return true
}


async function fetchAdmins() {
  isLoading.value = true
  try {
    if (!isSuperAdmin.value) {
      adminList.value = []
      total.value = 0
      return
    }
    const roleParam = roleFilter.value === 'all' ? undefined : roleFilter.value
    const res = await adminRequest.get('/user/list', {
      params: {
        page: currentPage.value,
        size: pageSize.value,
        keyword: searchText.value || undefined,
        role: roleParam,
      },
    })
    if (res?.code !== 200) throw new Error(res?.message || '获取失败')
    const page = res.data || {}
    const filtered = Array.isArray(page.records)
        ? page.records.filter(item => item.role !== 0)
        : []
    adminList.value = filtered
    total.value = roleParam == null ? filtered.length : (page.total ?? filtered.length)
  } catch (error) {
    console.error('获取管理员列表失败', error)
    ElMessage.error(error?.message || '获取管理员列表失败')
  } finally {
    isLoading.value = false
  }
}

function handleSearch() {
  currentPage.value = 1
  fetchAdmins()
}

function resetSearch() {
  searchText.value = ''
  roleFilter.value = 'all'
  handleSearch()
}

function openAddDialog() {
  if (!ensureSuperAdmin()) return
  dialogMode.value = 'create'
  Object.assign(form, {
    uid: null,
    username: '',
    password: '',
    nickname: '',
    email: '',
    role: 1,
    status: 1,
  })
  dialogVisible.value = true
}

function editAdmin(row) {
  if (!ensureSuperAdmin()) return
  dialogMode.value = 'edit'
  Object.assign(form, {
    uid: row.uid,
    username: row.username,
    password: '',
    nickname: row.nickname,
    email: row.mail,
    role: row.role,
    status: row.status,
  })
  dialogVisible.value = true
}

async function saveAdmin() {
  if (!ensureSuperAdmin()) return
  if (!form.username || (!form.password && dialogMode.value === 'create')) {
    ElMessage.warning('请填写完整信息')
    return
  }
  try {
    if (dialogMode.value === 'create') {
      const res = await adminRequest.post('/user/add', {
        username: form.username,
        password: form.password,
        nickname: form.nickname,
        email: form.mail,
        mail: form.mail,
        role: form.role,
        status: form.status,
      })
      if (res?.code !== 200) throw new Error(res?.message || '添加失败')
      ElMessage.success('添加成功')
    } else {
      const payload = {
        username: form.username,
        nickname: form.nickname,
        mail: form.mail,
        role: form.role,
        status: form.status,
      }
      const res = await adminRequest.put(`/user/${form.uid}`, payload)
      if (res?.code !== 200) throw new Error(res?.message || '更新失败')
      ElMessage.success('更新成功')
    }
    dialogVisible.value = false
    fetchAdmins()
  } catch (error) {
    console.error('保存管理员失败', error)
    ElMessage.error(error?.message || '保存失败')
  }
}

async function deleteAdmin(row) {
  if (!ensureSuperAdmin()) return
  try {
    await ElMessageBox.confirm(`确定删除管理员【${row.nickname || row.username}】吗？`, '提示', {
      type: 'warning',
    })
    const res = await adminRequest.delete(`/user/${row.uid}`)
    if (res?.code !== 200) throw new Error(res?.message || '删除失败')
    ElMessage.success('删除成功')
    fetchAdmins()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除管理员失败', error)
      ElMessage.error(error?.message || '删除失败')
    }
  }
}

async function updateStatus(row, value) {
  if (!ensureSuperAdmin()) return
  try {
    const res = await adminRequest.put(`/user/${row.uid}`, { status: value, role: row.role })
    if (res?.code !== 200) throw new Error(res?.message || '更新失败')
    ElMessage.success('状态已更新')
  } catch (error) {
    row.status = value === 1 ? 0 : 1
    ElMessage.error(error?.message || '状态更新失败')
  }
}

watch([currentPage, pageSize], () => {
  fetchAdmins()
})

fetchAdmins()
</script>

<style scoped>
.admin-manage {
  padding: 10px;
}

.list-title {
  font-size: 20px;
  margin-bottom: 16px;
  font-weight: 600;
}

.toolbar {
  display: flex;
  gap: 10px;
  align-items: center;
  margin-bottom: 16px;
}

.pagination {
  margin-top: 16px;
  text-align: right;
}
</style>
