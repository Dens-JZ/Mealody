<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { api } from '@/api/request'
import { useAuthStore } from '@/stores/auth'

// 登录页：左右分栏，左插画口号、右登录卡片（10 §三.7）
const router = useRouter()
const auth = useAuthStore()
const username = ref('')
const password = ref('')
const loading = ref(false)
const errorMsg = ref('')

async function onLogin() {
  if (!username.value || !password.value) {
    errorMsg.value = '请输入账号和密码'
    return
  }
  loading.value = true
  errorMsg.value = ''
  try {
    await api.post('/api/admin/login', { username: username.value, password: password.value })
    auth.setLoggedIn()
    await router.push({ name: 'recipes' })
  } catch (e) {
    // 不区分"用户不存在/密码错"，统一提示（09 §5.2）
    errorMsg.value = e instanceof Error ? e.message : '账号或密码错误'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="login-page">
    <section class="login-hero">
      <div class="hero-mark">食序</div>
      <h1>把今天这一桌菜<br />安排明白</h1>
      <p class="hero-sub">运营后台 · 菜谱 / 字典 / 帖子轮播 / 公告</p>
    </section>
    <section class="login-panel">
      <div class="login-card">
        <h2>管理员登录</h2>
        <label class="field">
          <span>账号</span>
          <input v-model.trim="username" type="text" autocomplete="username" placeholder="admin" />
        </label>
        <label class="field">
          <span>密码</span>
          <input v-model="password" type="password" autocomplete="current-password" placeholder="••••••" @keyup.enter="onLogin" />
        </label>
        <p v-if="errorMsg" class="login-error">{{ errorMsg }}</p>
        <button class="btn-primary" :disabled="loading" @click="onLogin">
          {{ loading ? '登录中…' : '登 录' }}
        </button>
        <p class="login-note">M1.4 骨架：后端登录接口在 M2.1 接入</p>
      </div>
    </section>
  </div>
</template>

<style scoped>
.login-page {
  display: flex;
  min-height: 100vh;
}

.login-hero {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: center;
  padding: 64px;
  background: linear-gradient(160deg, #3d342c, #5c4f42);
  color: #f7f1e6;
}

.hero-mark {
  font-size: 20px;
  letter-spacing: 8px;
  opacity: 0.7;
  margin-bottom: 24px;
}

.login-hero h1 {
  font-family: 'Noto Serif SC', 'Songti SC', serif;
  font-size: 40px;
  line-height: 1.4;
  font-weight: 700;
}

.hero-sub {
  margin-top: 20px;
  opacity: 0.75;
}

.login-panel {
  width: 480px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--paper);
}

.login-card {
  width: 340px;
  background: #fffdf8;
  border: 1px solid var(--line);
  border-radius: 12px;
  padding: 32px 28px;
  box-shadow: 0 8px 24px rgba(61, 52, 44, 0.08);
}

.login-card h2 {
  font-family: 'Noto Serif SC', 'Songti SC', serif;
  font-size: 22px;
  margin-bottom: 24px;
}

.field {
  display: block;
  margin-bottom: 16px;
}

.field span {
  display: block;
  font-size: 13px;
  color: var(--ink-2);
  margin-bottom: 6px;
}

.field input {
  width: 100%;
  padding: 10px 12px;
  border: 1px solid var(--line);
  border-radius: 8px;
  background: #fff;
  font-size: 14px;
}

.field input:focus {
  outline: none;
  border-color: var(--accent);
}

.login-error {
  color: #b3402e;
  font-size: 13px;
  margin: 4px 0 8px;
}

.login-note {
  margin-top: 14px;
  font-size: 12px;
  color: var(--ink-3);
  text-align: center;
}
</style>
