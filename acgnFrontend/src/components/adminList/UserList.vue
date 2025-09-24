<template>
  <div class="user-list">
    <h3 class="list-title">用户列表</h3>
    <!-- 搜索栏 -->
    <div style="margin-bottom: 16px; display: flex; gap: 10px; align-items: center;">
      <!-- 输入框 -->
      <el-input
          v-model="searchText"
          placeholder="请输入Id/用户名/昵称/邮箱查询"
          clearable
          style="width: 250px;"
          @keyup.enter="fetchUsers"
      />
      <el-button type="primary" @click="fetchUsers">查询</el-button>
      <el-button @click="resetSearch">重置</el-button>

      <!-- 筛选按钮 -->
      <div class="filter" style="display: flex; gap: 8px; margin-left: 5%;">
        <el-button
            :type="roleFilter === null ? 'primary' : 'default'"
            @click="setRoleFilter(null)"
        >全部</el-button>

        <el-button
            :type="roleFilter === 0 ? 'primary' : 'default'"
            @click="setRoleFilter(0)"
        >普通用户</el-button>

        <el-button
            :type="roleFilter === 1 ? 'primary' : 'default'"
            @click="setRoleFilter(1)"
        >管理员</el-button>

        <el-button
            :type="roleFilter === 2 ? 'primary' : 'default'"
            @click="setRoleFilter(2)"
        >超级管理员</el-button>
      </div>


    </div>


    <!-- 用户表格 -->
    <el-table :data="userList" border stripe style="width: 100%;">
      <el-table-column prop="uid" label="UID" width="80" />
      <el-table-column prop="roleId" label="管理员ID" width="100" />
      <el-table-column prop="username" label="账号" width="140" />
      <el-table-column prop="nickname" label="昵称" width="120" />
      <el-table-column prop="mail" label="邮箱" width="200" />
      <el-table-column prop="phone" label="手机号" width="120" />
      <el-table-column prop="gender" label="性别" width="80">
        <template #default="scope">
          <span v-if="scope.row.gender === 0">女</span>
          <span v-else-if="scope.row.gender === 1">男</span>
          <span v-else>未知</span>
        </template>
      </el-table-column>
      <el-table-column prop="role" label="角色" width="120">
        <template #default="scope">
          <el-tag v-if="scope.row.role === 0">普通用户</el-tag>
          <el-tag type="warning" v-else-if="scope.row.role === 1">管理员</el-tag>
          <el-tag type="danger" v-else>超级管理员</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="vip" label="会员" width="100">
        <template #default="scope">
          <el-tag type="info" v-if="scope.row.vip === 0">普通</el-tag>
          <el-tag type="success" v-else>会员</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="100">
        <template #default="scope">
          <el-tag type="success" v-if="scope.row.status === 1">正常</el-tag>
          <el-tag type="danger" v-else>禁用</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="创建时间" width="180" />
      <el-table-column prop="lastLoginTime" label="最近登录" width="180" />
      <el-table-column label="操作" width="220" fixed="right">
        <template #default="scope">
          <el-button type="primary" size="small" @click="editUser(scope.row)">编辑</el-button>
          <el-button
              type="warning"
              size="small"
              @click="disableUser(scope.row)"
              v-if="scope.row.status === 1"
          >
            禁用
          </el-button>
          <el-button
              type="success"
              size="small"
              @click="enableUser(scope.row)"
              v-else
          >
            启用
          </el-button>
          <el-button type="danger" size="small" @click="deleteUser(scope.row.uid)">删除</el-button>
        </template>
      </el-table-column>

    </el-table>

    <!-- 分页 -->
    <div style="margin-top: 16px; text-align: right;">
      <el-pagination
          v-model:current-page="currentPage"
          v-model:page-size="pageSize"
          :total="total"
          layout="prev, pager, next, jumper"
          @current-change="fetchUsers"
      />
    </div>

    <!--编辑弹窗-->
    <el-dialog v-model="dialogVisible" title="编辑用户" width="500px">
      <el-form :model="editForm" label-width="100px">
        <el-form-item label="账号">
          <el-input v-model="editForm.username"/>
        </el-form-item>
        <el-form-item label="昵称">
          <el-input v-model="editForm.nickname" />
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input v-model="editForm.mail" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="editForm.phone" />
        </el-form-item>
        <el-form-item label="性别">
          <el-select v-model="editForm.gender" placeholder="选择性别">
            <el-option label="女" :value="0" />
            <el-option label="男" :value="1" />
            <el-option label="未知" :value="2" />
          </el-select>
        </el-form-item>
        <!-- 会员类型 -->
        <el-form-item label="会员">
          <el-select v-model="editForm.vip" placeholder="选择会员类型">
            <el-option label="普通" :value="0" />
            <el-option label="会员" :value="1" />
          </el-select>
        </el-form-item>
        <!-- 角色（仅超级管理员可编辑） -->
        <el-form-item label="角色">
          <el-select v-model="editForm.role" placeholder="选择角色" :disabled="currentUserRole !== 2">
            <el-option label="普通用户" :value="0" />
            <el-option label="管理员" :value="1" />
            <el-option label="超级管理员" :value="2" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="editForm.status" :active-value="1" :inactive-value="0" />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveUser">保存</el-button>
      </template>
    </el-dialog>


  </div>
