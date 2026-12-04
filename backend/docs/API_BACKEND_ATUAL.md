# Endpoints atuais do backend (Patrium)

Base path: `/api` (porta 8082; no Docker, acessada pelo nginx em `http://localhost:8080/api`). Tudo exige autenticação, exceto `POST /users/login`.

**Autenticação**: o login devolve o JWT no cookie `patrium_token` (httpOnly, `SameSite=Lax`, `Secure` conforme `COOKIE_SECURE`), que o navegador envia sozinho. O header `Authorization: Bearer <token>` continua aceito para integrações fora do navegador. O token dura 10 min e é renovado automaticamente perto de expirar (novo cookie e header de resposta `NewToken`).

**Logout**: `DELETE /users/logout` revoga o token. A revogação fica gravada no banco (tabela `token_revogado`, só o hash SHA-256), então vale mesmo após reiniciar o servidor. Registros expirados são apagados de hora em hora.

**CORS**: por padrão só a mesma origem (frontend e API atrás do mesmo nginx). Outras origens podem ser liberadas em `CORS_ALLOWED_ORIGINS` (lista separada por vírgula, aceita curingas), lida em `SecurityConfig.corsConfigurationSource()`.

Todas as respostas usam DTOs planos (`com.vins.patrium.dto.resposta`), com nomes já resolvidos (`*Nome`), datas em ISO-8601 e enums como string. Esses DTOs espelham os tipos de `frontend/src/api/types.ts`.

## Papéis e permissões

São três papéis ([MapaPermissoes](../src/main/java/com/vins/patrium/security/MapaPermissoes.java)). O `USER` representa o **cliente externo**, que só abre e acompanha os próprios chamados. A V14 criou os usuários `user004` e `user005` com esse papel.

| Permissão | USER | OPERATOR | ADMIN |
|---|:-:|:-:|:-:|
| `CHAMADO_CREATE` | ✔ | ✔ | ✔ |
| `ACESSO_INTERNO` (todo o resto da API) | | ✔ | ✔ |
| `ITEM_*`, `CATEGORIA_MANAGE`, `UNIDADE_MANAGE`, `LOCALIZACAO_MANAGE` | | ✔ | ✔ |
| `TRANSFERENCIA_*`, `CHAMADO_UPDATE`, `AUDITORIA_VIEW`, `RELATORIO_VIEW` | | ✔ | ✔ |
| `CHAMADO_ENCERRADOS_VIEW`, `USUARIO_MANAGE` | | | ✔ |

### Usuário externo (USER)

Os papéis OPERATOR e USER são editáveis em Administração → Permissões (`GET/PUT /permissoes`, tabela `permissao_papel`, lida pelo `PermissaoService`); a tabela acima mostra o padrão.

O [SecurityConfig](../src/main/java/com/vins/patrium/security/SecurityConfig.java) exige `ACESSO_INTERNO` em toda a API, exceto nestas rotas, que são as únicas acessíveis ao `USER`:

- `GET`/`PATCH /users/me`, `PATCH /users/me/senha`, `GET`/`PUT /users/me/preferencias` e `DELETE /users/logout`;
- `GET /chamado`, `GET /chamado/{id}` e `GET /chamado/{id}/comentarios`;
- `POST /chamado`, `GET /chamado/itens` e `POST /chamado/{id}/comentarios`;
- `GET /transferencia/{id}/documento`;
- `GET /notificacoes`, `GET /busca`, `GET /chamado/favoritos` e `PUT`/`DELETE /chamado/{id}/favorito`.

Nelas, o `USER` **só enxerga os chamados que ele mesmo abriu**:
- `GET /chamado` lista apenas os próprios;
- chamados de terceiros respondem `404`, como se não existissem;
- o termo de transferência só pode ser baixado quando a transferência foi aberta a partir de um chamado dele.

Todo `USER` precisa ter **unidade** (`users.unidade_id`). Ao abrir chamado, a unidade é sempre a dele (o `unidadeId` enviado é ignorado) e o `itemId`, se informado, precisa ser da unidade dele ou de uma descendente; sem unidade, `POST /chamado` responde `400`.

