import { api } from '@/api/client'

export type ReportPreview =
  | { kind: 'summary'; value: string; label: string; sublabel?: string }
  | { kind: 'breakdown'; items: { label: string; count: number; extra?: string }[]; total?: number }
  | { kind: 'table'; columns: string[]; rows: (string | number)[][]; summary?: string; totalRows?: number }

export interface ReportResult {
  preview: ReportPreview
  /** Na pré-visualização vem só o início das linhas (e o total); csvRows chega vazio — use completo. */
  /** Registros que compõem um resumo/agrupamento (também é o que a exportação leva). */
  details?: { columns: string[]; rows: (string | number)[][]; total?: number }
  csvColumns: string[]
  csvRows: (string | number)[][]
  /** Opções de cada filtro do relatório, calculadas no backend. */
  opcoes: Record<string, { label: string; value: string }[]>
}

/** Executa o relatório no backend com os filtros informados (valores vazios são ignorados). */
export function runReport(id: string, filters: Record<string, string>, completo = false): Promise<ReportResult> {
  const params = new URLSearchParams()
  if (completo) params.set('completo', 'true')
  for (const [k, v] of Object.entries(filters)) if (v) params.set(k, v)
  const qs = params.toString()
  return api.get<ReportResult>(`/relatorios/executar/${id}${qs ? `?${qs}` : ''}`)
}
