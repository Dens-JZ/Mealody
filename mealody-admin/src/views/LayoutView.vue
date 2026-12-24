<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { api } from '@/api/request'
import { useAuthStore } from '@/stores/auth'

// 业务外壳：侧栏四项 + 顶栏退出（10 §三.2 / §四.7）
const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const menus = [
  { name: 'recipes', label: '菜谱管理' },
  { name: 'dicts', label: '字典与标签' },
  { name: 'posts', label: '帖子与轮播' },
  { name: 'notices', label: '公告' }
]

// 子路由（如菜谱编辑）通过 meta.menu 归属到某个侧栏项
const activeMenu = computed(() => (route.meta.menu as string | undefined) ?? (route.name as string))

async function onLogout() {
  try {
    await api.post('/api/admin/logout')
  } catch {
    // 后端未实现或会话已失效时，前端照样清态
  }
  auth.clear()
  await router.push({ name: 'login' })
}
</script>

<template>
  <div class="layout">
    <aside class="sidebar">
      <div class="brand">食序<span>运营后台</span></div>
      <nav>
        <router-link
          v-for="m in menus"
          :key="m.name"
          :to="{ name: m.name }"
          class="menu-item"
          :class="{ active: activeMenu === m.name }"
        >
          {{ m.label }}
        </router-link>
      </nav>
    </aside>
    <div class="main">
      <header class="topbar">
        <div class="page-title">{{ route.meta.title ?? '' }}</div>
        <button class="btn-ghost" @click="onLogout">退出</button>
      </header>
      <section class="content">
        <router-view />
      </section>
    </div>
  </div>
</template>

<style scoped>
.layout {
  display: flex;
  min-height: 100vh;
}

.sidebar {
  width: 200px;
  background: #3d342c;
  color: #f7f1e6;
  display: flex;
  flex-direction: column;
  flex-shrink: 0;
}

.brand {
  font-family: 'Noto Serif SC', 'Songti SC', serif;
  font-size: 22px;
  padding: 24px 20px 20px;
  letter-spacing: 4px;
}

.brand span {
  display: block;
  font-size: 12px;
  letter-spacing: 1px;
  opacity: 0.6;
  margin-top: 4px;
}

.menu-item {
  display: block;
  padding: 13px 20px;
  color: rgba(247, 241, 230, 0.75);
  text-decoration: none;
  font-size: 14px;
  border-left: 3px solid transparent;
}

.menu-item:hover {
  background: rgba(247, 241, 230, 0.06);
}

.menu-item.active {
  color: #fff;
  background: rgba(247, 241, 230, 0.1);
  border-left-color: #c96f4a;
}

.main {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.topbar {
  height: 56px;
  background: #fffdf8;
  border-bottom: 1px solid var(--line);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 24px;
}

.page-title {
  font-family: 'Noto Serif SC', 'Songti SC', serif;
  font-size: 17px;
}

.content {
  flex: 1;
  padding: 24px;
}
</style>
