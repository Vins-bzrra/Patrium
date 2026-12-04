import { api } from '@/api/client'
import type { ApiAuditEntry, ApiPagina } from '@/api/types'

export function entityHistory(tipo: string, id: number): Promise<ApiAuditEntry[]> {
  return api.get<ApiAuditEntry[]>(`/auditoria/entidade?tipo=${encodeURIComponent(tipo)}&id=${id}`)
}

export function auditByPeriod(inicio: string, fim: string): Promise<ApiAuditEntry[]> {
  return api.get<ApiAuditEntry[]>(`/auditoria/periodo?inicio=${inicio}&fim=${fim}`)
}

export function auditByActor(atorId: number, inicio: string, fim: string): Promise<ApiAuditEntry[]> {
  return api.get<ApiAuditEntry[]>(`/auditoria/ator/${atorId}?inicio=${inicio}&fim=${fim}`)
}

/** Feed de atividade recente (disponível a qualquer usuário autenticado). */
export function recentActivity(limite = 20): Promise<ApiAuditEntry[]> {
  return api.get<ApiAuditEntry[]>(`/auditoria/recentes?limite=${limite}`)
}

export interface AuditPageParams {
  inicio: string
  fim: string
  tipo?: string
  id?: string
  acao?: string
  ator?: string
  page: number
  size: number
}

/** Auditoria paginada e filtrada no backend. Com tipo + id, traz o histórico da entidade. */
export function auditPage(p: AuditPageParams): Promise<ApiPagina<ApiAuditEntry>> {
  const params = new URLSearchParams()
  for (const [k, v] of Object.entries(p)) if (v !== undefined && v !== '') params.set(k, String(v))
  return api.get<ApiPagina<ApiAuditEntry>>(`/auditoria/pagina?${params}`)
}

export function auditFilterOptions(): Promise<{ acoes: string[]; atores: string[] }> {
  return api.get<{ acoes: string[]; atores: string[] }>('/auditoria/opcoes')
}
