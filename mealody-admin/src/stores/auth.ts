import { defineStore } from 'pinia'
import { ref } from 'vue'
import { api } from '@/api/request'

/**
 * 后台登录态。
 * Session 本体在 Redis + Cookie，这里只存"是否已登录"的前端视图；
 * 刷新页面后通过 restore() 调 /api/admin/me 向后端确认，不写 localStorage。
 */
export const useAuthStore = defineStore('auth', () => {
  const loggedIn = ref(false)
  const restoring = ref(false)

  /** 应用启动/守卫首次进入时，用后端会话接口恢复登录态 */
  async function restore(): Promise<void> {
    if (loggedIn.value || restoring.value) return
    restoring.value = true
    try {
      await api.get('/api/admin/me')
      loggedIn.value = true
    } catch {
      loggedIn.value = false
    } finally {
      restoring.value = false
    }
  }

  function setLoggedIn(): void {
    loggedIn.value = true
  }

  function clear(): void {
    loggedIn.value = false
  }

  return { loggedIn, restoring, restore, setLoggedIn, clear }
})
