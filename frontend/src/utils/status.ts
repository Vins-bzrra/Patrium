import type { ItemCondition, ItemStatus, TransferStatus, TicketStatus, TicketPriority } from '@/data/enums'

type BadgeVariant = 'neutral' | 'primary' | 'success' | 'warning' | 'error' | 'info'

export function itemStatusVariant(status: ItemStatus): BadgeVariant {
  switch (status) {
    case 'ATIVO': return 'success'
    case 'REGISTRADO': return 'info'
    case 'MANUTENCAO': return 'warning'
    case 'TRANSFERIDO': return 'info'
    case 'PERDIDO': return 'error'
    case 'BAIXADO': return 'neutral'
  }
}

export function conditionVariant(condition: ItemCondition): BadgeVariant {
  switch (condition) {
    case 'NOVO': return 'success'
    case 'BOM': return 'info'
    case 'REGULAR': return 'warning'
    case 'DANIFICADO': return 'error'
    case 'CRITICA': return 'error'
  }
}

export function transferStatusVariant(status: TransferStatus): BadgeVariant {
  switch (status) {
    case 'RECEBIDA': return 'success'
    case 'CANCELADA': return 'neutral'
    case 'RECUSADA': return 'error'
    case 'SOLICITADA': return 'warning'
    case 'APROVADA': return 'info'
    case 'EM_TRANSITO': return 'info'
  }
}

export function ticketStatusVariant(status: TicketStatus): BadgeVariant {
  switch (status) {
    case 'ABERTO': return 'warning'
    case 'EM_ANDAMENTO': return 'info'
    case 'AGUARDANDO': return 'warning'
    case 'RESOLVIDO': return 'success'
    case 'FECHADO': return 'neutral'
    case 'REABERTO': return 'warning'
    case 'CANCELADO': return 'neutral'
  }
}

export function priorityVariant(priority: TicketPriority): BadgeVariant {
  switch (priority) {
    case 'ALTA': return 'error'
    case 'CRITICA': return 'error'
    case 'MEDIA': return 'warning'
    case 'BAIXA': return 'neutral'
  }
}
