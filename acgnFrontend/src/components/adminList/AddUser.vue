<template>
  <div class="add-user">
    <el-card>
      <h3 style="margin-bottom: 20px;">添加用户</h3>
      <el-form :model="form" :rules="rules" ref="formRef" label-width="100px">
        <!-- 用户账号 -->
        <el-form-item label="账号" prop="username">
          <el-input v-model="form.username" placeholder="请输入账号" />
        </el-form-item>

        <!-- 密码 -->
        <el-form-item label="密码" prop="password">
          <el-input v-model="form.password" type="password" placeholder="请输入密码" />
        </el-form-item>

        <!-- 昵称 -->
        <el-form-item label="昵称" prop="nickname">
          <el-input v-model="form.nickname" placeholder="请输入昵称" />
        </el-form-item>

        <!-- 邮箱 -->
        <el-form-item label="邮箱" prop="mail">
          <el-input v-model="form.mail" placeholder="请输入邮箱" />
        </el-form-item>

        <!-- 手机号 -->
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="form.phone" placeholder="请输入手机号" />
        </el-form-item>

        <!-- 性别 -->
        <el-form-item label="性别" prop="gender">
          <el-select v-model="form.gender" placeholder="选择性别">
            <el-option label="女" :value="0" />
            <el-option label="男" :value="1" />
            <el-option label="未知" :value="2" />
          </el-select>
        </el-form-item>

        <!-- 角色 -->
        <el-form-item label="角色" prop="role">
          <el-select v-model="form.role" placeholder="选择角色">
            <el-option label="普通用户" :value="0" />
            <el-option label="管理员" :value="1" />
            <el-option label="超级管理员" :value="2" />
          </el-select>
        </el-form-item>

        <!-- 会员 -->
        <el-form-item label="会员" prop="vip">
          <el-radio-group v-model="form.vip">
            <el-radio :label="0">普通</el-radio>
            <el-radio :label="1">会员</el-radio>
          </el-radio-group>
        </el-form-item>

        <!-- 状态 -->
        <el-form-item label="状态" prop="status">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" />
        </el-form-item>

        <!-- 头像上传（先预览，点提交时再上传） -->
        <el-form-item label="头像">
          <el-upload
              ref="uploadRef"
              class="avatar-uploader"
              :auto-upload="false"
              :show-file-list="false"
              :before-upload="beforeAvatarUpload"
              :on-change="handleAvatarChange"
          >
            <img v-if="previewAvatar" :src="previewAvatar" class="avatar-preview" />
            <el-icon v-else class="avatar-uploader-icon"><Plus /></el-icon>
          </el-upload>
        </el-form-item>

        <!-- 提交按钮 -->
        <el-form-item>
          <el-button type="primary" @click="handleSubmit">提交</el-button>
          <el-button @click="resetForm">重置</el-button>
        </el-form-item>

      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed } from "vue"
import { ElMessage } from "element-plus"
import request from "@/api/request.js"

const formRef = ref(null)
const uploadRef = ref(null)
const emit = defineEmits(["success"])

const previewAvatar = ref("")
const selectedFile = ref(null)

// 用户表单
const form = ref({
  uid: null,
  username: "",
  password: "",
  nickname: "",
  phone: "",
  mail: "",
  gender: 2,
  avatar: "",
  background: "",
  vip: 0,
  status: 1,
  role: 0,
})

const rules = {
  username: [{ required: true, message: "请输入账号", trigger: "blur" }],
  password: [{ required: true, message: "请输入密码", trigger: "blur" }],
  nickname: [{ required: true, message: "请输入昵称", trigger: "blur" }],
  mail: [{ type: "email", message: "请输入正确的邮箱", trigger: "blur" }],
  phone: [{ pattern: /^[0-9]{6,15}$/, message: "请输入正确的手机号", trigger: "blur" }]
}

// 选择文件后预览
const handleAvatarChange = (file) => {
  selectedFile.value = file.raw || null
  previewAvatar.value = selectedFile.value ? URL.createObjectURL(selectedFile.value) : ""
}

// 上传前校验
const beforeAvatarUpload = (file) => {
  const isImage = file.type.startsWith("image/")
  const isLt2M = file.size / 1024 / 1024 < 2
  if (!isImage) ElMessage.error("只能上传图片文件！")
  if (!isLt2M) ElMessage.error("图片大小不能超过 2MB！")
  return isImage && isLt2M
}


// 提交：先创建用户，再（如有头像）用 axios 手动上传
const handleSubmit = () => {
  formRef.value.validate(async (valid) => {
    if (!valid) return
    try {
      // 1) 先创建用户
      const res = await request.post("/user/add", form.value)
      if (res.code !== 200) {
        ElMessage.error(res.message || "添加失败")
        return
      }
      const newUser = res.data
      form.value.uid = newUser.uid

      // 2) 若选择了头像，手动 FormData 上传
      if (selectedFile.value) {
        const fd = new FormData()
        fd.append("file", selectedFile.value)
        fd.append("uid", String(newUser.uid))

        const up = await request.post("/user/upload/avatar", fd, {
          headers: { "Content-Type": "multipart/form-data" }
        })
        if (up.code !== 200) {
          ElMessage.error(up.message || "头像上传失败")
          return
        }
        // 后端返回的访问URL
        form.value.avatar = up.data
      }

      // 3) 所有流程完成后只提示一次成功
      emit("success")
      resetForm()
    } catch (e) {
      ElMessage.error("网络异常")
    }
  })
}

const resetForm = () => {
  formRef.value?.resetFields()
  previewAvatar.value = ""
  selectedFile.value = null
  form.value.uid = null
  uploadRef.value?.clearFiles?.()
}

</script>

<style scoped>
.add-user {
  padding: 20px;
  background: #fff;
  border-radius: 8px;
}
.avatar-preview {
  width: 80px;
  height: 80px;
  border-radius: 50%;
  display: block;
  object-fit: cover;
}
.avatar-uploader-icon {
  font-size: 28px;
  color: #8c939d;
  width: 80px;
  height: 80px;
  line-height: 80px;
  text-align: center;
  border: 1px dashed #d9d9d9;
  border-radius: 50%;
}
</style>
