import { api } from '@/api/client'

export interface ApiNotificacao {
  id: string
  variante: 'neutral' | 'info' | 'warning' | 'error'
  titulo: string
  descricao: string | null
  link: string
  dataHora: string
}

/** Pendências calculadas pelo backend para o usuário logado (somem quando resolvidas). */
export function listNotifications(): Promise<ApiNotificacao[]> {
  return api.get<ApiNotificacao[]>('/notificacoes')
}