Ações de atendimento (atribuir, iniciar, resolver, fechar etc.) exigem `CHAMADO_UPDATE` e não estão disponíveis ao `USER`.

Nas tabelas abaixo, "autenticado" significa qualquer usuário com token válido.

## Users (`/api/users`)

| Método | Rota | Permissão | Entrada | Retorno |
|---|---|---|---|---|
| POST | `/login` | público | `{ registrationNumber, password }` | token (string). `400` se inválido ou inativo |
| DELETE | `/logout` | autenticado | — | mensagem (invalida o token) |
| GET | `/me` | autenticado | — | `User` do token |
| PATCH | `/me` | autenticado | `{ name, lastName, email?, telefone? }` | `User`. `400` se e-mail inválido/duplicado ou telefone sem DDD |
| PATCH | `/me/senha` | autenticado | `{ senhaAtual, novaSenha }` (mín. 6) | `204`. `400` se a senha atual não confere |
| GET | `/me/preferencias` | autenticado | — | JSON livre salvo pelo frontend, ou `204` se nada salvo |
| PUT | `/me/preferencias` | autenticado | JSON (até 10 KB) | `204` |
| GET | `/responsaveis` | autenticado | — | `User[]` ativos (OPERATOR e ADMIN), para atribuir chamados |
| POST | `/register` | `USUARIO_MANAGE` | `{ name, lastName, registrationNumber, password, userRole: ADMIN\|OPERATOR\|USER, unidadeId?, email?, telefone? }` (obrigatório para `USER`) | vazio |
| GET | `/search` | `USUARIO_MANAGE` | — | `User[]` ativos **e inativos** (ordenados por nome) |
| GET | `/user?registration=` | `USUARIO_MANAGE` | — | `{ name }` |
| PATCH | `/{id}/inativar` | `USUARIO_MANAGE` | `{ texto }` (motivo) | mensagem. `404` se não encontrado |
| PATCH | `/{id}/reativar` | `USUARIO_MANAGE` | `{ texto? }` | `User` |
| PATCH | `/{id}/unidade` | `USUARIO_MANAGE` | `{ unidadeId }` (`null` só para OPERATOR/ADMIN) | `User` |
| PATCH | `/reset-password` | `USUARIO_MANAGE` | `{ idUser, newPassword }` | mensagem |

`User`: `{ id, name, lastName, registrationNumber, userRole, status, createdAt, unidadeId, unidadeNome, email, telefone }`.

## Item (`/api/item`)

| Método | Rota | Permissão | Entrada | Retorno |
|---|---|---|---|---|
| GET | `?incluirBaixados=` | autenticado | default `false` | `Item[]` |
| POST | `/search` | autenticado | filtros opcionais (marca, modelo, patrimonio, numeroSerie, categoriaId, unidadeResponsavelId, localizacaoId, status, condicao…) | `Item[]`. Sem `status`, ignora os baixados |
| GET | `/id/{id}` | autenticado | — | `{ item: Item, history: Movimentacao[] }`. `404` se não existir |
| GET | `/patrimonio/{patrimonio}` | autenticado | — | idem |
| GET | `/{id}/alteracoes` | autenticado | — | `AlteracaoItem[]` (mais recentes primeiro) |
| PATCH | `/{id}/responsavel` | `ACESSO_INTERNO` | `{ texto, tipo?: ATRIBUICAO\|EMPRESTIMO\|DEVOLUCAO }` | `Item`. Define ou remove com quem o item está e registra a movimentação |
| GET | `/pagina?page=&size=&brand=&category=&status=&unit=&location=&model=&patrimonio=&serialNumber=` | autenticado | `page` começa em 1, `size` máx. 200 (padrão 25) | `Pagina<Item>`: `{ conteudo, pagina, tamanho, total, totalPaginas, totalGeral }`. Filtros por igualdade (marca/categoria/status/unidade/localização) ou "contém" (modelo/patrimônio/série); `location=Não definida` filtra item sem localização |
| GET | `/opcoes-filtro` | autenticado | — | `{ brand, category, status, unit, location }`, cada um `string[]` com os valores existentes no banco |
| POST | `/register` | `ITEM_CREATE` | marca, modelo, patrimonio, dataAquisicao, fornecedor, valorAquisicao, unidadeResponsavelId, localizacaoId, status?, condicao, categoriaId, numeroSerie?, descricao? | vazio. Usa o `status` enviado (padrão `REGISTRADO`; não aceita `BAIXADO` nem `TRANSFERIDO`) |
| POST | `/register/lote` | `ITEM_CREATE` | `ItemDTO[]` (até 500) | `{ cadastrados }`. Transação única: se uma linha falhar, **nenhuma** é gravada; o erro aponta o número da linha e o patrimônio |
| POST | `/update` | `ITEM_UPDATE` | mesmos campos, parciais, mais `id` | vazio. Cada atributo alterado vira um `ItemChange`; troca de unidade ou localização e entrada ou saída de manutenção também viram movimentação no `history` |
| POST | `/{id}/baixar` | `ITEM_DISPOSE` | `{ motivo: MotivoBaixa, observacao? }` | vazio (baixa lógica) |
| GET | `/permission`, `/quantity`, `/quantity-report`, `/moviment-report`, `/change-report` | autenticado | — | legados, não usados pelo frontend |