</template>

<script setup>
import { ref, onMounted } from "vue"
import { ElMessage, ElMessageBox } from "element-plus"
import request from "@/api/request.js"

const userList = ref([])
const searchText = ref("")
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const dialogVisible = ref(false)
const editForm = ref({})
const roleFilter = ref(null)

// 当前登录用户的角色（这里假设你在登录时存到 localStorage 了）
const currentUserRole = parseInt(localStorage.getItem("role") || "2")


// 设置筛选
const setRoleFilter = (role) => {
  roleFilter.value = role
  fetchUsers()
}

// 获取用户数据
const fetchUsers = async () => {
  try {
    const res = await request.get("/user/list", {
      params: {
        page: currentPage.value,
        size: pageSize.value,
        keyword: searchText.value,
        role: roleFilter.value
      }
    })
    if (res.code === 200) {
      userList.value = res.data.records
      total.value = res.data.total
    } else {
      ElMessage.error(res.message || "获取用户失败")
    }
  } catch (e) {
    ElMessage.error("网络异常")
  }
}

// 重置搜索
const resetSearch = () => {
  searchText.value = ""
  roleFilter.value = null
  currentPage.value = 1
  fetchUsers()
}

// 打开编辑
const editUser = (row) => {
  editForm.value = { ...row }
  dialogVisible.value = true
}

// 保存修改
const saveUser = async () => {
  try {
    const res = await request.put("/user/update", editForm.value)
    if (res.code === 200) {
      ElMessage.success("用户更新成功")
      dialogVisible.value = false
      fetchUsers()
    } else {
      ElMessage.error(res.message || "更新失败")
    }
  } catch (e) {
    ElMessage.error("网络异常")
  }
}

// 删除用户
const deleteUser = async (uid) => {
  try {
    await ElMessageBox.confirm("确认删除该用户吗？", "提示", { type: "warning" })
    const res = await request.delete(`/user/${uid}`)
    if (res.code === 200) {
      ElMessage.success("删除成功")
      fetchUsers()
    } else {
      ElMessage.error(res.message || "删除失败")
    }
  } catch (e) {
    // 点击取消不会进入
  }
}

// 禁用用户
const disableUser = async (row) => {
  try {
    const res = await request.put("/user/update", {
      ...row,
      status: 0 // 设置为禁用
    })
    if (res.code === 200) {
      ElMessage.success("账号已禁用")
      fetchUsers()
    } else {
      ElMessage.error(res.message || "禁用失败")
    }
  } catch (e) {
    ElMessage.error("网络异常")
  }
}

// 启用用户
const enableUser = async (row) => {
  try {
    const res = await request.put("/user/update", {
      ...row,
      status: 1 // 设置为启用
    })
    if (res.code === 200) {
      ElMessage.success("账号已启用")
      fetchUsers()
    } else {
      ElMessage.error(res.message || "启用失败")
    }
  } catch (e) {
    ElMessage.error("网络异常")
  }
}


onMounted(() => {
  fetchUsers()
})
</script>

<style scoped>
.user-list {
  padding: 20px;
  background: #fff;
  border-radius: 8px;
}
</style>
