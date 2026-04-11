<template>
  <div class="login-register-wrapper">
    <div class="login-register-container">
      <!-- 左侧看板娘 -->
      <div class="left-panel">
        <img src="@/assets/images/sakihand.jpg" alt="看板娘" class="kanban-img" />
      </div>

      <!-- 右侧表单区域 -->
      <div class="right-panel">
        <div class="form-box">
          <el-tabs v-model="activeTab" stretch class="form-tabs">
            <!-- 登录 -->
            <el-tab-pane label="用户登录" name="login">
              <div class="form-body">
                <el-form :model="loginForm"
                         ref="loginFormRef"
                         label-width="80px"
                         @keyup.enter.native="handleLogin"
                >

                  <!-- 登录方式选择 -->
                  <el-form-item label="登录方式">
                    <el-select v-model="loginForm.loginType" placeholder="请选择">
                      <el-option label="账号密码登录" value="account" />
                      <el-option label="邮箱验证码登录" value="email" />
                    </el-select>
                  </el-form-item>

                  <!-- 账号登录 -->
                  <template v-if="loginForm.loginType === 'account'">
                    <el-form-item label="账号">
                      <el-input v-model="loginForm.account" placeholder="请输入账号" />
                    </el-form-item>
                    <el-form-item label="密码">
                      <el-input v-model="loginForm.password" type="password" placeholder="请输入密码"  show-password />
                    </el-form-item>
                    <div style="text-align:right; margin-top:8px;">
                      <el-button link type="primary" @click="forgotVisible = true">忘记密码?</el-button>
                    </div>
                    <ForgotPasswordWizard v-model="forgotVisible" />
                  </template>

                  <!-- 邮箱验证码登录 -->
                  <template v-if="loginForm.loginType === 'email'">
                    <el-form-item label="邮箱">
                      <el-input v-model="loginForm.email" placeholder="请输入邮箱" />
                    </el-form-item>
                    <el-form-item label="验证码">
                      <div style="display: flex; gap: 10px;">
                        <el-input v-model="loginForm.code" placeholder="请输入验证码" />
                        <el-button type="primary" class="code-btn" :disabled="codeCountdown > 0" @click="sendEmailCode">
                          {{ codeCountdown > 0 ? codeCountdown + 's后重试' : '获取验证码' }}
                        </el-button>
                      </div>
                    </el-form-item>
                  </template>

                  <el-form-item>
                    <el-button type="primary" @click="handleLogin">登录</el-button>
                    <el-button @click="activeTab = 'register'">去注册</el-button>
                  </el-form-item>
                </el-form>
              </div>
            </el-tab-pane>

            <!-- 注册 -->
            <el-tab-pane label="用户注册" name="register">
              <div class="form-body">
                <el-form :model="registerForm" ref="registerFormRef" label-width="100px">

                  <!-- 用户名 -->
                  <el-form-item label="用户名">
                    <el-input v-model="registerForm.username" placeholder="请输入用户名" />
                  </el-form-item>

                  <!-- 密码 -->
                  <el-form-item label="密码">
                    <el-input v-model="registerForm.password" type="password" placeholder="请输入密码" show-password />
                  </el-form-item>

                  <!-- 确认密码 -->
                  <el-form-item label="确认密码" :error="confirmPasswordError">
                    <el-input
                        v-model="registerForm.confirmedPassword"
                        type="password"
                        placeholder="请再次输入密码"
                        @blur="validateConfirmPassword"
                        show-password
                    />
                  </el-form-item>

                  <!-- 邮箱（关闭格式校验，只校验非空） -->
                  <el-form-item label="邮箱">
                    <el-input v-model="registerForm.email" placeholder="请输入邮箱" />
                  </el-form-item>

                  <!-- 邮箱验证码 -->
                  <el-form-item label="验证码">
                    <div style="display: flex; gap: 10px;">
                      <el-input v-model="registerForm.code" placeholder="请输入验证码" />
                      <el-button type="primary" class="code-btn" :disabled="codeCountdown > 0" @click="sendEmailCode">
                        {{ codeCountdown > 0 ? codeCountdown + 's后重试' : '获取验证码' }}
                      </el-button>
                    </div>
                  </el-form-item>

                  <!-- 提交按钮 -->
                  <el-form-item>
                    <el-button type="primary" @click="handleRegister">注册</el-button>
                    <el-button @click="activeTab = 'login'">去登录</el-button>
                  </el-form-item>
                </el-form>
              </div>
            </el-tab-pane>


          </el-tabs>
        </div>
      </div>

      <!-- 管理员登录按钮 -->
      <el-button class="admin-btn" type="warning" @click="goAdminLogin">
        管理员登录
      </el-button>
    </div>
  </div>
