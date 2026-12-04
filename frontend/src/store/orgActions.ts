import * as auditApi from '@/api/audit'
import { formatDateTime } from '@/utils/format'
import { reactive } from 'vue'
import { getOrgCounts, type ApiContagensOrganizacao } from '@/api/related'

export * from '@/store/orgCache'

// ---------- Contagens por unidade/categoria (calculadas no backend, com subunidades/subcategorias) ----------

export const orgCounts = reactive<ApiContagensOrganizacao>({ unidades: {}, categorias: {} })

export async function loadOrgCounts() {
  Object.assign(orgCounts, await getOrgCounts())
}

export const unitItemCount = (unitId: string) => orgCounts.unidades[unitId]?.itens ?? 0
export const unitTransferCount = (unitId: string) => orgCounts.unidades[unitId]?.transferencias ?? 0
export const unitTicketCount = (unitId: string) => orgCounts.unidades[unitId]?.chamados ?? 0
export const categoryItemCount = (categoryId: string) => orgCounts.categorias[categoryId] ?? 0

export interface LocationHistoryEntry {
  itemId: string
  itemDescription: string
  from: string
  to: string
  actor: string
  timestamp: string
}

/** Eventos da trilha de auditoria desta localização (criação, edição, inativação...). */
export async function locationHistory(locationId: string): Promise<LocationHistoryEntry[]> {
  const entries = await auditApi.entityHistory('Localizacao', Number(locationId))
  return entries.map((e) => ({ itemId: '', itemDescription: e.descricao, from: e.valorAnterior ?? '', to: e.valorNovo ?? '', actor: e.atorNome, timestamp: formatDateTime(e.timestamp) }))
}
