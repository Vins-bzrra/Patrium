import { api } from '@/api/client'
import type { ApiChamado, ApiItem, ApiTransferencia } from '@/api/types'

export interface ApiRelacionados {
  itens: ApiItem[]
  transferencias: ApiTransferencia[]
  chamados: ApiChamado[]
}

/** Itens, transferências e chamados de uma unidade (com subunidades), localização, categoria (com subcategorias) ou item. */
export function getRelated(params: { unidadeId?: number; localizacaoId?: number; categoriaId?: number; itemId?: number }): Promise<ApiRelacionados> {
  const qs = new URLSearchParams(Object.entries(params).filter(([, v]) => v != null).map(([k, v]) => [k, String(v)]))
  return api.get<ApiRelacionados>(`/relacionados?${qs}`)
}

export interface ApiContagensOrganizacao {
  /** Por id de unidade, somando as subunidades. */
  unidades: Record<string, { itens: number; transferencias: number; chamados: number }>
  /** Por id de categoria, somando as subcategorias. */
  categorias: Record<string, number>
}

export function getOrgCounts(): Promise<ApiContagensOrganizacao> {
  return api.get<ApiContagensOrganizacao>('/relacionados/contagens')
}