`Item`: `{ id, marca, modelo, patrimonio, dataAquisicao, fornecedor, valorAquisicao, unidadeResponsavelId/Nome, localizacaoId/Nome, categoriaId/Nome, status, condicao, numeroSerie, descricao, responsavelAtual, dataBaixa, motivoBaixa, observacaoBaixa, emprestadoEm, devolucaoPrevista, emprestimoVencido }`.

`GET /item?incluirBaixados=` e `POST /item/search` continuam existindo (sem paginação) para quem precisar da lista inteira; `GET /item/pagina` é o usado pela tela Inventário.

## Categoria, Localização e Unidade organizacional

As três seguem o mesmo padrão: listagem com inativas opcionais, criação, edição, inativação e reativação (`*_MANAGE` para escrita).

| Método | Rota | Permissão | Entrada | Retorno |
|---|---|---|---|---|
| GET | `/api/categoria-item?incluirInativas=` | autenticado | default `false` | `{ id, nome, categoriaPaiId, ativo }[]` |
| POST / PUT | `/api/categoria-item` / `/{id}` | `CATEGORIA_MANAGE` | `{ nome, categoriaPaiId? }` | categoria |
| PATCH | `/api/categoria-item/{id}/inativar` / `/reativar` | `CATEGORIA_MANAGE` | — | vazio / categoria |
| GET | `/api/localizacao?incluirInativas=` | autenticado | default `false` | `{ id, nome, descricao, unidadeOrganizacionalId, ativo }[]` |
| POST / PUT | `/api/localizacao` / `/{id}` | `LOCALIZACAO_MANAGE` | `{ nome, descricao?, unidadeOrganizacionalId? }` | localização |
| PATCH | `/api/localizacao/{id}/inativar` / `/reativar` | `LOCALIZACAO_MANAGE` | — | vazio / localização. Inativar falha se houver itens ativos nela |
| GET | `/api/unidade-organizacional?incluirInativas=` | autenticado | default `true` | `{ id, nome, codigo, tipo, descricao, unidadePaiId, ativo }[]` (lista plana) |
| GET | `/api/unidade-organizacional/{id}` | autenticado | — | unidade |
| GET | `/api/unidade-organizacional/raizes`, `/{id}/subunidades` | autenticado | — | legados, só as ativas |
| POST / PUT | `/api/unidade-organizacional` / `/{id}` | `UNIDADE_MANAGE` | `{ nome, codigo?, tipo, descricao?, unidadePaiId? }` | unidade |
| PATCH | `/api/unidade-organizacional/{id}/inativar` / `/reativar` | `UNIDADE_MANAGE` | — | vazio / unidade. Inativar falha se houver subunidades ativas ou itens vinculados |

