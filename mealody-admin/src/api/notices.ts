import { api } from '@/api/request'
import type { PageResult } from '@/api/dicts'

export interface NoticeVO {
  id: number
  title: string
  body: string
  pinned: boolean
  enabled: boolean
  startAt?: string | null
  endAt?: string | null
  publishedAt?: string | null
  createdAt?: string
  updatedAt?: string
}

export interface NoticeSaveReq {
  title: string
  body: string
  pinned: boolean
  enabled: boolean
  startAt?: string | null
  endAt?: string | null
  publishedAt?: string | null
}

/** 后台公告接口（09 §七） */
export const noticeApi = {
  list: (page = 1, size = 20) => api.get<PageResult<NoticeVO>>(`/api/admin/notices?page=${page}&size=${size}`),
  get: (id: number) => api.get<NoticeVO>(`/api/admin/notices/${id}`),
  create: (data: NoticeSaveReq) => api.post<NoticeVO>('/api/admin/notices', data),
  update: (id: number, data: NoticeSaveReq) => api.put<NoticeVO>(`/api/admin/notices/${id}`, data)
}
