// Metadados dos relatórios exibidos na tela Relatórios. O cálculo é feito no backend
// (GET /relatorios/executar/{id}), que também devolve as opções de cada filtro.
export type { ReportPreview, ReportResult } from '@/api/reports'

export type ReportCategory = 'Inventário' | 'Patrimonial' | 'Transferências' | 'Chamados' | 'Legados'

export interface ReportFilterField {
  key: string
  label: string
  type: 'select' | 'date'
}

export interface ReportDefinition {
  id: string
  category: ReportCategory
  title: string
  description: string
  filters: ReportFilterField[]
}

export const reportDefinitions: ReportDefinition[] = [
  {
    id: 'inv-status',
    category: 'Inventário',
    title: 'Itens por status',
    description: 'Distribuição dos itens do inventário por status operacional (em uso, disponível, manutenção, baixado).',
    filters: [{ key: 'unit', label: 'Unidade', type: 'select' }, { key: 'category', label: 'Categoria', type: 'select' }],
  },
  {
    id: 'inv-category',
    category: 'Inventário',
    title: 'Itens por categoria',
    description: 'Quantidade de itens agrupados por categoria de ativo.',
    filters: [{ key: 'unit', label: 'Unidade', type: 'select' }],
  },
  {
    id: 'inv-unit',
    category: 'Inventário',
    title: 'Itens por unidade',
    description: 'Quantidade de itens agrupados por unidade responsável.',
    filters: [{ key: 'category', label: 'Categoria', type: 'select' }, { key: 'status', label: 'Status', type: 'select' }],
  },
  {
    id: 'inv-location',
    category: 'Inventário',
    title: 'Itens por localização',
    description: 'Itens presentes em cada local, com patrimônio, número de série, categoria, status, condição, responsável e valor.',
    filters: [
      { key: 'location', label: 'Localização', type: 'select' },
      { key: 'unit', label: 'Unidade', type: 'select' },
      { key: 'category', label: 'Categoria', type: 'select' },
      { key: 'status', label: 'Status', type: 'select' },
    ],
  },
  {
    id: 'inv-no-serial',
    category: 'Inventário',
    title: 'Itens sem número de série',
    description: 'Itens cadastrados sem número de série preenchido — risco de identificação em auditorias.',
    filters: [{ key: 'unit', label: 'Unidade', type: 'select' }, { key: 'category', label: 'Categoria', type: 'select' }],
  },
  {
    id: 'inv-written-off',
    category: 'Inventário',
    title: 'Itens baixados',
    description: 'Itens com baixa registrada, incluindo motivo e data.',
    filters: [{ key: 'unit', label: 'Unidade', type: 'select' }, { key: 'category', label: 'Categoria', type: 'select' }],
  },
  {
    id: 'pat-total-value',
    category: 'Patrimonial',
    title: 'Valor total do patrimônio',
    description: 'Soma do valor de aquisição dos itens ativos (exclui itens baixados).',
    filters: [{ key: 'unit', label: 'Unidade', type: 'select' }, { key: 'category', label: 'Categoria', type: 'select' }],
  },
  {
    id: 'pat-value-category',
    category: 'Patrimonial',
    title: 'Valor por categoria',
    description: 'Valor de aquisição somado e agrupado por categoria de ativo.',
    filters: [{ key: 'unit', label: 'Unidade', type: 'select' }],
  },
  {
    id: 'trf-status',
    category: 'Transferências',
    title: 'Transferências por status',
    description: 'Volume de transferências agrupado pelo status atual do fluxo.',
    filters: [{ key: 'unit', label: 'Destino', type: 'select' }, { key: 'type', label: 'Tipo', type: 'select' }, { key: 'from', label: 'De', type: 'date' }, { key: 'to', label: 'Até', type: 'date' }],
  },
  {
    id: 'trf-period',
    category: 'Transferências',
    title: 'Transferências por período',
    description: 'Lista detalhada de transferências solicitadas dentro de um intervalo de datas.',
    filters: [{ key: 'status', label: 'Status', type: 'select' }, { key: 'type', label: 'Tipo', type: 'select' }, { key: 'from', label: 'De', type: 'date' }, { key: 'to', label: 'Até', type: 'date' }],
  },
  {
    id: 'trf-substitution',
    category: 'Transferências',
    title: 'Substituições de bens',
    description: 'Cada item substituído com o substituto que entrou no lugar dele, o destino e o chamado de origem.',
    filters: [{ key: 'unit', label: 'Setor', type: 'select' }, { key: 'from', label: 'De', type: 'date' }, { key: 'to', label: 'Até', type: 'date' }],
  },
  {
    id: 'tkt-status',
    category: 'Chamados',
    title: 'Chamados por status',
    description: 'Volume de chamados agrupado por status atual.',
    filters: [{ key: 'category', label: 'Categoria', type: 'select' }, { key: 'responsible', label: 'Responsável', type: 'select' }],
  },
  {
    id: 'tkt-priority',
    category: 'Chamados',
    title: 'Chamados por prioridade',
    description: 'Volume de chamados agrupado por nível de prioridade.',
    filters: [{ key: 'category', label: 'Categoria', type: 'select' }],
  },
  {
    id: 'tkt-category',
    category: 'Chamados',
    title: 'Chamados por categoria',
    description: 'Volume de chamados agrupado por categoria do problema.',
    filters: [{ key: 'status', label: 'Status', type: 'select' }],
  },
  {
    id: 'tkt-mttr',
    category: 'Chamados',
    title: 'Tempo médio de atendimento',
    description: 'Tempo médio entre a abertura e a resolução dos chamados concluídos.',
    filters: [{ key: 'category', label: 'Categoria', type: 'select' }],
  },
  {
    id: 'leg-movement',
    category: 'Legados',
    title: 'Movimentação',
    description: 'Transferências concluídas (itens efetivamente recebidos) dentro de um período.',
    filters: [{ key: 'unit', label: 'Destino', type: 'select' }, { key: 'from', label: 'De', type: 'date' }, { key: 'to', label: 'Até', type: 'date' }],
  },
  {
    id: 'leg-changes',
    category: 'Legados',
    title: 'Alterações',
    description: 'Registro de alterações de campo nos itens do inventário.',
    filters: [{ key: 'field', label: 'Campo', type: 'select' }, { key: 'from', label: 'De', type: 'date' }, { key: 'to', label: 'Até', type: 'date' }],
  },
  {
    id: 'leg-quantity',
    category: 'Legados',
    title: 'Quantidade detalhada',
    description: 'Quantidade de itens detalhada por categoria e unidade.',
    filters: [{ key: 'category', label: 'Categoria', type: 'select' }, { key: 'unit', label: 'Unidade', type: 'select' }],
  },
]

export const REPORT_CATEGORIES: ReportCategory[] = ['Inventário', 'Patrimonial', 'Transferências', 'Chamados', 'Legados']