## Transferência (`/api/transferencia`)

Fluxo: `SOLICITADA → APROVADA → EM_TRANSITO → RECEBIDA`. Os desvios possíveis são `RECUSADA` (a partir de SOLICITADA) e `CANCELADA` (a partir de qualquer estado aberto).

| Método | Rota | Permissão | Entrada | Retorno |
|---|---|---|---|---|
| POST | `/` | `TRANSFERENCIA_CREATE` | `{ itemIds[], unidadeDestinoId?, localizacaoDestinoId?, motivo?, observacao?, chamadoId? }` | `Transferencia`. Com `chamadoId`, é aberta **a partir desse chamado** (que não pode estar fechado nem cancelado) e o evento entra na linha do tempo dele |
| GET | `/` | autenticado | — | `Transferencia[]` (todas, sem paginação) |
| GET | `/pagina?page=&size=` | autenticado | `page` começa em 1, `size` máx. 200 (padrão 25) | `Pagina<Transferencia>`, mais recentes primeiro. É o que a tela Transferências usa |
| GET | `/{id}` | autenticado | — | `Transferencia`. `404` se não existir |
| POST | `/{id}/aprovar` | `TRANSFERENCIA_APROVAR` | — | `Transferencia` |
| POST | `/{id}/recusar` | `TRANSFERENCIA_APROVAR` | `{ motivo }` | `Transferencia` |
| POST | `/{id}/enviar` | `TRANSFERENCIA_ENVIAR` | — | `Transferencia`. **Gera o termo digital se ainda não houver documento** |
| POST | `/{id}/receber` | `TRANSFERENCIA_RECEBER` | — | `Transferencia`. **Exige termo apto (`409` caso contrário)**. Move os itens. Se veio de um chamado, **anexa o termo assinado ao chamado** (sem alterar o status dele) |
| POST | `/{id}/cancelar` | `TRANSFERENCIA_CANCELAR` | `{ motivo }` | `Transferencia` |
| POST | `/{id}/documento/gerar` | `TRANSFERENCIA_RECEBER` | — | `Transferencia`. (Re)gera o termo em PDF com o selo eletrônico da empresa; descarta assinatura anterior |
| POST | `/{id}/documento/upload` | `TRANSFERENCIA_RECEBER` | multipart `arquivos`: 1 PDF **ou** 1 a 20 JPG/JPEG (até 10 MB cada) | `Transferencia`. Imagens viram um PDF de uma página por imagem. O termo digitalizado já é considerado apto |
| POST | `/{id}/documento/assinar` | autenticado (ver abaixo) | `{ matricula?, senha? }` | `Transferencia`. Só para termo gerado e com status `EM_TRANSITO`. Equipe interna (`TRANSFERENCIA_RECEBER`): `matricula`/`senha` são de quem está fisicamente recebendo, reautenticadas aqui (podem ser de um usuário diferente de quem está logado, para a assinatura não poder ser feita em nome de outra pessoa). Cliente externo (`USER`): assina em nome dele mesmo, sem `matricula`/`senha` — só funciona se a transferência nasceu de um chamado dele. Refaz o PDF com o selo de assinado e grava o hash SHA-256 do PDF final (selo de integridade; não é um certificado digital) |
| GET | `/{id}/documento` | autenticado | — | PDF armazenado (`inline`). `404` se não houver |

Gerar e enviar documento só é aceito com a transferência `APROVADA` ou `EM_TRANSITO`.

O termo é **apto para recebimento** quando foi enviado como arquivo (termo físico já assinado) ou quando foi gerado e já assinado por quem recebe.

O nome da empresa no selo e os limites de upload vêm de Administração → Parâmetros.

`Transferencia`: `{ id, itens: [{ itemId, patrimonio, descricao, unidadeOrigemId/Nome, localizacaoOrigemNome }], unidadeDestinoId/Nome, localizacaoDestinoId/Nome, status, solicitanteId/Nome, responsavelId/Nome, motivo, observacao, motivoCancelamento, criadoEm, atualizadoEm, documento: Documento | null, chamadoId }`.

