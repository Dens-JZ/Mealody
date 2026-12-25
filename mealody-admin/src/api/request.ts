import { useAuthStore } from '@/stores/auth'
import router from '@/router'

/** 后端统一响应壳（09 §5.5） */
export interface ApiResult<T> {
  code: number
  message: string
  data: T
}

/**
 * 统一请求封装：
 * - credentials: 'include' 带后台 Session Cookie（09 §5.2）
 * - 解析 { code, message, data }，code !== 0 抛错并带后端 message
 * - HTTP 401：清登录态并回登录页（登录接口除外：提示"账号或密码错误"）
 */
export async function request<T>(path: string, options: RequestInit = {}): Promise<T> {
  let resp: Response
  try {
    resp = await fetch(path, {
      credentials: 'include',
      ...options,
      headers: {
        'Content-Type': 'application/json',
        ...(options.headers ?? {})
      }
    })
  } catch {
    // 断网 / 后端没启动：把浏览器英文报错换成可读文案，页面统一展示
    throw new Error('网络异常，请检查网络后重试')
  }

  const body = (await resp.json().catch(() => null)) as ApiResult<T> | null

  if (resp.status === 401) {
    // 登录接口的 401 = 账号或密码错，提示后端文案，不清态不跳转
    if (path === '/api/admin/login') {
      throw new Error(body?.message || '账号或密码错误')
    }
    const auth = useAuthStore()
    auth.clear()
    if (router.currentRoute.value.name !== 'login') {
      await router.push({ name: 'login' })
    }
    throw new Error(body?.message || '未登录或会话失效')
  }

  if (!body) {
    throw new Error(`请求失败：HTTP ${resp.status}`)
  }
  if (body.code !== 0) {
    throw new Error(body.message || '操作失败')
  }
  return body.data
}

export const api = {
  get: <T>(path: string) => request<T>(path),
  post: <T>(path: string, data?: unknown) =>
    request<T>(path, { method: 'POST', body: data === undefined ? undefined : JSON.stringify(data) }),
  put: <T>(path: string, data?: unknown) =>
    request<T>(path, { method: 'PUT', body: data === undefined ? undefined : JSON.stringify(data) }),
  del: <T>(path: string) => request<T>(path, { method: 'DELETE' })
}
