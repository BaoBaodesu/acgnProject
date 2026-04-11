<template>
  <div class="admin-login-wrapper">
    <div class="admin-login-container">
      <!-- 左侧看板娘 -->
      <div class="left-panel">
        <img src="@/assets/images/yuikahand.jpg" alt="看板娘" class="kanban-img" />
      </div>

      <!-- 右侧表单 -->
      <div class="right-panel">
        <div class="form-box">
          <h2 class="title">管理员登录</h2>
          <el-form :model="adminForm"
                   :rules="adminRules" ref="adminFormRef"
                   label-width="80px"
                   @keyup.enter.native="handleAdminLogin"
          >
            <el-form-item label="账号" prop="account">
              <el-input v-model="adminForm.account" placeholder="请输入管理员账号" />
            </el-form-item>

            <el-form-item label="密码" prop="password">
              <el-input v-model="adminForm.password" type="password" placeholder="请输入密码" show-password />
            </el-form-item>

            <el-form-item>
              <el-button type="primary" @click="handleAdminLogin" style="width: 100%">登录</el-button>
            </el-form-item>
          </el-form>
        </div>
      </div>

      <!-- 右下角切换按钮 -->
      <el-button class="user-btn" type="primary" @click="goUserLogin">
        用户登录
      </el-button>
    </div>
  </div>
</template>

<script setup>
import { ref } from "vue";
import { useRouter } from "vue-router";
import { ElMessage } from "element-plus";
import request from "@/api/request";
import { useAdminStore } from "@/stores/admin";

// 新增：引入认证与用户仓库
import { saveAuth, scheduleAutoLogout, clearAuth } from "@/js/auth";
import { useUserStore } from "@/js/user";

const router = useRouter();

const adminForm = ref({
  account: "",
  password: "",
});

const adminRules = {
  account: [{ required: true, message: "请输入管理员账号", trigger: "blur" }],
  password: [{ required: true, message: "请输入密码", trigger: "blur" }],
};

// 管理员登录
const handleAdminLogin = async () => {
  try {
    const res = await request.post("/user/admin/login", {
      username: adminForm.value.account,
      password: adminForm.value.password,
    });

    if (res.code === 200) {
      const {
        token,
        accessToken,
        refreshToken,
        expiresAt,
        accessExpiresAt,
        refreshExpiresAt,
        user,
      } = res.data || {};
      const access = accessToken || token;

      if (!access || !user) {
        ElMessage.error("登录数据异常，请稍后重试");
        return;
      }

      // 1) 保存认证信息（expiresAt 若后端未返回，会从 JWT exp 解出）
      saveAuth({
        token,
        accessToken,
        refreshToken,
        expiresAt,
        accessExpiresAt,
        refreshExpiresAt,
        user,
      });
      useAdminStore().setToken(access);

      // 2) 同步到 Pinia
      const store = useUserStore();
      store.setUser(user);

      // 3) 校验管理员角色（后端返回的 user.role 自行约定：1/2 表示管理员）
      if (!(user.role === 1 || user.role === 2)) {
        ElMessage.error("非管理员账号，无法进入后台");
        clearAuth();
        store.clear();
        return;
      }

      // 4) 安排自动登出：到期或被服务端判为无效时自动清理并回登录
      scheduleAutoLogout(() => {
        ElMessage.error("登录已过期，请重新登录");
        clearAuth();
        store.clear();
        router.replace({ name: "LoginRegister", query: { redirect: "/admin" } });
      });

      ElMessage.success("管理员登录成功");
      // 跳转后台首页
      router.replace("/admin");
    } else {
      ElMessage.error(res.message || "登录失败");
    }
  } catch (error) {
    ElMessage.error("请求出错");
  }
};

const goUserLogin = () => {
  router.push("/login");
};
</script>


<style scoped>
/* 整体居中 */
.admin-login-wrapper {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100vh;
  background: linear-gradient(135deg, #ffecd2 0%, #fcb69f 100%);
}

/* 白色框架 */
.admin-login-container {
  position: relative;
  display: flex;
  width: 900px;
  height: 500px;
  background: #fff;
  border-radius: 16px;
  overflow: hidden;
}

/* 左边看板娘 */
.left-panel {
  flex: 1;
  display: flex;
  justify-content: center;
  align-items: center;
  background: #fff7f0;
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
  padding-top: 60px;
}
.form-box {
  width: 400px;
  background: transparent;
  box-shadow: none;
}
.title {
  text-align: center;
  margin-bottom: 20px;
  font-weight: bold;
  color: #e67e22;
  font-size: 22px;
}

/* 用户按钮固定右下角 */
.user-btn {
  position: absolute;
  bottom: 20px;
  right: 20px;
}
</style>
