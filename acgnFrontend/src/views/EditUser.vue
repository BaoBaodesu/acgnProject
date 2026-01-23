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

        <!-- 头像（点击头像选择图片） -->
        <el-form-item label="头像">
          <div class="avatar-box" @click="triggerSelectFile">
            <img
                v-if="displayAvatarUrl"
                :src="displayAvatarUrl"
                class="avatar"
                alt="avatar"
            />
            <div v-else class="avatar-uploader-icon">
              <el-icon><Plus /></el-icon>
            </div>
          </div>
          <input
              ref="fileInputRef"
              type="file"
              accept="image/*"
              class="hidden-file"
              @change="onFileChange"
          />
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
        <el-button type="warning" @click="pwdVisible = true">修改密码</el-button>
      </el-form>
    </el-card>

    <!-- 裁切弹窗 -->
    <el-dialog
        v-model="cropperVisible"
        title="裁切头像"
        width="600px"
        :close-on-click-modal="false"
        @closed="destroyCropper"
        @open="initCropper"
    >
      <div class="cropper-wrap">
        <img ref="cropperImgRef" :src="cropperPreviewUrl" alt="to-crop" class="cropper-img" />
      </div>
      <template #footer>
        <el-button @click="cancelCrop">取消</el-button>
        <el-button type="primary" @click="confirmCrop">确认上传</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="pwdVisible" title="修改密码" width="520px" :close-on-click-modal="false">
      <PasswordResetCore
          :email="form.email"
          :need-code="false"
          @success="() => { pwdVisible = false }"
          @cancel="pwdVisible = false"
      />
    </el-dialog>

  </div>
</template>

<script setup>
import { ref, reactive, onMounted, nextTick, computed } from "vue"
import { useRoute, useRouter } from "vue-router"
import { ElMessage } from "element-plus"
import { Plus } from "@element-plus/icons-vue"
import request, { BASE_URL } from "@/api/request.js"
import Cropper from "cropperjs"
import "cropperjs/dist/cropper.css"
import { useAvatarCropper } from "@/js/useAvatarCropper.js"
import { useUserStore } from "@/js/user.js"
import PasswordResetCore from "@/components/auth/PasswordResetCore.vue"
import { toIdString } from "@/js/id"

const pwdVisible = ref(false)
const userStore = useUserStore()
const route = useRoute()
const router = useRouter()

const formRef = ref(null)
const form = reactive({
  uid: null,
  nickname: "",
  avatar: "",     // 后端保存的头像相对或绝对路径
  gender: 2,
  email: "",
  phone: ""
})

// 记录旧头像路径，用于上传成功后删除旧文件
const oldAvatarPath = ref("")

// 校验规则
const rules = {
  nickname: [{ required: true, message: "请输入昵称", trigger: "blur" }],
  email: [
    { required: true, message: "请输入邮箱", trigger: "blur" },
    { type: "email", message: "邮箱格式不正确", trigger: "blur" }
  ],
  // phone: [
  //   { pattern: /^1[3-9]\d{9}$/, message: "手机号格式不正确", trigger: "blur" }
  // ]
}

// 展示头像 URL（相对路径拼 BASE_URL）
const displayAvatarUrl = computed(() => {
  if (!form.avatar) return ""
  return /^https?:\/\//i.test(form.avatar) ? form.avatar : `${BASE_URL}${form.avatar}`
})

// 加载用户原始数据
onMounted(async () => {
  const uid = toIdString(route.params.uid)
  form.uid = uid
  try {
    const res = await request.get(`/user/${uid}`)
    if (res.code === 200) {
      Object.assign(form, res.data || {})
      oldAvatarPath.value = form.avatar || ""
    } else {
      ElMessage.error(res.message || "获取用户信息失败")
    }
  } catch (e) {
    console.error("获取用户信息失败", e)
    ElMessage.error("获取用户信息失败")
  }
})

// 使用抽离的头像裁剪上传逻辑
const {
  fileInputRef,
  cropperVisible,
  cropperImgRef,
  cropperPreviewUrl,
  triggerSelectFile,
  onFileChange,
  initCropper,
  destroyCropper,
  cancelCrop,
  confirmCrop
} = useAvatarCropper({
  getUid: () => form.uid,
  getOldPath: () => oldAvatarPath.value,
  setNewPath: (url) => { form.avatar = url; oldAvatarPath.value = url },
  uploadUrl: "/user/upload/avatar",
  deleteUrl: "/user/delete/avatar",
  size: 400,
  toPNG: true
})



/* 资料保存 */
const submitForm = () => {
  formRef.value.validate(async (valid) => {
    if (!valid) return
    try {
      const uid = toIdString(route.params.uid)
      const res = await request.put(`/user/${uid}`, form)
      if (res.code === 200) {
        ElMessage.success("用户信息更新成功")
        router.push(`/user/${uid}`)
        userStore.setUser({
          uid: toIdString(form.uid),
          nickname: form.nickname,
          email: form.email,
          phone: form.phone,
          gender: form.gender,
          avatar: form.avatar,
        })
      } else {
        ElMessage.error(res.message || "更新失败")
      }
    } catch (e) {
      console.error("保存失败", e)
      ElMessage.error("请求失败，请稍后再试")
    }
  })
}

/* 返回 */
const goBack = () => {
  const uid = toIdString(route.params.uid)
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

/* 头像展示 */
.avatar-box {
  width: 120px;
  height: 120px;
  border: 1px dashed #d9d9d9;
  border-radius: 50%;
  cursor: pointer;
  overflow: hidden;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}
.avatar {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.avatar-uploader-icon {
  font-size: 28px;
  color: #8c939d;
  width: 100%;
  height: 100%;
  text-align: center;
  line-height: 120px;
}

/* 隐藏的文件选择 */
.hidden-file {
  display: none;
}

/* 裁切弹窗 */
.cropper-wrap {
  width: 100%;
  max-height: 60vh;
  overflow: hidden;
}
.cropper-img {
  display: block;
  max-width: 100%;
}

.edit-user-page {
  display: flex;
  justify-content: center;
  padding: 40px;
}
.edit-card { width: 600px; }
.avatar-box {
  width: 120px; height: 120px; border: 1px dashed #d9d9d9;
  border-radius: 50%; cursor: pointer; overflow: hidden;
  display: inline-flex; align-items: center; justify-content: center;
}
.avatar { width: 100%; height: 100%; object-fit: cover; }
.avatar-uploader-icon {
  font-size: 28px; color: #8c939d; width: 100%; height: 100%;
  text-align: center; line-height: 120px;
}
.hidden-file { display: none; }
.cropper-wrap { width: 100%; max-height: 60vh; overflow: hidden; }
.cropper-img { display: block; max-width: 100%; }
</style>