`Documento`: `{ origem: GERADO|UPLOAD, nomeArquivo, criadoEm, enviadoPorNome, assinado, assinadoPorNome, dataAssinatura, aptoParaRecebimento, hashSha256, assinadoPorInterno }`. `hashSha256` só vem preenchido quando assinado; `assinadoPorInterno` indica se quem assinou é ADMIN/OPERATOR (a tela não marca o cliente externo como externo).

## Chamado (`/api/chamado`)

| Método | Rota | Permissão | Entrada | Retorno |
|---|---|---|---|---|
| GET | `/` | autenticado | — | `Chamado[]`: todos para equipe interna, só os próprios para `USER` (sem paginação) |
| GET | `/pagina?page=&size=&status=&priority=&category=&responsible=&from=&to=&favoritos=` | autenticado | todos os filtros opcionais; `responsible` = id do usuário; `from`/`to` = `yyyy-MM-dd` (data de abertura); `favoritos=true` restringe aos favoritos do usuário | `Pagina<Chamado>`, mais recentes primeiro, com a mesma regra de visibilidade do `GET /` (`totalGeral` = total visível ao usuário). `400` com filtro inválido. Usado pelas telas Chamados e Favoritos |
| GET | `/{id}` | autenticado | — | `Chamado`. `404` se não existir |
| GET | `/{id}/comentarios` | autenticado | — | `Comentario[]` (ordem cronológica) |
| GET | `/itens?q=&unidadeId=` | autenticado | — | `Item[]` (até 20, sem baixados) para o formulário de novo chamado; `USER` só vê os da própria unidade e descendentes |
| POST | `/` | `CHAMADO_CREATE` | `{ titulo, descricao, prioridade, categoria, itemId?, unidadeId? }` | `Chamado`. Equipe interna: `unidadeId` ou a unidade do item. Item baixado é recusado |
| POST | `/{id}/comentarios` | autenticado | `{ texto }` | `Chamado`. Recusado em chamado fechado/cancelado |
| PATCH | `/{id}/atribuir/{responsavelId}` | `CHAMADO_UPDATE` | — | `Chamado` |
| POST | `/{id}/iniciar`, `/aguardar` | `CHAMADO_UPDATE` | — | `Chamado`. `409` em transição inválida |
| POST | `/{id}/resolver`, `/fechar`, `/reabrir`, `/cancelar` | `CHAMADO_UPDATE` | `{ texto }` | `Chamado`. `409` em transição inválida |
| GET | `/abertos` | `CHAMADO_UPDATE` | — | legado |
| GET | `/encerrados` | `CHAMADO_ENCERRADOS_VIEW` | — | legado |

Um chamado pode originar várias transferências (`POST /api/transferencia` com `chamadoId`). O status do chamado continua manual. Quando uma transferência dele é recebida, o termo assinado aparece em `transferencias[].documento` e a linha do tempo registra o anexo.

`Chamado`: `{ id, titulo, descricao, prioridade, categoria, status, itemId, itemPatrimonio, itemDescricao, unidadeId/Nome, solicitanteId/Nome, responsavelId/Nome, solucao, motivoEncerramento, criadoEm, atualizadoEm, transferencias: [{ id, status, documento: Documento | null }] }`. O `documento` vem preenchido assim que existir (inclusive pendente de assinatura), para o cliente externo poder assinar o próprio recebimento direto do chamado.

`Comentario`: `{ id, autorId, autorNome, texto, tipo: COMENTARIO|MUDANCA_STATUS, dataHora }`.

## Dashboard e relacionados

