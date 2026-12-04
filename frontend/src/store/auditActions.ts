import { reactive } from 'vue'
import * as auditApi from '@/api/audit'
import type { ApiAuditEntry } from '@/api/types'
import { ENTITY_TYPE_LABELS } from '@/data/enums'
import { formatDateTime } from '@/utils/format'

export interface AuditEntry {
  id: string
  actor: string
  actorRegistration: string
  /** ISO original, para ordenação/tempo relativo. */
  isoTimestamp: string
  timestamp: string
  entityType: string
  entityTypeLabel: string
  entityId: string
  action: string
  description: string
  /** Patrimônio do item (eventos de Item), para o link /inventario/{patrimonio}. */
  itemPatrimonio: string | null
}

export const ACTION_LABELS: Record<string, string> = {
  CRIACAO: 'Criação',
  ATUALIZACAO: 'Atualização',
  MUDANCA_STATUS: 'Mudança de status',
  BAIXA: 'Baixa',
  INATIVACAO: 'Inativação',
  TRANSFERENCIA: 'Transferência',
}

export function mapEntry(e: ApiAuditEntry): AuditEntry {
  return {
    id: String(e.id),
    actor: e.atorNome,
    actorRegistration: e.atorMatricula,
    isoTimestamp: e.timestamp,
    timestamp: formatDateTime(e.timestamp),
    entityType: e.tipoEntidade,
    entityTypeLabel: ENTITY_TYPE_LABELS[e.tipoEntidade] ?? e.tipoEntidade,
    entityId: String(e.entidadeId),
    action: ACTION_LABELS[e.acao] ?? e.acao,
    description: e.descricao,
    itemPatrimonio: e.itemPatrimonio ?? null,
  }
}

export const entityAuditEntries: AuditEntry[] = reactive([])

export async function loadEntityAudit(tipo: string, id: number) {
  const data = await auditApi.entityHistory(tipo, id)
  entityAuditEntries.splice(0, entityAuditEntries.length, ...data.map(mapEntry))
}

export const recentAuditEntries: AuditEntry[] = reactive([])

export async function loadRecentActivity(limite = 10) {
  const data = await auditApi.recentActivity(limite)
  recentAuditEntries.splice(0, recentAuditEntries.length, ...data.map(mapEntry))
}
