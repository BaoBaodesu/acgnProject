<template>
  <div class="user-list">
    <h3 class="list-title">用户列表</h3>
    <el-alert
        v-if="!isSuperAdmin"
        class="permission-alert"
        type="warning"
        show-icon
        title="仅超级管理员可以对用户进行修改或角色管理"
    />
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

      <!-- 添加用户按钮 -->
      <el-button type="success" @click="openAddDialog" :disabled="!isSuperAdmin">添加用户</el-button>

    </div>

    <!-- 用户表格 -->
    <div class="table-wrapper">
      <el-table :data="userList" border stripe style="width: 100%;" class="el-table">
        <el-table-column prop="uid" label="UID" min-width="50" />
        <el-table-column prop="roleId" label="管理员ID" width="90" />
        <el-table-column prop="username" label="账号" width="100" />
        <el-table-column prop="nickname" label="昵称" width="100" />
        <el-table-column label="头像" min-width="100">
          <template #default="scope">
            <el-avatar
                :src="scope.row.avatar ? `${BASE_URL}${scope.row.avatar}` : defaultAvatar"
                size="large"
                shape="circle"
                style="cursor: pointer"
                @click="openAvatarDialog(scope.row)"
            />
          </template>
        </el-table-column>
        <el-table-column prop="email" label="邮箱" width="160" />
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
        <el-table-column prop="vip" label="会员" width="80">
          <template #default="scope">
            <el-tag type="success" v-if="isVipActiveRow(scope.row)">会员</el-tag>
            <el-tag type="info" v-else>普通</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="vipExpireTime" label="到期时间" width="180">
          <template #default="scope">
            <span v-if="isVipActiveRow(scope.row)">
              {{ scope.row.vipExpireTime ? formatVipExpireTime(scope.row.vipExpireTime) : '永久' }}
            </span>
            <span v-else>--</span>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="80">
          <template #default="scope">
            <el-tag type="success" v-if="scope.row.status === 1">正常</el-tag>
            <el-tag type="danger" v-else>禁用</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="pointsBalance" label="当前点数" width="100">
          <template #default="scope">
            <span class="font-semibold text-blue-600">
              {{ scope.row.pointsBalance ?? 0 }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="160" />
        <el-table-column prop="lastLoginTime" label="最近登录" width="160" />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="scope">
            <div class="op-actions">
              <el-button type="primary" size="small" @click="editUser(scope.row)" :disabled="!isSuperAdmin">编辑</el-button>
              <el-button
                  type="warning"
                  size="small"
                  @click="disableUser(scope.row)"
                  v-if="scope.row.status === 1"
                  :disabled="!isSuperAdmin || isSelfRow(scope.row)"
              >
                禁用
              </el-button>
              <el-button
                  type="success"
                  size="small"
                  @click="enableUser(scope.row)"
                  v-else
                  :disabled="!isSuperAdmin"
              >
                启用
              </el-button>
              <el-button
                  type="success"
                  size="small"
                  @click="openAddPointsDialog(scope.row)"
                  :disabled="!isSuperAdmin"
              >
                点数
              </el-button>
              <el-button
                  type="danger"
                  size="small"
                  @click="deleteUser(scope.row.uid)"
                  :disabled="!isSuperAdmin || isSelfRow(scope.row)"
              >
                删除
              </el-button>
            </div>
          </template>
        </el-table-column>

      </el-table>

    </div>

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

    <!-- 添加用户弹窗 -->
    <el-dialog v-model="addDialogVisible" title="添加用户" width="600px" destroy-on-close>
      <AddUser embedded @success="handleAddSuccess" />
    </el-dialog>

    <!--编辑用户弹窗-->
    <el-dialog v-model="dialogVisible" title="编辑用户" width="500px">
      <el-form :model="editForm" label-width="100px">
        <el-form-item label="账号">
          <el-input v-model="editForm.username"/>
        </el-form-item>
        <el-form-item label="昵称">
          <el-input v-model="editForm.nickname" />
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input v-model="editForm.email" />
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
        <!-- 会员到期时间（vip=1 时可选，留空表示永久） -->
        <el-form-item label="会员到期时间" v-if="editForm.vip === 1">
          <el-date-picker
              v-model="editForm.vipExpireTime"
              type="datetime"
              placeholder="选择到期时间，留空为永久"
              value-format="YYYY-MM-DD HH:mm:ss"
              format="YYYY-MM-DD HH:mm:ss"
              clearable
              style="width: 100%;"
          />
        </el-form-item>
        <!-- 角色（仅超级管理员可编辑） -->
        <el-form-item label="角色">
          <el-select v-model="editForm.role" placeholder="选择角色" :disabled="!isSuperAdmin">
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

    <!-- 头像上传&裁剪弹窗（外链式 + 裁剪 1:1，统一转PNG） -->
    <el-dialog v-model="cropperVisible" title="更换头像" width="600px" :close-on-click-modal="false"
               @open=""
               @closed="destroyCropper">
      <div style="margin-bottom:12px;">
        <el-button type="primary" @click="triggerSelectFile">选择图片</el-button>
        <input ref="fileInputRef" type="file" accept="image/*" class="hidden-file" @change="onFileChange" />
      </div>

      <div class="cropper-wrap" v-if="cropperPreviewUrl">
        <img ref="cropperImgRef" :src="cropperPreviewUrl" alt="to-crop" class="cropper-img" @load="initCropper" />
      </div>
      <div v-else class="cropper-placeholder">请选择一张图片进行裁剪</div>

      <template #footer>
        <el-button @click="cancelCrop">取消</el-button>
        <el-button type="primary" @click="confirmUploadFromDialog">确定</el-button>
      </template>
    </el-dialog>

    <!-- 为用户增加点数 -->
    <el-dialog v-model="addPointsDialogVisible" title="为用户增加点数" width="420px">
      <div class="mb-3 text-sm text-gray-600">
        用户：<strong>{{ addPointsForm.username }}</strong>（UID: {{ addPointsForm.uid }}）<br />
        当前点数：<strong>{{ addPointsForm.currentPoints }}</strong>
      </div>
      <el-form :model="addPointsForm" label-width="100px">
        <el-form-item label="增加点数">
          <el-input-number
              v-model="addPointsForm.delta"
              :min="1"
              :step="10"
              controls-position="right"
              style="width: 200px;"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="addPointsDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmAddPoints">确定</el-button>
      </template>
    </el-dialog>

  </div>
</template>

<script setup>
import { ref, onMounted, computed } from "vue"
import { ElMessage, ElMessageBox } from "element-plus"
import { BASE_URL } from "@/api/request.js"
import { adminRequest } from "@/api/adminRequest"
import AddUser from "@/components/adminList/AddUser.vue"
import { useAvatarCropper } from "@/js/useAvatarCropper.js"
import { Plus } from "@element-plus/icons-vue"


const userList = ref([])
const searchText = ref("")
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const dialogVisible = ref(false)
const editForm = ref({})
const roleFilter = ref(null)
const defaultAvatar = "/src/assets/avatar.png"
const currentUser = ref(null)
const previewAvatar = ref("")
const uploadRef = ref(null)
const avatarDialogVisible = ref(false)
const oldAvatar = ref("")

// ===== 头像裁剪上传：使用外链式组合函数 =====
const {
  fileInputRef,
  cropperVisible,
  cropperImgRef,
  cropperPreviewUrl,
  triggerSelectFile,
  onFileChange,     // 选择文件后会弹窗并准备裁剪
  initCropper,
  destroyCropper,
  cancelCrop,
  confirmCrop       // 真正执行：裁剪 -> 上传 -> 删除旧图 -> setNewPath
} = useAvatarCropper({
  getUid: () => currentUser.value?.uid,
  getOldPath: () => oldAvatar.value,
  setNewPath: (url) => {
    // 更新表格里当前行的头像字段
    if (currentUser.value) currentUser.value.avatar = url
  },
  uploadUrl: "/user/upload/avatar",   // 按你的后端路由调整；若走代理可写 /api/user/upload/avatar
  deleteUrl: "/user/delete/avatar",   // 同上
  requestClient: adminRequest,
  size: 400,
  toPNG: true                         // 统一导出为 PNG
})


// 当前登录用户的角色与 UID
const currentUserRole = ref(Number(localStorage.getItem("role") || 0))
const currentUid = ref(Number(localStorage.getItem("uid") || 0))
const isSuperAdmin = computed(() => currentUserRole.value === 2)
const isSelfRow = (row) => row && row.uid === currentUid.value

const ensureSuperAdmin = () => {
  if (!isSuperAdmin.value) {
    ElMessage.warning("该操作仅超级管理员可用")
    return false
  }
  return true
}
// 设置筛选
const setRoleFilter = (role) => {
  roleFilter.value = role
  fetchUsers()
}

// 获取用户数据
const fetchUsers = async () => {
  try {
    const res = await adminRequest.get("/user/list", {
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
  const normalized = { ...row }
  // 会员已过期时，管理端按“非会员”展示，避免误导
  if (normalized.vip === 1 && !isVipActiveRow(normalized)) {
    normalized.vip = 0
    normalized.vipExpireTime = null
  }
  editForm.value = normalized
  dialogVisible.value = true
}

// 数据和方法同之前，额外添加：
const addDialogVisible = ref(false)

// 打开添加用户弹窗
const openAddDialog = () => {
  addDialogVisible.value = true
}

// 监听 AddUser 添加成功
const handleAddSuccess = () => {
  ElMessage.success("用户添加成功")
  addDialogVisible.value = false
  fetchUsers() // 刷新用户列表
}

// 为用户加点数
const addPointsDialogVisible = ref(false)
const addPointsForm = ref({
  uid: null,
  username: "",
  currentPoints: 0,
  delta: 10,
  rawUser: null
})

const openAddPointsDialog = (row) => {
  addPointsForm.value = {
    uid: row.uid,
    username: row.username || row.nickname || `UID ${row.uid}`,
    currentPoints: Number(row.pointsBalance || 0),
    delta: 10,
    rawUser: { ...row }
  }
  addPointsDialogVisible.value = true
}

const confirmAddPoints = async () => {
  const delta = Number(addPointsForm.value.delta || 0)
  if (!Number.isInteger(delta) || delta <= 0) {
    ElMessage.warning("增加点数必须为大于 0 的整数")
    return
  }

  const basePoints = Number(addPointsForm.value.currentPoints || 0)
  const newPoints = basePoints + delta
  const userPayload = {
    ...addPointsForm.value.rawUser,
    pointsBalance: newPoints
  }

  try {
    const res = await adminRequest.put("/user/update", userPayload)
    if (res.code === 200) {
      ElMessage.success(`已为用户增加 ${delta} 点，当前点数：${newPoints}`)
      addPointsDialogVisible.value = false
      fetchUsers()
    } else {
      ElMessage.error(res.message || "增加点数失败")
    }
  } catch (e) {
    ElMessage.error("网络异常")
  }
}

// 保存修改
const saveUser = async () => {
  try {
    // 非会员时清空到期时间，避免残留
    if (editForm.value.vip !== 1) {
      editForm.value.vipExpireTime = null
    }

    const res = await adminRequest.put("/user/update", editForm.value)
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
    const res = await adminRequest.delete(`/user/${uid}`)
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
    const res = await adminRequest.put("/user/update", {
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
    const res = await adminRequest.put("/user/update", {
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

// 打开弹窗
const openAvatarDialog = (row) => {
  currentUser.value = row
  oldAvatar.value = row.avatar || ""   // 记住旧图路径
  // 每次打开先重置 上一次选择的预览
  if (cropperPreviewUrl.value) {
    cropperPreviewUrl.value = ""
    destroyCropper()
  }
  cropperVisible.value = true
}

// 选择文件后预览
const handleAvatarChange = (file) => {
  previewAvatar.value = URL.createObjectURL(file.raw)
}

const confirmUploadFromDialog = async () => {
  try {
    const newUrl = await confirmCrop() // 内部：裁剪->PNG->上传->删旧图->setNewPath
    if (newUrl) {
      // 如果你的后端 uploadAvatar 已经写入 DB（从你给的 Java 看就是如此），这里无需再额外 put /user/update
      ElMessage.success("头像更新成功")
      cropperVisible.value = false
      fetchUsers() // 刷新列表
    }
  } catch (e) {
    ElMessage.error(e?.message || "头像更新失败")
  }
}


// 上传前校验
const beforeAvatarUpload = (file) => {
  const isImage = file.type.startsWith("image/")
  const isLt2M = file.size / 1024 / 1024 < 2
  if (!isImage) {
    ElMessage.error("只能上传图片文件！")
  }
  if (!isLt2M) {
    ElMessage.error("图片大小不能超过 2MB！")
  }
  return isImage && isLt2M
}

// 确认上传
const confirmUpload = () => {
  if (!uploadRef.value) return
  uploadRef.value.submit()   // 手动触发上传
}

// 上传成功
const handleAvatarSuccess = async (response) => {
  const newAvatarUrl = response.data

  try {
    // 更新数据库
    const res = await adminRequest.put("/user/update", {
      ...currentUser.value,
      avatar: newAvatarUrl
    })

    if (res.code === 200) {
      ElMessage.success("头像更新成功")
      avatarDialogVisible.value = false

      // 删除旧头像
      if (oldAvatar.value) {
        await adminRequest.delete("/user/delete/avatar", {
          params: { path: oldAvatar.value }
        })
      }

      fetchUsers() // 刷新用户列表
    } else {
      ElMessage.error(res.message || "头像更新失败")
    }
  } catch (e) {
    ElMessage.error("网络异常")
  }
}
onMounted(() => {
  fetchUsers()
})

const formatVipExpireTime = (value) => {
  if (!value) return ""
  return String(value).replace("T", " ").slice(0, 19)
}

const parseVipExpireToDate = (value) => {
  if (!value) return null
  if (value instanceof Date) return value
  const s = String(value).trim()
  if (!s) return null
  // 兼容后端返回 "2026-04-30 00:25:09" 或 "2026-04-30T00:25:09"
  const normalized = s.replace("T", " ").replace(/\.\d+$/, "")
  const d = new Date(normalized.replace(/-/g, "/"))
  return Number.isNaN(d.getTime()) ? null : d
}

const isVipActiveRow = (row) => {
  const vip = Number(row?.vip ?? 0)
  if (vip !== 1) return false
  const expire = parseVipExpireToDate(row?.vipExpireTime)
  // expire 为空 => 永久会员
  if (!expire) return true
  return expire.getTime() > Date.now()
}
</script>

<style scoped>
.user-list {
  padding: 20px;
  background: #fff;
  border-radius: 8px;
}

.list-title {
  margin: 0 0 12px;
  font-size: 18px;
  font-weight: 600;
  color: #303133;
}

.permission-alert {
  margin-bottom: 12px;
}


.table-wrapper {
  width: 100%;
  overflow-x: auto;
}

.el-table {
  table-layout: auto !important;
}

.el-table :deep(.el-table__header th) {
  background-color: #f5f7fa;
  font-weight: 600;
  color: #303133;
}

.op-actions {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 4px 8px;
}

.op-actions .el-button {
  margin: 0;
  width: 100%;
}

@media (max-width: 1100px) {
  .el-table {
    font-size: 12px;
  }
  .el-avatar {
    width: 32px;
    height: 32px;
  }
}
.avatar-uploader {
  display: flex;
  justify-content: center;
  align-items: center;
  cursor: pointer;
}

.avatar-preview {
  width: 120px;
  height: 120px;
  border-radius: 50%;
  display: block;
  border: 1px solid #bfbfbf;
}

.avatar-uploader-icon {
  font-size: 28px;
  color: #8c939d;
  width: 120px;
  height: 120px;
  line-height: 120px;
  text-align: center;
  border: 1px dashed #d9d9d9;
  border-radius: 50%;
}

.hidden-file { display: none; }
.cropper-wrap { width: 100%; max-height: 60vh; overflow: hidden; }
.cropper-img { display: block; max-width: 100%; }
.cropper-placeholder {
  width: 100%;
  height: 240px;
  border: 1px dashed #d9d9d9;
  border-radius: 8px;
  display: flex; align-items: center; justify-content: center;
  color: #909399;
}


</style>
