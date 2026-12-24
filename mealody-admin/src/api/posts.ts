import { api } from '@/api/request'
import type { PageResult } from '@/api/dicts'

export interface PostListItem {
  id: number
  columnName?: string | null
  title: string
  subtitle?: string | null
  emoji?: string | null
  status: string
  updatedAt: string
}

export interface PostVO {
  id: number
  columnName?: string | null
  title: string
  subtitle?: string | null
  byline?: string | null
  emoji?: string | null
  coverImageUrl?: string | null
  coverStyle?: string | null
  bodyMarkdown?: string | null
  relatedRecipeIds: number[]
  status: string
  createdAt?: string
  updatedAt?: string
}

export interface PostSaveReq {
  columnName?: string | null
  title: string
  subtitle?: string | null
  byline?: string | null
  emoji?: string | null
  coverImageUrl?: string | null
  coverStyle?: string | null
  bodyMarkdown?: string | null
  relatedRecipeIds: number[]
  status: string
}

export interface CarouselSlotVO {
  id: number
  postId: number
  sort: number
  enabled: boolean
  title: string
  subtitle?: string | null
  emoji?: string | null
  columnName?: string | null
  postStatus: string
}

export interface CarouselSlotSave {
  postId: number
  sort?: number
  enabled?: boolean
}

/** 后台帖子接口（09 §七） */
export const postApi = {
  list: (params: { status?: string; page?: number; size?: number } = {}) => {
    const sp = new URLSearchParams()
    if (params.status) sp.set('status', params.status)
    sp.set('page', String(params.page ?? 1))
    sp.set('size', String(params.size ?? 20))
    return api.get<PageResult<PostListItem>>(`/api/admin/posts?${sp.toString()}`)
  },
  get: (id: number) => api.get<PostVO>(`/api/admin/posts/${id}`),
  create: (data: PostSaveReq) => api.post<PostVO>('/api/admin/posts', data),
  update: (id: number, data: PostSaveReq) => api.put<PostVO>(`/api/admin/posts/${id}`, data)
}

/** 后台轮播位接口（整表保存） */
export const carouselApi = {
  list: () => api.get<CarouselSlotVO[]>('/api/admin/carousel'),
  save: (slots: CarouselSlotSave[]) => api.put<CarouselSlotVO[]>('/api/admin/carousel', { slots })
}
