import { api } from '@/api/client'

export interface ApiResumoDashboard {
  inventario: { total: number; emUso: number; disponivel: number; manutencao: number; baixado: number }
  transferencias: { aprovacao: number; envio: number; recebimento: number }
  chamados: { abertos: number; criticos: number; aguardando: number }
}

/** Indicadores calculados no banco (contagens), sem baixar as listas completas. */
export function getDashboardSummary(): Promise<ApiResumoDashboard> {
  return api.get<ApiResumoDashboard>('/dashboard/resumo')
}
