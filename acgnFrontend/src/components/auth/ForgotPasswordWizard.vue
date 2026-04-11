<template>
  <el-dialog v-model="visibleLocal" title="忘记密码" width="520px" :close-on-click-modal="false">
    <div v-if="step===1">
      <el-form :model="f1" :rules="r1" ref="f1Ref" label-width="96px">
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="f1.email" placeholder="请输入账号邮箱" />
        </el-form-item>
        <el-form-item label="验证码" prop="code">
          <div style="display:flex; gap:8px; width:100%;">
            <el-input v-model="f1.code" placeholder="请输入邮箱验证码" />
            <el-button :disabled="coolDown>0" :loading="sending" @click="sendCode">
              {{ coolDown>0 ? `${coolDown}s` : "获取验证码" }}
            </el-button>
          </div>
        </el-form-item>
      </el-form>
      <div style="text-align:right;">
        <el-button @click="visibleLocal=false">取消</el-button>
        <el-button type="primary" @click="nextStep">确认</el-button>
      </div>
    </div>

    <div v-else>
      <PasswordResetCore
          :email="f1.email"
          :need-code="true"
          :preset-code="f1.code"
          @success="handleCoreSuccess"
          @cancel="visibleLocal=false"
      />
    </div>
  </el-dialog>
</template>

<script setup>
import { ref, watch } from "vue"
import { ElMessage } from "element-plus"
import { useRouter } from "vue-router"
import { useEmailCode } from "@/js/useEmailCode.js"
import PasswordResetCore from "./PasswordResetCore.vue"
import request from "@/api/request.js"
import { saveAuth } from "@/js/auth"
import { useUserStore } from "@/js/user"

const props = defineProps({ modelValue: { type: Boolean, default: false } })
const emit = defineEmits(["update:modelValue", "success"])

const router = useRouter()
const visibleLocal = ref(props.modelValue)
watch(() => props.modelValue, v => visibleLocal.value = v)
watch(visibleLocal, v => emit("update:modelValue", v))

const step = ref(1)
const f1Ref = ref(null)
const f1 = ref({ email: "", code: "" })
const r1 = {
  email: [
    { required: true, message: "请输入邮箱", trigger: "blur" },
    { type: "email", message: "邮箱格式不正确", trigger: "blur" }
  ],
  code: [{ required: true, message: "请输入验证码", trigger: "blur" }]
}

const { sending, coolDown, send } = useEmailCode({ type: "login" })
const sendCode = async () => {
  const em = (f1.value.email || "").trim().toLowerCase()
  if (!em) return ElMessage.error("请先填写邮箱")
  f1.value.email = em
  await send(em)
}

let nexting = false
const nextStep = () => {
  if (nexting) return
  nexting = true
  f1Ref.value.validate((valid) => {
    if (!valid) { nexting = false; return }
    // 统一邮箱格式再进入第二步
    f1.value.email = (f1.value.email || "").trim().toLowerCase()
    step.value = 2
    nexting = false
  })
}

// PasswordResetCore 重置成功后：自动登录并进入 /home
const handleCoreSuccess = async ({ email, username, password }) => {
  try {
    const res = await request.post("/user/login", { username, password })
    if (res.code === 200) {
      const {
        token,
        accessToken,
        refreshToken,
        expiresAt,
        accessExpiresAt,
        refreshExpiresAt,
        user,
      } = res.data || {}
      if (user && (accessToken || token)) {
        saveAuth({
          token,
          accessToken,
          refreshToken,
          expiresAt,
          accessExpiresAt,
          refreshExpiresAt,
          user,
        })
        useUserStore().setUser(user)
      }
      visibleLocal.value = false
      emit("success")
      router.push("/home")
    } else {
      ElMessage.error(res.message || "登录失败")
    }
  } catch {
    ElMessage.error("网络异常")
  }
}
</script>

