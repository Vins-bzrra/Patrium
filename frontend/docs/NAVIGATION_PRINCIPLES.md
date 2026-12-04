# Princípio Central de Navegação do Patrium

> Documento de referência de arquitetura de UX. Deve ser consultado antes de qualquer implementação de tela ou fluxo de navegação no Patrium.

## Conceito fundamental

O Patrium **não** é uma coleção de módulos independentes. É um **ecossistema de entidades relacionadas**.

O usuário deve conseguir navegar naturalmente entre entidades relacionadas sem precisar retornar constantemente ao menu principal.

A entidade central do sistema é o **Item/Ativo**, mas isso não significa que o usuário sempre precisa começar por ela.

### Pontos de entrada possíveis

- Dashboard
- Item
- Transferência
- Chamado
- Unidade
- Localização
- Relatório
- Auditoria

Independentemente do ponto de entrada, a interface deve permitir navegar para entidades relacionadas.

## Relacionamentos contextuais

**Item →**
- Histórico de movimentações
- Alterações
- Transferências relacionadas
- Chamados relacionados
- Unidade responsável
- Localização atual
- Auditoria
- Categoria
- Dados patrimoniais

**Transferência →**
- Itens envolvidos
- Origem
- Destino
- Unidade responsável
- Solicitante
- Histórico
- Auditoria

**Chamado →**
- Item relacionado
- Unidade relacionada
- Solicitante
- Responsável
- Histórico
- Auditoria

**Unidade →**
- Subunidades
- Localizações
- Itens
- Transferências
- Chamados
- Histórico
- Auditoria

**Localização →**
- Unidade relacionada
- Itens presentes
- Histórico de movimentação
- Transferências relacionadas
- Auditoria

**Categoria →**
- Subcategorias
- Itens pertencentes
- Quantidades
- Relatórios relacionados

## Navegação contextual

Sempre que uma entidade relacionada aparecer na interface, ela deve ser potencialmente navegável (clicável, levando aos detalhes daquela entidade ou a uma lista filtrada).

Exemplo — tela de um Item:

| Campo exibido | Ação ao clicar |
|---|---|
| Unidade responsável: STI | Abre detalhes da Unidade |
| Localização: Depósito Central | Abre detalhes da Localização |
| Chamados: 3 chamados | Lista chamados relacionados |
| Transferências: 5 transferências | Lista transferências relacionadas |
| Histórico: Ver histórico | Abre histórico contextual do Item |
| Auditoria: 12 eventos | Abre eventos relacionados à entidade |

## Não criar ilhas

Telas não devem terminar abruptamente.

- ❌ Ruim: `Item → visualiza informações → fim.`
- ✅ Desejado: `Item → Unidade → Localização → Transferências → Chamados → Histórico → Auditoria`

O usuário deve conseguir explorar o contexto sem perder sua posição.

## Breadcrumbs e contexto

Usar breadcrumbs **quando ajudarem a representar hierarquia**, não automaticamente em toda tela.

Exemplos válidos:
- `Inventário / Equipamentos / Dell Latitude 5420 / Patrimônio 102394`
- `Organização / STI / Infraestrutura`

Objetivo: preservar contexto, não adicionar elementos decorativos.

## Drawers e navegação secundária

Entidades relacionadas podem abrir em:

- Drawer lateral
- Painel contextual
- Modal de detalhes
- Página completa

**Regra de escolha:**
- Informação simples → contexto rápido (drawer/modal/painel)
- Informação complexa → página própria

Não transformar toda navegação em modal.

## Relação entre módulos

Os módulos continuam existindo para organização e descoberta:

- Inventário
- Transferências
- Chamados
- Organização
- Relatórios
- Administração
- Auditoria

Porém, não devem funcionar como compartimentos isolados.

> O menu organiza o sistema. As relações entre entidades organizam a experiência do usuário.

## Regra de ouro

O usuário nunca deve precisar lembrar: **"Em qual módulo eu preciso entrar para encontrar essa informação?"**

Exemplos:
- Vendo um Item e quer saber se há chamado aberto → resposta contextualizada no próprio Item.
- Vendo uma Transferência e quer saber quais equipamentos estão envolvidos → disponível diretamente.
- Vendo um Chamado e quer saber qual equipamento apresentou o problema → relação navegável.

O Patrium deve funcionar como uma **rede de informações operacionais**, não como um conjunto de CRUDs independentes.