</template>

<script setup>
import { ref, onBeforeUnmount, watch } from "vue";
import { useRouter } from "vue-router";
import { ElMessage } from "element-plus";
import request from "@/api/request";
import ForgotPasswordWizard from "@/components/auth/ForgotPasswordWizard.vue"

// 新增：引入认证与用户仓库工具
import { saveAuth, scheduleAutoLogout, clearAuth, isAdminRole } from '@/js/auth';
import { useUserStore } from '@/js/user';

const forgotVisible = ref(false)
const router = useRouter();
const activeTab = ref("login");

// 登录表单
const loginForm = ref({
  loginType: "account",
  account: "",
  password: "",
  email: "",
  code: ""
})

// 注册表单
const registerForm = ref({
  username: "",
  password: "",
  confirmedPassword: "",
  email: "",
  code: ""
});

watch(activeTab, (newVal) => {
  if (newVal === "login") {
    // 切换到登录时清空注册表单
    registerForm.value.username = ""
    registerForm.value.password = ""
    registerForm.value.confirmedPassword = ""
    registerForm.value.email = ""
    registerForm.value.code = ""
  } else if (newVal === "register") {
    // 切换到注册时清空登录表单
    loginForm.value.account = ""
    loginForm.value.password = ""
    loginForm.value.email = ""
    loginForm.value.code = ""
    loginForm.value.loginType = "account" // 重置登录方式
  }
})

// 确认密码校验
const confirmPasswordError = ref("")
const validateConfirmPassword = () => {
  if (
      registerForm.value.confirmedPassword &&
      registerForm.value.confirmedPassword !== registerForm.value.password
  ) {
    confirmPasswordError.value = "两次输入的密码不一致"
  } else {
    confirmPasswordError.value = ""
  }
}

// 验证码倒计时
const codeCountdown = ref(0)
let timer = null
const clearTimer = () => {
  if (timer) {
    clearInterval(timer)
    timer = null
  }
}
onBeforeUnmount(() => clearTimer())

// 发送邮箱验证码
const sendEmailCode = async () => {
  const isLogin = activeTab.value === "login"
  const email = isLogin ? loginForm.value.email : registerForm.value.email
  const role = isLogin ? 0 : 0  // 普通用户注册 role=0，如果是管理员注册要传 1/2

  if (!email) {
    ElMessage.error("请输入邮箱")
    return
  }

  try {
    const res = await request.post("/user/sendEmailCode", {
      email,
      type: isLogin ? "login" : "register",
      role
    })
    if (res.code === 200) {
      ElMessage.success(res.message || "验证码已发送")
      clearTimer()
      codeCountdown.value = 60
      timer = setInterval(() => {
        codeCountdown.value--
        if (codeCountdown.value <= 0) clearTimer()
      }, 1000)
    } else {
      ElMessage.error(res.message || "发送失败")
    }
  } catch (err) {
    ElMessage.error("请求失败，请稍后重试")
  }
}


