<script setup lang="ts">
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { login } from '../auth/session'

const router = useRouter()
const route = useRoute()
const userName = ref('admin')
const password = ref('')
const pending = ref(false)

async function submit() {
  pending.value = true
  try {
    await login(userName.value.trim(), password.value)
    const redirect = typeof route.query.redirect === 'string' && route.query.redirect.startsWith('/') && !route.query.redirect.startsWith('//')
      ? route.query.redirect
      : '/admin/console'
    await router.push(redirect)
  } catch (exception) {
    ElMessage.error(exception instanceof Error ? exception.message : '登录失败')
  } finally {
    pending.value = false
  }
}
</script>

<template>
  <div class="login-page">
    <section class="login-brand">
      <h1>知识库</h1>
      <p>登录后可以在首页保存自己的会话，也可以进入管理后台。</p>
    </section>
    <section class="login-form">
      <h2>登录后台</h2>
      <el-form label-position="top" @submit.prevent="submit">
        <el-form-item label="账号">
          <el-input v-model="userName" size="large" autocomplete="username" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="password" size="large" type="password" show-password autocomplete="current-password" />
        </el-form-item>
        <el-button type="primary" size="large" native-type="submit" style="width: 100%" :loading="pending" :disabled="!userName.trim() || !password">
          登录
        </el-button>
      </el-form>
      <p class="login-hint">默认账号 admin，密码 admin123</p>
      <el-button link type="primary" @click="router.push('/chat')">返回对话</el-button>
    </section>
  </div>
</template>
