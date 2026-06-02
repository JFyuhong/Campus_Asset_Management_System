<template>
  <main class="login-page">
    <section class="login-card">
      <div class="login-title">校园资产借还与维修管理系统</div>
      <div class="login-subtitle">统一管理资产入库、借用审批、归还验收、维修与报废</div>
      <el-tabs v-model="mode" stretch>
        <el-tab-pane label="登录" name="login">
          <el-form ref="loginRef" :model="loginForm" :rules="loginRules" label-position="top">
            <el-form-item label="用户名" prop="username">
              <el-input v-model="loginForm.username" :prefix-icon="User" />
            </el-form-item>
            <el-form-item label="密码" prop="password">
              <el-input v-model="loginForm.password" :prefix-icon="Lock" show-password type="password" />
            </el-form-item>
            <el-button type="primary" :icon="Right" :loading="loading" class="full-row-button" @click="handleLogin">
              登录
            </el-button>
          </el-form>
        </el-tab-pane>
        <el-tab-pane label="注册" name="register">
          <el-form ref="registerRef" :model="registerForm" :rules="registerRules" label-position="top">
            <el-form-item label="用户名" prop="username">
              <el-input v-model="registerForm.username" :prefix-icon="User" />
            </el-form-item>
            <el-form-item label="姓名" prop="realName">
              <el-input v-model="registerForm.realName" :prefix-icon="Postcard" />
            </el-form-item>
            <el-form-item label="手机号" prop="phone">
              <el-input v-model="registerForm.phone" :prefix-icon="Phone" />
            </el-form-item>
            <el-form-item label="邮箱" prop="email">
              <el-input v-model="registerForm.email" :prefix-icon="Message" />
            </el-form-item>
            <el-form-item label="密码" prop="password">
              <el-input v-model="registerForm.password" :prefix-icon="Lock" show-password type="password" />
            </el-form-item>
            <el-button type="primary" :icon="CirclePlus" :loading="loading" class="full-row-button" @click="handleRegister">
              注册
            </el-button>
          </el-form>
        </el-tab-pane>
      </el-tabs>
      <div class="demo-line">演示账号：admin / admin123，asset / 123456，student / 123456</div>
    </section>
  </main>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { CirclePlus, Lock, Message, Phone, Postcard, Right, User } from '@element-plus/icons-vue'
import { register } from '../api/modules'
import { useAuthStore } from '../store/auth'

const router = useRouter()
const auth = useAuthStore()
const mode = ref('login')
const loading = ref(false)
const loginRef = ref()
const registerRef = ref()

const loginForm = reactive({ username: 'admin', password: 'admin123' })
const registerForm = reactive({ username: '', password: '', realName: '', phone: '', email: '' })

const loginRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const registerRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  phone: [{ pattern: /^$|^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }],
  email: [{ type: 'email', message: '邮箱格式不正确', trigger: 'blur' }],
  password: [{ min: 6, message: '密码长度不能少于 6 位', trigger: 'blur' }]
}

const handleLogin = async () => {
  await loginRef.value.validate()
  loading.value = true
  try {
    await auth.login(loginForm)
    ElMessage.success('登录成功')
    router.push('/')
  } finally {
    loading.value = false
  }
}

const handleRegister = async () => {
  await registerRef.value.validate()
  loading.value = true
  try {
    await register(registerForm)
    ElMessage.success('注册成功，请登录')
    mode.value = 'login'
    loginForm.username = registerForm.username
    loginForm.password = registerForm.password
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.full-row-button {
  width: 100%;
}

.demo-line {
  margin-top: 16px;
  padding-top: 14px;
  border-top: 1px solid #e5e7eb;
  color: #64748b;
  font-size: 12px;
  line-height: 1.7;
}
</style>
