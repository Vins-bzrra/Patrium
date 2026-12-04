// Tipos e rótulos (PT-BR) dos enums do backend. Todos os dados vêm da API — ver src/api/*.ts e src/store/*.ts.
import type {
  ApiCondicaoItem,
  ApiMotivoBaixa,
  ApiCategoriaChamado,
  ApiPrioridadeChamado,
  ApiParteTermo,
  ApiTipoTransferencia,
  ApiStatusChamado,
  ApiStatusItem,
  ApiStatusTransferencia,
  ApiTipoUnidadeOrganizacional,
  ApiUserRole,
} from '@/api/types'

export type ItemStatus = ApiStatusItem
export type ItemCondition = ApiCondicaoItem
export type MotivoBaixa = ApiMotivoBaixa
export type TransferStatus = ApiStatusTransferencia
export type TicketStatus = ApiStatusChamado
export type TicketPriority = ApiPrioridadeChamado
export type TicketCategory = ApiCategoriaChamado
export type UnitType = ApiTipoUnidadeOrganizacional
export type UserRole = ApiUserRole

export const ITEM_STATUS_LABELS: Record<ItemStatus, string> = {
  REGISTRADO: 'Registrado',
  ATIVO: 'Ativo',
  MANUTENCAO: 'Em manutenção',
  TRANSFERIDO: 'Transferido',
  PERDIDO: 'Perdido',
  BAIXADO: 'Baixado',
}

export const ITEM_CONDITION_LABELS: Record<ItemCondition, string> = {
  NOVO: 'Novo',
  BOM: 'Bom',
  REGULAR: 'Regular',
  DANIFICADO: 'Danificado',
  CRITICA: 'Condição crítica',
}

export const MOTIVO_BAIXA_LABELS: Record<MotivoBaixa, string> = {
  DESCARTADO: 'Descartado',
  VENDIDO: 'Vendido',
  DOADO: 'Doado',
  PERDIDO: 'Perdido',
  FURTADO: 'Furtado',
  DANIFICADO: 'Danificado',
  OBSOLETO: 'Obsoleto',
  DEVOLVIDO: 'Devolvido',
  OUTRO: 'Outro',
}

export const TRANSFER_STATUS_LABELS: Record<TransferStatus, string> = {
  SOLICITADA: 'Solicitada',
  APROVADA: 'Aprovada',
  EM_TRANSITO: 'Em trânsito',
  RECEBIDA: 'Recebida',
  CANCELADA: 'Cancelada',
  RECUSADA: 'Recusada',
}

export const TICKET_STATUS_LABELS: Record<TicketStatus, string> = {
  ABERTO: 'Aberto',
  EM_ANDAMENTO: 'Em atendimento',
  AGUARDANDO: 'Aguardando',
  RESOLVIDO: 'Resolvido',
  FECHADO: 'Fechado',
  REABERTO: 'Reaberto',
  CANCELADO: 'Cancelado',
}

export const TICKET_PRIORITY_LABELS: Record<TicketPriority, string> = {
  BAIXA: 'Baixa',
  MEDIA: 'Média',
  ALTA: 'Alta',
  CRITICA: 'Crítica',
}

export const TICKET_CATEGORY_LABELS: Record<TicketCategory, string> = {
  MANUTENCAO: 'Manutenção',
  TRANSFERENCIA: 'Transferência',
  SUBSTITUICAO: 'Substituição de bem',
  INCIDENTE: 'Incidente',
  SOLICITACAO: 'Solicitação',
  INVENTARIO: 'Inventário',
  DEVOLUCAO: 'Devolução',
  PERDA: 'Perda',
  OUTROS: 'Outros',
}

export const UNIT_TYPE_LABELS: Record<UnitType, string> = {
  DEPARTAMENTO_INTERNO: 'Departamento interno',
  FILIAL: 'Filial',
  LOCATARIO: 'Locatário',
  DEPOSITO: 'Depósito',
  OUTRO: 'Outro',
}

export const USER_ROLE_LABELS: Record<UserRole, string> = {
  ADMIN: 'Administrador',
  OPERATOR: 'Operador',
  USER: 'Usuário',
}

export const ITEM_STATUS_OPTIONS = Object.entries(ITEM_STATUS_LABELS).map(([value, label]) => ({ value: value as ItemStatus, label }))
export const ITEM_CONDITION_OPTIONS = Object.entries(ITEM_CONDITION_LABELS).map(([value, label]) => ({ value: value as ItemCondition, label }))
export const MOTIVO_BAIXA_OPTIONS = Object.entries(MOTIVO_BAIXA_LABELS).map(([value, label]) => ({ value: value as MotivoBaixa, label }))
export const TRANSFER_TYPE_LABELS: Record<ApiTipoTransferencia, string> = {
  INTERNA: 'Dentro da mesma unidade',
  ENTRE_UNIDADES: 'Entre unidades',
  ENTREGA: 'Entrega do depósito ao setor',
  RECOLHIMENTO: 'Recolhimento ao depósito',
  MANUTENCAO_ENVIO: 'Envio para manutenção',
  MANUTENCAO_RETORNO: 'Retorno da manutenção',
  SUBSTITUICAO: 'Substituição de bem',
}

export const TRANSFER_PART_LABELS: Record<ApiParteTermo, string> = {
  RECEBEDOR_ENTREGA: 'Termo de recebimento',
  RECEBEDOR_RECOLHIMENTO: 'Termo de recolhimento',
}

export const TRANSFER_STATUS_OPTIONS = Object.entries(TRANSFER_STATUS_LABELS).map(([value, label]) => ({ value: value as TransferStatus, label }))
export const TICKET_STATUS_OPTIONS = Object.entries(TICKET_STATUS_LABELS).map(([value, label]) => ({ value: value as TicketStatus, label }))
export const TICKET_PRIORITY_OPTIONS = Object.entries(TICKET_PRIORITY_LABELS).map(([value, label]) => ({ value: value as TicketPriority, label }))
export const TICKET_CATEGORY_OPTIONS = Object.entries(TICKET_CATEGORY_LABELS).map(([value, label]) => ({ value: value as TicketCategory, label }))
export const UNIT_TYPE_OPTIONS = Object.entries(UNIT_TYPE_LABELS).map(([value, label]) => ({ value: value as UnitType, label }))

/** Rótulos dos tipos de entidade da trilha de auditoria (nomes técnicos do backend). */
export const ENTITY_TYPE_LABELS: Record<string, string> = {
  Item: 'Item',
  Transferencia: 'Transferência',
  Chamado: 'Chamado',
  UnidadeOrganizacional: 'Unidade',
  Localizacao: 'Localização',
  CategoriaItem: 'Categoria',
  Users: 'Usuário',
}
