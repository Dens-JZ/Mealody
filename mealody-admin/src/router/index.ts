import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      name: 'login',
      path: '/login',
      component: () => import('@/views/LoginView.vue'),
      meta: { public: true }
    },
    {
      path: '/',
      component: () => import('@/views/LayoutView.vue'),
      // 业务路由默认都要登录
      meta: { requiresAuth: true },
      children: [
        { path: '', redirect: '/recipes' },
        { name: 'recipes', path: 'recipes', component: () => import('@/views/RecipesView.vue'), meta: { title: '菜谱管理' } },
        { name: 'recipe-new', path: 'recipes/new', component: () => import('@/views/RecipeEditView.vue'), meta: { title: '新建菜谱', menu: 'recipes' } },
        { name: 'recipe-edit', path: 'recipes/:id', component: () => import('@/views/RecipeEditView.vue'), meta: { title: '编辑菜谱', menu: 'recipes' } },
        { name: 'dicts', path: 'dicts', component: () => import('@/views/DictsView.vue'), meta: { title: '字典与标签' } },
        { name: 'posts', path: 'posts', component: () => import('@/views/PostsView.vue'), meta: { title: '帖子与轮播' } },
        { name: 'post-new', path: 'posts/new', component: () => import('@/views/PostEditView.vue'), meta: { title: '新建帖子', menu: 'posts' } },
        { name: 'post-edit', path: 'posts/:id', component: () => import('@/views/PostEditView.vue'), meta: { title: '编辑帖子', menu: 'posts' } },
        { name: 'notices', path: 'notices', component: () => import('@/views/NoticesView.vue'), meta: { title: '公告' } },
        { name: 'notice-new', path: 'notices/new', component: () => import('@/views/NoticeEditView.vue'), meta: { title: '新建公告', menu: 'notices' } },
        { name: 'notice-edit', path: 'notices/:id', component: () => import('@/views/NoticeEditView.vue'), meta: { title: '编辑公告', menu: 'notices' } }
      ]
    }
  ]
})

// 全局守卫：未登录进业务路由 → 回登录页（10 §三.1 / M1.4 验收）
router.beforeEach(async (to) => {
  const auth = useAuthStore()
  if (to.meta.public) return true

  // 刷新后内存态丢失，先向后端确认一次会话
  if (!auth.loggedIn && auth.restoring) {
    // 已有恢复请求在途，等它出结果
  }
  if (!auth.loggedIn) {
    await auth.restore()
  }
  if (!auth.loggedIn) {
    return { name: 'login' }
  }
  return true
})

export default router
