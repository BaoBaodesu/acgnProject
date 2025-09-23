<template>
  <div class="login-register-wrapper">
    <div class="login-register-container">
      <!-- 左侧看板娘 -->
      <div class="left-panel">
        <img src="@/images/sakihand.jpg" alt="看板娘" class="kanban-img" />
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
                      <el-input v-model="loginForm.password" type="password" placeholder="请输入密码" />
                    </el-form-item>
                  </template>

                  <!-- 邮箱验证码登录 -->
                  <template v-if="loginForm.loginType === 'email'">
                    <el-form-item label="邮箱">
                      <el-input v-model="loginForm.email" placeholder="请输入邮箱" />
                    </el-form-item>
                    <el-form-item label="验证码">
                      <div style="display: flex; gap: 10px;">
                        <el-input v-model="registerForm.code" placeholder="请输入验证码" />
                        <el-button :disabled="countdown > 0" @click="sendEmailCode">
                          {{ countdown > 0 ? countdown + "s后重试" : "获取验证码" }}
                        </el-button>
                      </div>
                    </el-form-item>
                  </template>

                  <el-form-item>
                    <el-button type="primary" @click="handleLogin">登录</el-button>
                    <el-button @click="activeTab = 'register'">注册</el-button>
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
                    <el-input v-model="registerForm.password" type="password" placeholder="请输入密码" />
                  </el-form-item>

                  <!-- 确认密码 -->
                  <el-form-item label="确认密码">
                    <el-input v-model="registerForm.confirmedPassword" type="password" placeholder="请再次输入密码" />
                  </el-form-item>

                  <!-- 邮箱 -->
                  <el-form-item label="邮箱">
                    <el-input v-model="registerForm.email" placeholder="请输入邮箱" />
                  </el-form-item>

                  <!-- 邮箱验证码 -->
                  <el-form-item label="验证码">
                    <div style="display: flex; gap: 10px;">
                      <el-input v-model="registerForm.code" placeholder="请输入验证码" />
                      <el-button :disabled="codeCountdown > 0" @click="sendEmailCode">
                        {{ codeCountdown > 0 ? codeCountdown + 's后重试' : '获取验证码' }}
                      </el-button>
                    </div>
                  </el-form-item>

                  <!-- 提交按钮 -->
                  <el-form-item>
                    <el-button type="primary" @click="handleRegister">注册</el-button>
                    <el-button @click="activeTab = 'login'">登录</el-button>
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
import { ref } from "vue";
import { useRouter } from "vue-router";
import { ElMessage } from "element-plus";
import request from "@/api/request";

const router = useRouter();
const activeTab = ref("login");

// 登录表单
const loginForm = ref({
  loginType: "account",
  account: "",
  password: "",
  email: "",
  emailCode: ""
})

// 注册表单
const registerForm = ref({
  username: "",
  password: "",
  confirmedPassword: "",
  email: "",
  code: ""
});

// 验证码倒计时
const countdown = ref(0);
let timer = null;

// 清理计时器
const clearTimer = () => {
  if (timer) {
    clearInterval(timer);
    timer = null;
  }
};

// 发送邮箱验证码
const sendEmailCode = async () => {
  if (!loginForm.value.email) {
    ElMessage.error("请输入邮箱");
    return;
  }

  try {
    const res = await request.post("/user/sendEmailCode", {
      email: loginForm.value.email
    });

    if (res.code === 200) {
      ElMessage.success(res.message || "验证码已发送");

      // 先清理旧的定时器
      clearTimer();

      // 启动倒计时
      countdown.value = 60;
      timer = setInterval(() => {
        countdown.value--;
        if (countdown.value <= 0) {
          clearTimer();
        }
      }, 1000);
    } else {
      ElMessage.error(res.message || "发送失败");
    }
  } catch (err) {
    ElMessage.error("请求失败，请稍后重试");
  }
};

// 页面卸载时清理定时器（Vue 3）
onBeforeUnmount(() => {
  clearTimer();
});


// 登录
const handleLogin = async () => {
  try {
    let res;
    if (loginForm.value.loginType === "account") {
      res = await request.post("/user/login", {
        username: loginForm.value.account,
        password: loginForm.value.password,
      });
    } else {
      res = await request.post("/user/loginByEmail", {
        email: loginForm.value.email,
        code: loginForm.value.emailCode,
      });
    }

    if (res.code === 200) {
      ElMessage.success(res.message || "登录成功");
      router.push("/home");
    } else {
      ElMessage.error(res.message || "登录失败");
    }
  } catch (e) {
    ElMessage.error("网络异常");
  }
};

// 注册
const handleRegister = async () => {
  try {
    const res = await request.post("/user/register", {
      username: registerForm.value.username,
      password: registerForm.value.password,
      confirmedPassword: registerForm.value.password, // 先简单一致
    });

    if (res.code === 200) {
      ElMessage.success(res.message || "注册成功");
      activeTab.value = "login"; // 回到登录页面
    } else {
      ElMessage.error(res.message || "注册失败");
    }
  } catch (e) {
    ElMessage.error("网络异常");
  }
};


// 跳转管理员登录
const goAdminLogin = () => {
  router.push("/admin-login");
};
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

/* 管理员按钮固定右下角 */
.admin-btn {
  position: absolute;
  bottom: 20px;
  right: 20px;
}
</style>