| Método | Rota | Permissão | Entrada | Retorno |
|---|---|---|---|---|
| GET | `/dashboard/resumo` | autenticado | — | `{ inventario: {total, emUso, disponivel, manutencao, baixado}, transferencias: {aprovacao, envio, recebimento}, chamados: {abertos, criticos, aguardando} }`, tudo via `COUNT` no banco. `criticos` soma prioridade ALTA e CRÍTICA |
| GET | `/relacionados?unidadeId=\|localizacaoId=\|categoriaId=\|itemId=` | autenticado | exatamente um dos quatro parâmetros | `{ itens: Item[], transferencias: Transferencia[], chamados: Chamado[] }`. Unidade e categoria somam subunidades/subcategorias |
| GET | `/relacionados/contagens` | autenticado | — | `{ unidades: {"<id>": {itens, transferencias, chamados}}, categorias: {"<id>": itens} }`, somando subunidades/subcategorias — usado pela árvore de Organização |

## Permissões e parâmetros (Administração)

| Método | Rota | Permissão | Entrada | Retorno |
|---|---|---|---|---|
| GET | `/permissoes` | `USUARIO_MANAGE` | — | `{ modulos: [{codigo, nome, descricao}], papeis: [{papel, modulos: {CODIGO: bool}, modulosEditaveis: []}] }` |
| PUT | `/permissoes/{papel}` | `USUARIO_MANAGE` | `{ "INVENTARIO": true, ... }` | matriz atualizada. `400` para ADMIN ou módulo não editável |
| GET | `/parametros` | `ACESSO_INTERNO` | — | `{ empresaNome, uploadTamanhoMaxMb, uploadMaxImagens, emprestimoPrazoDias }` |
| PUT | `/parametros` | `USUARIO_MANAGE` | mesmo formato (campos omitidos mantêm o valor) | parâmetros. `400` fora dos limites (1–50 MB, 1–50 imagens, 1–365 dias) |

## Notificações, busca, favoritos e exportação

| Método | Rota | Permissão | Entrada | Retorno |
|---|---|---|---|---|
| GET | `/notificacoes` | autenticado (inclui USER) | — | `[{ id, variante, titulo, descricao, link, dataHora }]`, calculadas para o usuário (máx. 30) |
| GET | `/busca?q=` | autenticado (inclui USER) | ≥ 2 caracteres ou um número | `{ itens, transferencias, chamados }` com `[{ id, titulo, subtitulo, status, link }]` (até 6 cada; USER só os próprios chamados) |
| GET | `/chamado/favoritos` | autenticado | — | `number[]` (mais recentes primeiro) |
| PUT / DELETE | `/chamado/{id}/favorito` | autenticado | — | `204`. O PUT devolve `404` se o usuário não pode ver o chamado |
| POST | `/exportacao/{xlsx\|pdf}?arquivo=` | `RELATORIO_VIEW` | `{ titulo, subtitulo?, colunas: [], linhas: [[]] }` (máx. 50 000 linhas) | arquivo (`attachment`) |

## Auditoria (`/api/auditoria`)

| Método | Rota | Permissão | Entrada | Retorno |
|---|---|---|---|---|
| GET | `/recentes?limite=` | autenticado | default 20 | `AuditEntry[]` |
| GET | `/entidade?tipo=&id=` | `AUDITORIA_VIEW` | `tipo`: Item, Transferencia, Chamado, UnidadeOrganizacional, Localizacao, CategoriaItem, Users | `AuditEntry[]` |
| GET | `/periodo?inicio=&fim=` | `AUDITORIA_VIEW` | `yyyy-MM-dd'T'HH:mm:ss` | `AuditEntry[]` |
| GET | `/ator/{atorId}?inicio=&fim=` | `AUDITORIA_VIEW` | idem | `AuditEntry[]` |
| GET | `/pagina?inicio=&fim=&tipo=&id=&acao=&ator=&page=&size=` | `AUDITORIA_VIEW` | `inicio`/`fim` obrigatórios; os demais opcionais; `page` começa em 1 (padrão 15/pág., máx. 200) | `Pagina<AuditEntry>`. Com `tipo` + `id`, ignora o período e traz o histórico da entidade |
| GET | `/opcoes` | `AUDITORIA_VIEW` | — | `{ acoes: string[], atores: string[] }`, valores distintos no banco |

