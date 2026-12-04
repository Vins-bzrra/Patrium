// Tipos espelhando os formatos de resposta da API (com.vins.patrium.dto.resposta.Respostas).
// Datas chegam em ISO-8601 (ex.: "2026-10-31T14:20:00").

export type ApiStatusItem = 'REGISTRADO' | 'ATIVO' | 'MANUTENCAO' | 'TRANSFERIDO' | 'PERDIDO' | 'BAIXADO'
export type ApiCondicaoItem = 'NOVO' | 'BOM' | 'REGULAR' | 'DANIFICADO' | 'CRITICA'
export type ApiMotivoBaixa = 'DESCARTADO' | 'VENDIDO' | 'DOADO' | 'PERDIDO' | 'FURTADO' | 'DANIFICADO' | 'OBSOLETO' | 'DEVOLVIDO' | 'OUTRO'
export type ApiStatusTransferencia = 'SOLICITADA' | 'APROVADA' | 'EM_TRANSITO' | 'RECEBIDA' | 'CANCELADA' | 'RECUSADA'
export type ApiStatusChamado = 'ABERTO' | 'EM_ANDAMENTO' | 'AGUARDANDO' | 'RESOLVIDO' | 'FECHADO' | 'REABERTO' | 'CANCELADO'
export type ApiPrioridadeChamado = 'BAIXA' | 'MEDIA' | 'ALTA' | 'CRITICA'
export type ApiCategoriaChamado = 'MANUTENCAO' | 'TRANSFERENCIA' | 'SUBSTITUICAO' | 'INCIDENTE' | 'SOLICITACAO' | 'INVENTARIO' | 'DEVOLUCAO' | 'PERDA' | 'OUTROS'

/** Regras da transferência: definem aprovação, termos e destino dos itens. */
export type ApiTipoTransferencia =
  | 'INTERNA'
  | 'ENTRE_UNIDADES'
  | 'ENTREGA'
  | 'RECOLHIMENTO'
  | 'MANUTENCAO_ENVIO'
  | 'MANUTENCAO_RETORNO'
  | 'SUBSTITUICAO'

/** Papel do item na transferência. */
export type ApiPapelItemTransferencia = 'MOVIMENTADO' | 'ENTREGUE' | 'RECOLHIDO'

/** Quem recebe os itens e assina o termo correspondente. */
export type ApiParteTermo = 'RECEBEDOR_ENTREGA' | 'RECEBEDOR_RECOLHIMENTO'
export type ApiTipoUnidadeOrganizacional = 'DEPARTAMENTO_INTERNO' | 'FILIAL' | 'LOCATARIO' | 'DEPOSITO' | 'OUTRO'
export type ApiUserRole = 'ADMIN' | 'OPERATOR' | 'USER'

/** Tipos de entidade usados pela trilha de auditoria do backend. */
export type ApiTipoEntidade = 'Item' | 'Transferencia' | 'Chamado' | 'UnidadeOrganizacional' | 'Localizacao' | 'CategoriaItem' | 'Users'

export interface ApiCategoriaItem {
  id: number
  nome: string
  categoriaPaiId: number | null
  ativo: boolean
}

export interface ApiLocalizacao {
  id: number
  nome: string
  descricao: string | null
  unidadeOrganizacionalId: number | null
  ativo: boolean
}

export interface ApiUnidadeOrganizacional {
  id: number
  nome: string
  codigo: string | null
  tipo: ApiTipoUnidadeOrganizacional
  descricao: string | null
  unidadePaiId: number | null
  ativo: boolean
}

export interface ApiUser {
  id: number
  name: string
  lastName: string | null
  registrationNumber: string
  userRole: ApiUserRole
  status: 'ATIVO' | 'INATIVO'
  createdAt: string | null
  /** Unidade do usuário (obrigatória para USER: define a unidade dos chamados dele). */
  unidadeId?: number | null
  unidadeNome?: string | null
  email?: string | null
  telefone?: string | null
  /** Módulos habilitados para o papel (só vem em /users/me). */
  modulos?: ApiModulo[] | null
}

export type ApiModulo = 'INVENTARIO' | 'ORGANIZACAO' | 'TRANSFERENCIAS' | 'CHAMADOS' | 'RELATORIOS' | 'AUDITORIA'

export interface ApiItem {
  id: number
  marca: string
  modelo: string
  patrimonio: string
  dataAquisicao: string
  fornecedor: string
  valorAquisicao: number | null
  unidadeResponsavelId: number | null
  unidadeResponsavelNome: string | null
  localizacaoId: number | null
  localizacaoNome: string | null
  categoriaId: number | null
  categoriaNome: string | null
  status: ApiStatusItem
  condicao: ApiCondicaoItem
  numeroSerie: string | null
  descricao: string | null
  responsavelAtual: string | null
  dataBaixa: string | null
  motivoBaixa: ApiMotivoBaixa | null
  observacaoBaixa: string | null
  /** Preenchidos só enquanto o item está emprestado. */
  emprestadoEm: string | null
  devolucaoPrevista: string | null
  emprestimoVencido: boolean
}

