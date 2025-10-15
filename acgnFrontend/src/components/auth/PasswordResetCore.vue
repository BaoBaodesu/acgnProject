<template>
  <el-form :model="form" :rules="rules" ref="formRef" label-width="96px">
    <el-form-item label="邮箱">
      <el-input v-model="emailLocal" disabled />
    </el-form-item>

    <el-form-item label="用户名">
      <el-input v-model="username" placeholder="自动显示用户名" disabled />
    </el-form-item>

    <!-- needCode=false 时不显示验证码 -->
    <el-form-item label="验证码" prop="code" v-if="showCode">
      <el-input v-model="form.code" placeholder="请输入验证码" />
    </el-form-item>

    <el-form-item label="新密码" prop="password">
      <el-input v-model="form.password" type="password" placeholder="请输入新密码" />
    </el-form-item>

    <el-form-item label="确认密码" prop="confirm">
      <el-input v-model="form.confirm" type="password" placeholder="请再次输入新密码" />
    </el-form-item>

    <div style="text-align:right;">
      <el-button @click="$emit('cancel')">取消</el-button>
      <el-button type="primary" :loading="submitting" :disabled="submitting" @click="onSubmit">
        确定
      </el-button>
    </div>
  </el-form>
</template>

<script setup>
import { ref, watch, onMounted, computed } from "vue"
import { ElMessage } from "element-plus"
import request from "@/api/request.js"

const props = defineProps({
  email: { type: String, required: true },  // 用于展示用户名
  needCode: { type: Boolean, default: true },
  presetCode: { type: String, default: "" }
})
const emit = defineEmits(["success", "cancel"])

const formRef = ref(null)
const emailLocal = ref((props.email || "").trim().toLowerCase())
const username = ref("")
const form = ref({
  code: props.presetCode || "",
  password: "",
  confirm: ""
})
const showCode = computed(() => props.needCode)

const rules = {
  code: props.needCode ? [{ required: true, message: "请输入验证码", trigger: "blur" }] : [],
  password: [{ required: true, message: "请输入新密码", trigger: "blur" }],
  confirm: [
    { required: true, message: "请确认新密码", trigger: "blur" },
    {
      validator: (_, v, cb) => {
        if (!v) return cb()
        if (v !== form.value.password) return cb(new Error("两次输入的密码不一致"))
        cb()
      }, trigger: "blur"
    }
  ]
}

let fetchStamp = 0
const fetchUsername = async () => {
  const em = (emailLocal.value || "").trim().toLowerCase()
  if (!em) return
  emailLocal.value = em
  const stamp = ++fetchStamp
  try {
    const res = await request.get("/user/getByEmail", { params: { email: em } })
    if (stamp !== fetchStamp) return
    if (res.code === 200 && res.data) {
      username.value = res.data.username || ""
    } else {
      username.value = ""
    }
  } catch {
    if (stamp !== fetchStamp) return
    username.value = ""
  }
}

onMounted(fetchUsername)
watch(() => props.email, v => {
  emailLocal.value = (v || "").trim().toLowerCase()
  fetchUsername()
})

const submitting = ref(false)
const onSubmit = () => {
  if (submitting.value) return
  formRef.value.validate(async (valid) => {
    if (!valid) return
    submitting.value = true
    try {
      const em = (emailLocal.value || "").trim().toLowerCase()

      // 关键分支：needCode=false 走“无验证码修改密码”接口
      const res = props.needCode
          ? await request.post("/user/resetPassword", {
            email: em,
            code: form.value.code,
            newPassword: form.value.password
          })
          : await request.post("/user/changePassword", {
            newPassword: form.value.password
          })

      if (res.code !== 200) {
        ElMessage.error(res.message || "修改失败")
        return
      }
      ElMessage.success("密码已修改")
      emit("success", { email: em, username: username.value, password: form.value.password })
    } catch {
      ElMessage.error("网络异常")
    } finally {
      submitting.value = false
    }
  })
}
</script>