// 公共登录逻辑
const doLogin = async ({ username, password, email, code, loginType = "account" }) => {
  try {
    let res
    if (loginType === "account") {
      res = await request.post("/user/login", { username, password })
    } else {
      res = await request.post("/user/loginByEmail", { email, code })
    }

    if (res.code === 200 && res.data) {
      const {
        token,
        accessToken,
        refreshToken,
        expiresAt,
        accessExpiresAt,
        refreshExpiresAt,
        user,
      } = res.data
      const access = accessToken || token

      if (!access || !user) {
        console.error("登录接口返回缺少 token/accessToken 或 user", res.data)
        ElMessage.error("登录数据异常")
        return false
      }

      // 1) 保存认证信息（expiresAt 后端若未返回，会从 JWT exp 解出）
      saveAuth({
        token,
        accessToken,
        refreshToken,
        expiresAt,
        accessExpiresAt,
        refreshExpiresAt,
        user,
      });

      // 2) 同步到 Pinia，便于全局使用
      const store = useUserStore();
      store.setUser(user);

      // 3) 安排自动登出：到期或被服务端判为无效时自动清理并回跳登录
      scheduleAutoLogout(() => {
        ElMessage.error('登录已过期，请重新登录');
        clearAuth();
        store.clear();
        router.replace({
          name: 'LoginRegister',
          query: { redirect: router.currentRoute.value.fullPath },
        });
      });

      ElMessage.success("登录成功")
      const redirect = router.currentRoute.value.query.redirect;
      if (redirect) {
        router.replace(redirect);
      } else {
        const target = isAdminRole(user?.role) ? '/admin' : '/home';
        router.replace(target);
      }
      return true
    } else {
      ElMessage.error(res.message || "登录失败")
      return false
    }
  } catch (e) {
    console.error("doLogin error:", e)
    ElMessage.error("网络异常")
    return false
  }
}

// 登录
const handleLogin = async () => {
  let success = false
  if (loginForm.value.loginType === "account") {
    success = await doLogin({
      username: loginForm.value.account,
      password: loginForm.value.password,
      loginType: "account"
    })
  } else {
    success = await doLogin({
      email: loginForm.value.email,
      code: loginForm.value.code,
      loginType: "email"
    })
  }

  if (success) {
    // 登录成功后清空表单
    loginForm.value.account = ""
    loginForm.value.password = ""
    loginForm.value.email = ""
    loginForm.value.code = ""
  }
}

// 注册
const registerFormRef = ref(null)
const handleRegister = async () => {
  if (confirmPasswordError.value) {
    ElMessage.error("两次输入的密码不一致")
    return
  }

  try {
    const res = await request.post("/user/register", {
      username: registerForm.value.username,
      password: registerForm.value.password,
      confirmedPassword: registerForm.value.confirmedPassword,
      email: registerForm.value.email,
      code: registerForm.value.code
    })

    if (res.code === 200) {
      ElMessage.success(res.message || "注册成功")

      // 注册成功后自动登录
      const success = await doLogin({
        username: registerForm.value.username,
        password: registerForm.value.password,
        loginType: "account"
      })

      if (success) {
        registerFormRef.value?.resetFields?.()
      }
    } else {
      ElMessage.error(res.message || "注册失败")
    }
  } catch (e) {
    console.error("handleRegister error:", e)
    ElMessage.error("网络异常")
  }
}

// 跳转管理员登录
const goAdminLogin = () => {
  router.push("/admin-login")
}
</script>


<style scoped>
/* 最外层：整体居中 */
.login-register-wrapper {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100vh;
  background: linear-gradient(120deg, #fbc2eb 0%, #a6c1ee 100%);
}

/* 白色框架 */
.login-register-container {
  display: flex;
  width: 900px;
  height: 500px;
  background: #fff;
  border-radius: 16px;
  overflow: hidden;
  position: relative;
  box-shadow: 0 8px 20px rgba(0, 0, 0, 0.15);
}

/* 左边看板娘 */
.left-panel {
  flex: 1;
  display: flex;
  justify-content: center;
  align-items: center;
  background: #eef2ff;
}
.kanban-img {
  max-width: 70%;
  max-height: 70%;
  object-fit: contain;
}

/* 右边表单 */
.right-panel {
  flex: 1;
  display: flex;
  justify-content: center;
  align-items: flex-start;
  padding-top: 40px;
}
.form-box {
  width: 400px;
  background: transparent;
  box-shadow: none;
}
.form-tabs {
  width: 100%;
}
.form-body {
  margin-top: 20px;
}

/* 验证码图片 */
.captcha-img {
  width: 100px;
  height: 40px;
  cursor: pointer;
  border: 1px solid #ccc;
  border-radius: 4px;
  object-fit: cover;
}

/* 验证码按钮 */
.code-btn {
  min-width: 120px;
  transition: all 0.3s ease;
}

/* 禁用状态下样式 */
.code-btn.is-disabled {
  background-color: #dcdfe6 !important;
  border-color: #dcdfe6 !important;
  color: #999 !important;
  cursor: not-allowed;
}


/* 管理员按钮固定右下角 */
.admin-btn {
  position: absolute;
  bottom: 20px;
  right: 20px;
}
</style>