export interface ApiMovimentacao {
  id: number
  tipo: string
  origem: string
  localizacaoOrigem: string | null
  destino: string
  localizacaoDestino: string | null
  usuarioNome: string
  usuarioMatricula: string
  dataHora: string
}

export interface ApiItemDetail {
  item: ApiItem
  history: ApiMovimentacao[]
}

export interface ApiAlteracaoItem {
  id: number
  atributo: string
  valorAnterior: string
  valorNovo: string
  usuarioNome: string
  usuarioMatricula: string
  dataHora: string
}

export interface ApiTransferenciaItemRef {
  itemId: number
  patrimonio: string
  descricao: string
  marca: string | null
  modelo: string | null
  unidadeOrigemId: number | null
  unidadeOrigemNome: string | null
  localizacaoOrigemNome: string | null
  papel: ApiPapelItemTransferencia
  unidadeDestinoNome: string | null
  localizacaoDestinoNome: string | null
  /** Item que este (ENTREGUE) substitui. */
  substituiPatrimonio: string | null
}

export interface ApiDocumentoTransferencia {
  origem: 'GERADO' | 'UPLOAD'
  nomeArquivo: string
  criadoEm: string
  enviadoPorNome: string
  assinado: boolean
  assinadoPorNome: string | null
  dataAssinatura: string | null
  aptoParaRecebimento: boolean
  /** Hash SHA-256 (hex) do PDF no momento da assinatura — selo de integridade, não um certificado. */
  hashSha256: string | null
  /** true quando quem assinou é da equipe interna (ADMIN/OPERATOR). */
  assinadoPorInterno: boolean
  parte: ApiParteTermo
}

export interface ApiTransferencia {
  id: number
  tipo: ApiTipoTransferencia
  itens: ApiTransferenciaItemRef[]
  unidadeDestinoId: number | null
  unidadeDestinoNome: string | null
  localizacaoDestinoId: number | null
  localizacaoDestinoNome: string | null
  status: ApiStatusTransferencia
  solicitanteId: number | null
  solicitanteNome: string | null
  responsavelId: number | null
  responsavelNome: string | null
  motivo: string | null
  observacao: string | null
  motivoCancelamento: string | null
  criadoEm: string
  atualizadoEm: string
  documento: ApiDocumentoTransferencia | null
  /** Todos os termos da transferência, um por parte exigida pelo tipo. */
  termos: ApiDocumentoTransferencia[]
  chamadoId: number | null
}

export interface ApiChamado {
  id: number
  titulo: string
  /** Patrimônios dos bens pedidos para substituição. */
  itensSubstituicao?: string[]
  descricao: string
  prioridade: ApiPrioridadeChamado
  categoria: ApiCategoriaChamado
  status: ApiStatusChamado
  itemId: number | null
  itemPatrimonio: string | null
  itemDescricao: string | null
  itemMarca: string | null
  itemModelo: string | null
  unidadeId: number | null
  unidadeNome: string | null
  solicitanteId: number | null
  solicitanteNome: string | null
  responsavelId: number | null
  responsavelNome: string | null
  solucao: string | null
  motivoEncerramento: string | null
  criadoEm: string
  atualizadoEm: string
  /** Transferências abertas a partir deste chamado; o termo só vem depois do recebimento. */
  transferencias: ApiTransferenciaVinculada[]
}

export interface ApiTransferenciaVinculada {
  id: number
  status: ApiStatusTransferencia
  documento: ApiDocumentoTransferencia | null
}

export interface ApiComentarioChamado {
  id: number
  autorId: number | null
  autorNome: string | null
  texto: string
  tipo: 'COMENTARIO' | 'MUDANCA_STATUS'
  dataHora: string
}

/** Página de resultados (paginação feita no backend; página começa em 1). */
export interface ApiPagina<T> {
  conteudo: T[]
  pagina: number
  tamanho: number
  total: number
  totalPaginas: number
  /** Total sem filtros (para o "X de Y" da interface). */
  totalGeral: number
}

export interface ApiAuditEntry {
  id: number
  atorId: number | null
  atorNome: string
  atorMatricula: string
  timestamp: string
  tipoEntidade: ApiTipoEntidade | string
  entidadeId: number
  acao: string
  descricao: string
  valorAnterior: string | null
  valorNovo: string | null
  /** Patrimônio, quando o evento é de um Item (para montar o link sem carregar o inventário). */
  itemPatrimonio?: string | null
}
