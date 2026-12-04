import { api } from '@/api/client'
import type { ApiLocalizacao } from '@/api/types'

export function listLocations(incluirInativas = true): Promise<ApiLocalizacao[]> {
  return api.get<ApiLocalizacao[]>(`/localizacao?incluirInativas=${incluirInativas}`)
}

export interface LocationInput {
  nome: string
  descricao?: string
  unidadeOrganizacionalId?: number | null
}

export function createLocation(data: LocationInput): Promise<ApiLocalizacao> {
  return api.post<ApiLocalizacao>('/localizacao', data)
}

export function updateLocation(id: number, data: LocationInput): Promise<ApiLocalizacao> {
  return api.put<ApiLocalizacao>(`/localizacao/${id}`, data)
}

export function inactivateLocation(id: number): Promise<void> {
  return api.patch<void>(`/localizacao/${id}/inativar`)
}

export function reactivateLocation(id: number): Promise<ApiLocalizacao> {
  return api.patch<ApiLocalizacao>(`/localizacao/${id}/reativar`)
}
