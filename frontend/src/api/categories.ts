import { api } from '@/api/client'
import type { ApiCategoriaItem } from '@/api/types'

export function listCategories(incluirInativas = true): Promise<ApiCategoriaItem[]> {
  return api.get<ApiCategoriaItem[]>(`/categoria-item?incluirInativas=${incluirInativas}`)
}

export interface CategoryInput {
  nome: string
  categoriaPaiId?: number | null
}

export function createCategory(data: CategoryInput): Promise<ApiCategoriaItem> {
  return api.post<ApiCategoriaItem>('/categoria-item', data)
}

export function updateCategory(id: number, data: CategoryInput): Promise<ApiCategoriaItem> {
  return api.put<ApiCategoriaItem>(`/categoria-item/${id}`, data)
}

export function inactivateCategory(id: number): Promise<void> {
  return api.patch<void>(`/categoria-item/${id}/inativar`)
}

export function reactivateCategory(id: number): Promise<ApiCategoriaItem> {
  return api.patch<ApiCategoriaItem>(`/categoria-item/${id}/reativar`)
}
