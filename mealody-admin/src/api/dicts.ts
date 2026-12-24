import { api } from '@/api/request'

/** 字典项（12 字段命名） */
export interface DictItem {
  id: number
  type: string
  code: string
  name: string
  sort: number
  enabled: boolean
}

export interface PageResult<T> {
  total: number
  page: number
  size: number
  records: T[]
}

/** 后台字典接口（09 §七） */
export const dictApi = {
  list: (type: string) =>
    api.get<PageResult<DictItem>>(`/api/admin/dicts?type=${encodeURIComponent(type)}&page=1&size=100`),
  create: (data: { type: string; code: string; name: string; sort: number }) =>
    api.post<DictItem>('/api/admin/dicts', data),
  update: (id: number, data: { name?: string; sort?: number; enabled?: boolean }) =>
    api.put<DictItem>(`/api/admin/dicts/${id}`, data)
}
