import { api } from '@/api/request'
import type { PageResult } from '@/api/dicts'

/** 食材行（12） */
export interface Ingredient {
  name: string
  amount: string
  group: string
}

/** 菜谱详情（12 camelCase） */
export interface RecipeVO {
  id: number
  name: string
  cuisineCode: string
  dishType: string
  minutes?: number | null
  difficulty?: string | null
  intro?: string | null
  coverImageUrl?: string | null
  emoji?: string | null
  ingredients: Ingredient[]
  steps: string[]
  tips?: string | null
  pairing?: string | null
  tasteTags: string[]
  healthTags: string[]
  avoidTags: string[]
  status: 'draft' | 'published' | 'unpublished'
  sortWeight?: number | null
  source?: string | null
  createdAt?: string
  updatedAt?: string
}

export interface RecipeListItem {
  id: number
  name: string
  cuisineCode: string
  dishType: string
  coverImageUrl?: string | null
  emoji?: string | null
  status: 'draft' | 'published' | 'unpublished'
  updatedAt: string
}

export interface RecipeSaveReq {
  name: string
  cuisineCode: string
  dishType: string
  minutes?: number | null
  difficulty?: string | null
  intro?: string | null
  coverImageUrl?: string | null
  emoji?: string | null
  ingredients: Ingredient[]
  steps: string[]
  tips?: string | null
  pairing?: string | null
  tasteTags: string[]
  healthTags: string[]
  avoidTags: string[]
  sortWeight?: number | null
  source?: string | null
}

/** 后台菜谱接口（09 §七） */
export const recipeApi = {
  list: (params: { status?: string; cuisine?: string; q?: string; page?: number; size?: number }) => {
    const sp = new URLSearchParams()
    if (params.status) sp.set('status', params.status)
    if (params.cuisine) sp.set('cuisine', params.cuisine)
    if (params.q) sp.set('q', params.q)
    sp.set('page', String(params.page ?? 1))
    sp.set('size', String(params.size ?? 20))
    return api.get<PageResult<RecipeListItem>>(`/api/admin/recipes?${sp.toString()}`)
  },
  get: (id: number) => api.get<RecipeVO>(`/api/admin/recipes/${id}`),
  create: (data: RecipeSaveReq) => api.post<RecipeVO>('/api/admin/recipes', data),
  update: (id: number, data: RecipeSaveReq) => api.put<RecipeVO>(`/api/admin/recipes/${id}`, data),
  publish: (id: number) => api.post<RecipeVO>(`/api/admin/recipes/${id}/publish`),
  unpublish: (id: number) => api.post<RecipeVO>(`/api/admin/recipes/${id}/unpublish`),
  unpublishBatch: (ids: number[]) => api.post<number>('/api/admin/recipes/unpublish-batch', { ids }),
  remove: (id: number) => api.del<void>(`/api/admin/recipes/${id}`)
}