`AuditEntry`: `{ id, atorId, atorNome, atorMatricula, timestamp, tipoEntidade, entidadeId, acao, descricao, valorAnterior, valorNovo, itemPatrimonio }`. `itemPatrimonio` só vem preenchido quando `tipoEntidade = "Item"` (resolvido em lote pelo controller, sem N+1).

A tela Auditoria usa `GET /pagina`; os demais endpoints (`entidade`, `periodo`, `ator`) continuam servindo quem precisar da lista sem paginação.

## Relatórios (`/api/relatorios`), com `RELATORIO_VIEW`

| Método | Rota | Entrada | Retorno |
|---|---|---|---|
| GET | `/executar/{id}` | filtros como query params (`unit`, `category`, `status`, `from`, `to`, `field`, `responsible`...; variam por relatório) | `{ preview: {kind: summary\|breakdown\|table, ...}, csvColumns, csvRows, opcoes: {filtro: [{label,value}]} }` |

`id` é um dos 16: `inv-status`, `inv-category`, `inv-unit`, `inv-no-serial`, `inv-written-off`, `pat-total-value`, `pat-value-category`, `trf-status`, `trf-period`, `tkt-status`, `tkt-priority`, `tkt-category`, `tkt-mttr`, `leg-movement`, `leg-changes`, `leg-quantity`. É o que a tela Relatórios usa hoje (`ReportDetailPage`); os filtros, rótulos e formatação (datas `dd/MM/yyyy`, moeda pt-BR) são calculados no `RelatorioExecutorService`, não mais no navegador.

Os endpoints antigos (`inventario/por-status`, `transferencias/por-periodo` etc., listados abaixo) continuam existindo mas **não são usados pelo frontend**: `inventario/por-status`, `inventario/por-categoria`, `inventario/por-unidade`, `inventario/sem-numero-serie`, `inventario/baixados`, `patrimonial/valor-total`, `patrimonial/valor-por-categoria`, `transferencias/por-status`, `transferencias/por-periodo?inicio=&fim=`, `chamados/por-status`, `chamados/por-prioridade`, `chamados/por-categoria`, `chamados/tempo-medio-atendimento`.

### Formato de `GET /relatorios/executar/{id}`

`{ preview, csvColumns, csvRows, opcoes, details? }`. `preview` é `summary` (`value`, `label`, `sublabel`), `breakdown` (`items: [{label, count, extra}]` com `extra` = percentual, `total`) ou `table` (`columns`, `rows`, `summary`). `details` (quando há) lista os registros que compõem o resumo/agrupamento e é o que vai em `csvColumns`/`csvRows`. Relatórios: `inv-status`, `inv-category`, `inv-unit`, `inv-location`, `inv-no-serial`, `inv-written-off`, `pat-total-value`, `pat-value-category`, `trf-status`, `trf-period`, `tkt-status`, `tkt-priority`, `tkt-category`, `tkt-mttr`, `leg-movement`, `leg-changes`, `leg-quantity`.

## Migrations relevantes

- V11: `users.created_at`.
- V12: remoção do papel `USER`.
- V13: tabela `documento_transferencia` (conteúdo PDF em `bytea`).
- V14: `transferencia.chamado_id` (substitui o antigo `chamado.transferencia_id`), papel `USER` reabilitado e usuários `user004` e `user005`.
- V15: tabelas `permissao_papel` (papel × módulo, ver `ModuloSistema`/`PermissaoService`), `parametro` (`EMPRESA_NOME`, `UPLOAD_TAMANHO_MAX_MB`, `UPLOAD_MAX_IMAGENS`, `EMPRESTIMO_PRAZO_DIAS`) e `chamado_favorito`; colunas `item.emprestimo_data` e `item.emprestimo_devolucao_prevista`.
- V16: `users.unidade_id` (unidade do usuário; obrigatória para `USER`).
- V17: `users.email` (único, sem diferenciar maiúsculas), `users.telefone` e `users.preferencias` (JSON em texto).
- Observação: o banco local tem uma V9 (`integracao_frontend`) aplicada que não existe no repositório. Por isso `spring.flyway.ignore-migration-patterns=*:missing`.
