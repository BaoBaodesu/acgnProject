<template>
  <div class="edit-user-page">
    <el-card class="edit-card">
      <h2>编辑用户信息</h2>

      <el-form
          :model="form"
          :rules="rules"
          ref="formRef"
          label-width="100px"
      >
        <!-- 昵称 -->
        <el-form-item label="昵称" prop="nickname">
          <el-input v-model="form.nickname" />
        </el-form-item>

        <!-- 头像 -->
        <el-form-item label="头像">
          <el-upload
              class="avatar-uploader"
              action="#"
              :show-file-list="false"
              :on-change="handleAvatarChange"
          >
            <img v-if="form.avatar" :src="form.avatar" class="avatar" />
            <el-icon v-else class="avatar-uploader-icon">
              <Plus />
            </el-icon>
          </el-upload>
        </el-form-item>

        <!-- 性别 -->
        <el-form-item label="性别" prop="gender">
          <el-radio-group v-model="form.gender">
            <el-radio :label="1">男</el-radio>
            <el-radio :label="0">女</el-radio>
            <el-radio :label="2">未知</el-radio>
          </el-radio-group>
        </el-form-item>

        <!-- 邮箱 -->
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="form.email" />
        </el-form-item>

        <!-- 电话 -->
        <el-form-item label="电话" prop="phone">
          <el-input v-model="form.phone" />
        </el-form-item>

        <!-- 按钮 -->
        <el-form-item>
          <el-button type="primary" @click="submitForm">保存</el-button>
          <el-button @click="goBack">取消</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from "vue"
import { useRoute, useRouter } from "vue-router"
import { ElMessage } from "element-plus"
import { Plus } from "@element-plus/icons-vue"
import request, { BASE_URL } from "@/api/request.js"

const route = useRoute()
const router = useRouter()

const formRef = ref(null)
const form = reactive({
  nickname: "",
  avatar: "",
  gender: 2,
  email: "",
  phone: ""
})

// 校验规则
const rules = {
  nickname: [{ required: true, message: "请输入昵称", trigger: "blur" }],
  email: [
    { required: true, message: "请输入邮箱", trigger: "blur" },
    { type: "email", message: "邮箱格式不正确", trigger: "blur" }
  ],
  phone: [
    { pattern: /^1[3-9]\d{9}$/, message: "手机号格式不正确", trigger: "blur" }
  ]
}

// 加载用户原始数据
onMounted(async () => {
  const uid = route.params.uid
  try {
    const res = await request.get(`/user/${uid}`)
    if (res.code === 200) {
      Object.assign(form, res.data)
    }
  } catch (e) {
    console.error("获取用户信息失败", e)
  }
})

// 头像上传逻辑（这里仅预览）
const handleAvatarChange = (file) => {
  const reader = new FileReader()
  reader.onload = (e) => {
    form.avatar = e.target.result // 真实场景应传给后端
  }
  reader.readAsDataURL(file.raw)
}

// 保存
const submitForm = () => {
  formRef.value.validate(async (valid) => {
    if (!valid) return
    try {
      const uid = route.params.uid
      const res = await request.put(`/user/${uid}`, form)
      if (res.code === 200) {
        ElMessage.success("用户信息更新成功")
        router.push(`/user/${uid}`)
      } else {
        ElMessage.error(res.message || "更新失败")
      }
    } catch (e) {
      console.error("保存失败", e)
      ElMessage.error("请求失败，请稍后再试")
    }
  })
}

// 返回
const goBack = () => {
  const uid = route.params.uid
  router.push(`/user/${uid}`)
}
</script>

<style scoped>
.edit-user-page {
  display: flex;
  justify-content: center;
  padding: 40px;
}
.edit-card {
  width: 600px;
}
.avatar {
  width: 100px;
  height: 100px;
  border-radius: 50%;
}
.avatar-uploader .el-upload {
  border: 1px dashed #d9d9d9;
  border-radius: 6px;
  cursor: pointer;
  overflow: hidden;
}
.avatar-uploader-icon {
  font-size: 28px;
  color: #8c939d;
  width: 100px;
  height: 100px;
  text-align: center;
  line-height: 100px;
}
</style>
