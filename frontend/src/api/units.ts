import { api } from '@/api/client'
import type { ApiUnidadeOrganizacional } from '@/api/types'

/** Todas as unidades (ativas e inativas), com unidadePaiId para montar a árvore. */
export function listUnits(): Promise<ApiUnidadeOrganizacional[]> {
  return api.get<ApiUnidadeOrganizacional[]>('/unidade-organizacional')
}

export function getUnit(id: number): Promise<ApiUnidadeOrganizacional> {
  return api.get<ApiUnidadeOrganizacional>(`/unidade-organizacional/${id}`)
}

export interface UnitInput {
  nome: string
  codigo?: string
  tipo: string
  descricao?: string
  unidadePaiId?: number | null
}

export function createUnit(data: UnitInput): Promise<ApiUnidadeOrganizacional> {
  return api.post<ApiUnidadeOrganizacional>('/unidade-organizacional', data)
}

export function updateUnit(id: number, data: UnitInput): Promise<ApiUnidadeOrganizacional> {
  return api.put<ApiUnidadeOrganizacional>(`/unidade-organizacional/${id}`, data)
}

export function inactivateUnit(id: number): Promise<void> {
  return api.patch<void>(`/unidade-organizacional/${id}/inativar`)
}

export function reactivateUnit(id: number): Promise<ApiUnidadeOrganizacional> {
  return api.patch<ApiUnidadeOrganizacional>(`/unidade-organizacional/${id}/reativar`)
}
