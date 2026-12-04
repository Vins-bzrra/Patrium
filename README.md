<h1 align="center">Patrium</h1>

<p align="center">
  <strong>Gestão de patrimônio, inventário, transferências e chamados em um só lugar.</strong>
</p>

<p align="center">
  <img alt="Java 21" src="https://img.shields.io/badge/java_21-%23ED8B00.svg?style=for-the-badge&logo=openjdk&logoColor=white">
  <img alt="Spring Boot 3" src="https://img.shields.io/badge/spring_boot_3-%236DB33F.svg?style=for-the-badge&logo=springboot&logoColor=white">
  <img alt="PostgreSQL" src="https://img.shields.io/badge/postgres-%23316192.svg?style=for-the-badge&logo=postgresql&logoColor=white">
  <img alt="Vue 3" src="https://img.shields.io/badge/vue_3-%2335495e.svg?style=for-the-badge&logo=vuedotjs&logoColor=%234FC08D">
  <img alt="TypeScript" src="https://img.shields.io/badge/typescript-%23007ACC.svg?style=for-the-badge&logo=typescript&logoColor=white">
  <img alt="Tailwind CSS" src="https://img.shields.io/badge/tailwind_4-%2338B2AC.svg?style=for-the-badge&logo=tailwind-css&logoColor=white">
</p>

---

## Sumário

- [O que é o Patrium](#-o-que-é-o-patrium)
- [Para quem é](#-para-quem-é)
- [Início rápido](#-início-rápido)
- [Primeiros passos no sistema](#-primeiros-passos-no-sistema)
- [Funcionalidades](#-funcionalidades)
  - [Dashboard](#dashboard)
  - [Inventário](#inventário)
  - [Transferências e termo de transferência](#transferências-e-termo-de-transferência)
  - [Chamados](#chamados)
  - [Organização](#organização)
  - [Relatórios e exportação](#relatórios-e-exportação)
  - [Auditoria](#auditoria)
  - [Administração](#administração)
  - [Busca global, notificações e favoritos](#busca-global-notificações-e-favoritos)
  - [Perfil do usuário](#perfil-do-usuário)
- [Perfis de acesso e permissões](#-perfis-de-acesso-e-permissões)
- [Navegação: um ecossistema, não um monte de CRUDs](#-navegação-um-ecossistema-não-um-monte-de-cruds)
- [Arquitetura](#-arquitetura)
- [Tecnologias](#-tecnologias)
- [Desenvolvimento local](#-desenvolvimento-local)
- [Estrutura do repositório](#-estrutura-do-repositório)
- [Documentação técnica](#-documentação-técnica)
- [Licença](#-licença)

---

## 📦 O que é o Patrium

O **Patrium** é um sistema web para controlar **todo o ciclo de vida dos bens patrimoniais** de uma organização: do cadastro do item, passando pela movimentação entre unidades e pelo atendimento de problemas, até a baixa definitiva.

Ele responde a perguntas do dia a dia de quem cuida de patrimônio:

- **Onde está** o notebook de patrimônio 102394? Com quem? Desde quando?
- **O que mudou** nesse item, quem mudou e quando?
- Quais equipamentos estão **emprestados** e quais estão com a **devolução atrasada**?
- Quanto vale o patrimônio de cada categoria ou unidade?
- Quais transferências estão **esperando aprovação, envio ou recebimento**?
- Quais chamados de suporte estão **abertos e críticos**?
- Quem fez cada alteração no sistema?

O Patrium é a evolução do projeto [HubStock](https://github.com/Vins-bzrra/HubStock): a API foi bastante ampliada e ganhou um frontend próprio. Agora backend e frontend ficam juntos neste repositório.

## 🎯 Para quem é

- **Equipes de patrimônio e almoxarifado** que precisam saber onde está cada bem e manter histórico confiável.
- **Equipes de TI / suporte interno** que atendem chamados sobre equipamentos e movimentam itens entre setores.
- **Empresas que alugam ou cedem equipamentos** a clientes. O modelo de unidades organizacionais suporta **locatários**, como uma prefeitura com suas secretarias e subsecretarias.
- **Gestores e auditores** que precisam de relatórios gerenciais e de rastreabilidade completa.

---

## 🚀 Início rápido

O jeito mais simples de usar o Patrium é com o **Docker**: um único comando sobe o banco de dados, a API e a interface, já configurados.

### 1. Instale o Docker

- **Windows ou macOS:** instale o [Docker Desktop](https://www.docker.com/products/docker-desktop/) e deixe-o aberto.
- **Linux:** instale o [Docker Engine](https://docs.docker.com/engine/install/) com o plugin Compose.

Para conferir se está tudo certo, rode `docker compose version` em um terminal.

### 2. Baixe o Patrium

```bash
git clone https://github.com/Vins-bzrra/Patrium.git
cd Patrium
```

Sem o Git, baixe o ZIP pelo botão **Code → Download ZIP** no GitHub, extraia e abra um terminal dentro da pasta.

### 3. Suba o sistema

```bash
docker compose up -d
```

Na primeira vez, as imagens são construídas, o que leva alguns minutos. Nas próximas, sobe em segundos.

### 4. Pegue a senha do administrador

A senha do usuário `admin` é **gerada aleatoriamente** (12 caracteres) quando o banco é criado e aparece **uma única vez** no log:

```bash
docker compose logs backend | grep -A4 "administrador criado"
```

> No Windows (PowerShell), use `docker compose logs backend | Select-String -Context 0,4 "administrador criado"`.

### 5. Acesse

Abra **http://localhost:8080**, entre com a matrícula `admin` e a senha do passo anterior. Depois, troque a senha em **Perfil**.

### Acessar de outros computadores e celulares

O Patrium não fica restrito ao computador onde foi instalado. Qualquer dispositivo **conectado à mesma rede**, como outros computadores do escritório ou celulares no mesmo Wi-Fi, pode usar o sistema pelo navegador, sem instalar nada.

Para isso, troque `localhost` pelo **endereço IP** da máquina onde o Patrium está rodando:

1. Descubra o IP dessa máquina:
   - **Windows:** rode `ipconfig` e procure "Endereço IPv4" (algo como `192.168.0.13`).
   - **Linux:** rode `hostname -I`.
   - **macOS:** rode `ipconfig getifaddr en0`.
2. Nos outros dispositivos, abra `http://SEU-IP:8080`, por exemplo, `http://192.168.0.13:8080`.

Se a página não abrir em outro aparelho, o mais provável é o **firewall** da máquina estar bloqueando a porta 8080. Libere essa porta nas configurações do firewall. O Windows costuma perguntar isso na primeira vez que o Docker recebe uma conexão.

> **Dica:** o IP da máquina pode mudar quando ela reinicia ou reconecta à rede. Para que o endereço seja sempre o mesmo, configure um IP fixo para ela no roteador (às vezes chamado de "reserva de DHCP").

### Uso em rede interna, não na internet

Do jeito que vem configurado, o Patrium é feito para rodar em **rede interna**: dentro de uma empresa, de um escritório ou de uma rede privada (inclusive VPNs, como o Tailscale).

O motivo é que ele se comunica por **HTTP**, sem criptografia. Dentro de uma rede confiável isso não é um problema. Mas, se o sistema for exposto diretamente na internet, os dados trafegam abertos pelo caminho, **incluindo senhas e o cookie de sessão**, e qualquer pessoa entre o usuário e o servidor poderia lê-los.

Se precisar acessar o Patrium pela internet, **não abra a porta 8080 no roteador**. Em vez disso:

1. Coloque na frente um proxy reverso com **HTTPS**, que cuida do certificado e da criptografia. Algumas opções: [Caddy](https://caddyserver.com/) (gera o certificado sozinho), [Traefik](https://traefik.io/) ou [Cloudflare Tunnel](https://developers.cloudflare.com/cloudflare-one/connections/connect-networks/) (não exige abrir portas).
2. Configure o proxy para repassar as requisições para `http://localhost:8080`.
3. No `.env`, defina `COOKIE_SECURE=true` e rode `docker compose up -d` de novo. Assim o navegador só envia o cookie de sessão por conexões HTTPS.

Uma alternativa mais simples para acesso remoto é usar uma **VPN** como o [Tailscale](https://tailscale.com/): os dispositivos autorizados entram na rede privada e acessam o Patrium como se estivessem no escritório, sem nada exposto na internet.

### Comandos do dia a dia

| Para... | Rode |
|---|---|
| Parar o sistema (os dados ficam guardados) | `docker compose down` |
| Ligar de novo | `docker compose up -d` |
| Atualizar para a versão mais nova | `git pull` e depois `docker compose up -d --build` |
| Ver os logs | `docker compose logs -f` |
| **Apagar tudo**, incluindo os dados | `docker compose down -v` |

Depois de um `down -v`, a próxima subida cria um banco vazio e um novo administrador, com uma nova senha.

### Configurações opcionais

Para personalizar, copie `.env.example` para `.env` na raiz e edite os valores **antes da primeira subida**. Nenhum é obrigatório.

| Variável | Padrão | Para que serve |
|---|---|---|
| `PATRIUM_PORT` | `8080` | porta em que o sistema fica acessível |
| `ADMIN_PASSWORD` | vazio (aleatória) | senha fixa para o `admin`, em vez da gerada |
| `DB_PASSWORD` | `patrium` | senha do banco. O PostgreSQL não fica exposto fora do Docker |
| `JWT_SECRET` | vazio (gerado) | segredo que assina os logins. Se vazio, é gerado e guardado no volume `backend-data` |
| `COOKIE_SECURE` | `false` | use `true` só se o sistema for servido por HTTPS (veja [Uso em rede interna](#uso-em-rede-interna-não-na-internet)) |
| `TZ` | `America/Sao_Paulo` | fuso horário das datas |

`ADMIN_PASSWORD` e `DB_PASSWORD` só têm efeito na criação do banco. Depois disso, a senha do admin é trocada pela tela de Perfil.

### Problemas comuns

- **A porta 8080 já está em uso:** defina outra em `PATRIUM_PORT` no `.env` (por exemplo, `PATRIUM_PORT=9090`) e rode `docker compose up -d` de novo.
- **Perdi a senha do admin:** outro administrador pode redefini-la em Administração → Usuários. Se não houver outro, a única saída é recriar o banco com `docker compose down -v`, o que **apaga todos os dados**. Por isso, cadastre um segundo administrador logo no início.
- **O sistema não abre logo depois do `up`:** a API leva alguns segundos para iniciar. Acompanhe com `docker compose ps` até todos os serviços aparecerem como `healthy`.

---

## 🧭 Primeiros passos no sistema

O sistema começa vazio. Uma ordem que funciona bem:

1. **Administração → Parâmetros:** defina o nome da empresa, que aparece nos termos de transferência.
2. **Organização:** cadastre as **unidades** (setores, filiais, depósitos ou clientes) e as **localizações** físicas de cada uma (salas, andares).
3. **Organização → Categorias:** crie as categorias dos bens, como Informática → Notebooks.
4. **Administração → Usuários:** cadastre a equipe (`OPERATOR`), outro administrador (`ADMIN`) e, se for o caso, os clientes externos (`USER`).
5. **Inventário:** cadastre os itens, um a um ou em lote.

A partir daí, os itens podem ser transferidos, emprestados e ligados a chamados.

---

## 🔨 Funcionalidades

### Dashboard

Tela inicial com um resumo operacional calculado em tempo real:

- **Inventário**: total de itens, em uso, disponíveis, em manutenção e baixados.
- **Transferências pendentes**, divididas por etapa: aguardando aprovação, envio e recebimento.
- **Chamados**: abertos, críticos (prioridade alta ou crítica) e aguardando retorno.

### Inventário

O inventário é o centro do sistema. Cada **item** guarda:

| Grupo | Informações |
|---|---|
| Identificação | número de patrimônio, número de série, marca, modelo, categoria e descrição |
| Dados patrimoniais | data de aquisição, fornecedor e valor de aquisição |
| Localização | unidade responsável e localização física |
| Estado | **status** (`REGISTRADO`, `ATIVO`, `MANUTENCAO`, `TRANSFERIDO`, `PERDIDO`, `BAIXADO`) e **condição** (`NOVO`, `BOM`, `REGULAR`, `DANIFICADO`, `CRITICA`) |
| Posse | responsável atual, data do empréstimo e devolução prevista |

O que dá para fazer:

- **Cadastro individual** ou **em lote** (até 500 itens de uma vez). O lote é transacional: se uma linha tiver erro, nada é gravado, e o sistema indica a linha e o patrimônio com problema.
- **Listagem paginada** com filtros por marca, categoria, status, unidade, localização, modelo, patrimônio e número de série. Os filtros mostram só valores que existem no banco.
- **Edição com histórico automático**: cada campo alterado gera um registro com o valor anterior e o novo. Troca de unidade ou localização e entrada ou saída de manutenção também viram **movimentações** no histórico do item.
- **Atribuição, empréstimo e devolução**: registra com quem o item está. Empréstimos têm prazo de devolução configurável, e o sistema sinaliza os **empréstimos vencidos**.
- **Baixa patrimonial** (lógica, sem apagar dados) com motivo (`DESCARTADO`, `VENDIDO`, `DOADO`, `PERDIDO`, `FURTADO`, `DANIFICADO`, `OBSOLETO`, `DEVOLVIDO`, `OUTRO`) e observação.
- **Página de detalhe do item** com histórico de movimentações, alterações, transferências, chamados e eventos de auditoria relacionados.

### Transferências e termo de transferência

Movimentação formal de um ou mais itens para outra unidade e/ou localização, com fluxo de aprovação:

```
SOLICITADA ──► APROVADA ──► EM_TRÂNSITO ──► RECEBIDA
    │              │              │
    ▼              └──────┬───────┘
 RECUSADA                 ▼
                      CANCELADA
```

- **Solicitação** com itens, destino, motivo e observação. A transferência pode ser aberta **a partir de um chamado**, ficando vinculada a ele.
- **Aprovação ou recusa** (com motivo), **envio**, **recebimento** e **cancelamento** (com motivo). Cada etapa exige a permissão correspondente.
- **Termo de transferência em PDF**: gerado automaticamente no envio, com o selo eletrônico da empresa.
- **Assinatura digital na tela**: quem recebe assina em um campo de desenho, e o PDF é refeito com assinatura, nome, matrícula e data.
- **Termo físico digitalizado**: também é possível enviar o termo assinado em papel, como 1 PDF ou até 20 fotos JPG. As fotos são convertidas em um único PDF.
- **Recebimento só com termo válido**: a transferência só pode ser recebida com um termo apto, ou seja, assinado digitalmente ou enviado já assinado. Ao receber, os itens são movidos automaticamente.
- Se a transferência veio de um chamado, o **termo assinado é anexado ao chamado** e aparece na linha do tempo dele.

### Chamados

Central de atendimento para problemas e solicitações sobre itens e unidades.

- **Abertura** com título, descrição, **prioridade** (`BAIXA`, `MEDIA`, `ALTA`, `CRITICA`), categoria, item (opcional) e unidade.
- **Fluxo de atendimento**: atribuir responsável → iniciar → aguardar → resolver → fechar, com opção de **reabrir** ou **cancelar**. Transições inválidas são bloqueadas.
- **Linha do tempo** com comentários e mudanças de status em ordem cronológica.
- **Transferências originadas do chamado**: por exemplo, para trocar um equipamento com defeito, com o termo assinado anexado ao chamado.
- **Favoritos** para acompanhar chamados importantes.
- **Clientes externos** podem abrir e acompanhar os próprios chamados. Eles só veem chamados que eles mesmos abriram e só podem vincular itens da própria unidade (ou de unidades abaixo dela).

### Organização

Modela a estrutura da organização, base para inventário, transferências e permissões:

- **Unidades organizacionais em árvore**, com unidades e subunidades em qualquer profundidade. Tipos: `DEPARTAMENTO_INTERNO`, `FILIAL`, `LOCATARIO`, `DEPOSITO`, `OUTRO`. O modelo serve tanto para a estrutura interna da empresa quanto para clientes que recebem equipamentos.
- **Localizações físicas** (salas, depósitos, andares), vinculadas a uma unidade.
- **Categorias de item** hierárquicas (categoria e subcategoria).
- Tudo pode ser **inativado e reativado** sem perder histórico. O sistema impede inativar uma unidade com subunidades ativas ou itens vinculados, e uma localização com itens ativos.
- Cada unidade, localização e categoria tem uma **página própria** com itens, transferências e chamados relacionados, já somando os de subunidades e subcategorias.

### Relatórios e exportação

17 relatórios prontos, com filtros e prévia na tela:

| Área | Relatórios |
|---|---|
| **Inventário** | itens por status, por categoria, por unidade e por localização; itens sem número de série; itens baixados |
| **Patrimonial** | valor total do patrimônio; valor por categoria |
| **Transferências** | por status; por período |
| **Chamados** | por status, por prioridade e por categoria; **tempo médio de atendimento** |
| **Histórico** | movimentações, alterações e quantidades |

- Filtros por unidade, categoria, status, período, responsável e outros, conforme o relatório.
- **Exportação em XLSX (Excel) e PDF**, com até 50 000 linhas.
- Datas no formato `dd/MM/yyyy` e valores em moeda brasileira.

### Auditoria

Trilha de auditoria de todas as operações relevantes no sistema:

- Registra **quem** fez, **quando**, **o quê** (ação), **em qual entidade** e os valores **anterior e novo**.
- Abrange itens, transferências, chamados, unidades, localizações, categorias e usuários.
- Consulta paginada com filtros por período, tipo de entidade, ação e autor.
- Mostra o **histórico completo de uma entidade específica**, por exemplo, tudo o que aconteceu com um item.

### Administração

Área exclusiva de administradores:

- **Usuários**: cadastro, edição, definição de perfil e unidade, redefinição de senha, **inativação com motivo** e reativação, com histórico de inativações.
- **Permissões por módulo**: matriz *perfil × módulo* editável na tela. Os módulos são Inventário, Organização, Transferências, Chamados, Relatórios e Auditoria.
- **Parâmetros do sistema**:
  - nome da empresa (aparece no selo do termo de transferência);
  - tamanho máximo de upload (1 a 50 MB);
  - quantidade máxima de imagens por termo (1 a 50);
  - prazo padrão de empréstimo (1 a 365 dias).

### Busca global, notificações e favoritos

- **Busca global** no topo da tela: encontra itens, transferências e chamados digitando parte do nome ou um número.
- **Notificações** calculadas para cada usuário, como transferências aguardando ação ou chamados atribuídos.
- **Favoritos** para acesso rápido aos chamados acompanhados.

### Perfil do usuário

Cada usuário edita os próprios dados (nome, e-mail, telefone), troca a senha e tem preferências de interface salvas, como o **tema claro/escuro**.

---

## 🔐 Perfis de acesso e permissões

O Patrium tem três perfis:

| Perfil | Quem é | O que faz por padrão |
|---|---|---|
| **ADMIN** | Administrador do sistema | Tudo, incluindo gestão de usuários, permissões, parâmetros e chamados encerrados |
| **OPERATOR** | Equipe interna (patrimônio, TI, suporte) | Inventário, organização, transferências, atendimento de chamados, relatórios e auditoria |
| **USER** | Cliente externo / solicitante | Abrir e acompanhar **os próprios** chamados, comentar e baixar o termo de transferências ligadas aos seus chamados |

- As permissões de **OPERATOR** e **USER** podem ser **ajustadas por módulo** em Administração → Permissões.
- Todo usuário `USER` fica vinculado a uma **unidade** e só enxerga dados dessa unidade e das unidades abaixo dela.
- A sessão expira após cerca de 10 minutos sem uso e é renovada automaticamente enquanto o usuário está ativo.

---

## 🧭 Navegação: um ecossistema, não um monte de CRUDs

O Patrium segue um princípio de UX: **toda entidade relacionada é navegável**. Ao abrir um item, você chega com um clique à unidade, à localização, às transferências, aos chamados e aos eventos de auditoria dele, e vice-versa.

> O menu organiza o sistema. As relações entre entidades organizam a experiência do usuário.

A ideia é que o usuário nunca precise se perguntar "em qual módulo eu entro para achar isso?". Detalhes em [frontend/docs/NAVIGATION_PRINCIPLES.md](frontend/docs/NAVIGATION_PRINCIPLES.md).

A interface também é **responsiva**, com navegação inferior no celular e menu lateral no desktop, e tem **tema claro e escuro**.

---

## 🏗️ Arquitetura

```
                    ┌──────────────── docker compose ──────────────────────────────────────────────────────┐
┌─────────────┐     │  ┌────────────────────┐   /api/*   ┌─────────────────────┐   JPA    ┌────────────┐   │
│  Navegador  │ ──► │  │ frontend (nginx)   │ ─────────► │ backend (Spring)    │ ───────► │ PostgreSQL │   │
│             │ ◄── │  │ SPA Vue · :80      │ ◄───────── │ :8082               │          │ (Flyway)   │   │
└─────────────┘     │  └────────────────────┘            └─────────────────────┘          └────────────┘   │
  porta 8080        │                                     PDF (OpenHTMLtoPDF + Thymeleaf)                  │
                    │                                     XLSX (Apache POI)                                │
                    └──────────────────────────────────────────────────────────────────────────────────────┘
```

- **Uma só origem**: o nginx entrega a SPA e repassa `/api/*` ao backend. Só a porta do nginx é publicada; a API e o banco ficam na rede interna do Docker.
- **Autenticação**: o login devolve um JWT em cookie `httpOnly` (`SameSite=Lax`), que o JavaScript não consegue ler. O token é renovado automaticamente perto de expirar, e o logout grava a revogação no banco, então vale mesmo após reiniciar o servidor.
- **Backend**: camadas `controller → service → repository → entity`. As permissões são verificadas por perfil e por módulo, e as respostas usam DTOs planos com nomes já resolvidos.
- **Banco**: o schema é versionado com **Flyway** e criado automaticamente na primeira subida. Nenhum dado de exemplo é instalado; para testes com volume, há um [script de dados em massa](#dados-de-teste-em-massa-opcional).
- **Frontend**: SPA com rotas carregadas sob demanda, uma camada de API tipada (`src/api/`), estado em módulos reativos próprios (`src/store/`) e um design system interno (componentes `P*`).

---

## 🧰 Tecnologias

**Backend**
- Java 21 · Spring Boot 3.4 (Web, Data JPA, Security, Thymeleaf)
- PostgreSQL · Flyway
- JWT (`com.auth0:java-jwt`)
- OpenHTMLtoPDF (geração de PDF) · Apache POI (Excel)
- Lombok · Maven

**Frontend**
- Vue 3 (`<script setup>`) · Vue Router 4
- TypeScript · Vite
- Tailwind CSS 4
- ESLint

**Infraestrutura**
- Docker Compose · imagens Alpine (`eclipse-temurin:21-jre-alpine`, `nginx:alpine`, `postgres:16-alpine`)

---

## 💻 Desenvolvimento local

Para trabalhar no código, rode cada parte separadamente, sem Docker.

### Pré-requisitos

- **Java 21** (o projeto inclui o Maven Wrapper, então não é preciso instalar o Maven)
- **Node.js 20+** e npm
- **PostgreSQL** com um banco chamado `patrium`

### 1. Banco de dados

```bash
createdb patrium
```

As tabelas são criadas automaticamente pelo **Flyway** na primeira execução do backend.

### 2. Backend

As credenciais e segredos **não ficam no código**. Elas vêm de variáveis de ambiente ou de um arquivo `backend/.env`, que é ignorado pelo git. Crie o seu a partir do modelo:

```bash
cd backend
cp .env.example .env
```

Depois preencha o `.env`:

| Variável | Para que serve |
|---|---|
| `DB_URL` | URL JDBC do PostgreSQL (padrão: `jdbc:postgresql://localhost:5432/patrium`) |
| `DB_USERNAME` / `DB_PASSWORD` | usuário e senha do banco |
| `ADMIN_REGISTRATION` / `ADMIN_PASSWORD` | matrícula e senha do **administrador criado na primeira inicialização** (só se ainda não existir). Sem senha, uma aleatória é gerada e mostrada no log |
| `JWT_SECRET` | segredo para assinar os tokens de login; gere um com `openssl rand -hex 64` |
| `COOKIE_SECURE` | `true` só se a aplicação for servida por HTTPS (padrão `false`) |
| `CORS_ALLOWED_ORIGINS` | origens extras liberadas, separadas por vírgula. Deixe vazio se frontend e API respondem no mesmo endereço |

```bash
./mvnw spring-boot:run
```

A API sobe com o nome `patrium-api` em `http://localhost:8082/api`.

### Dados de teste em massa (opcional)

Para testar com volume real, o script [`backend/scripts/seed-dados-teste.sql`](backend/scripts/seed-dados-teste.sql) popula o banco com cerca de 750 mil registros coerentes entre si:

| O que | Quantidade aproximada |
|---|---|
| Unidades organizacionais (sede, 12 filiais, depósitos, 8 prefeituras e 4 clientes, com subunidades) | 320 |
| Localizações | 1.000 |
| Categorias (12 grupos e 50 subcategorias) | 60 |
| Usuários (admins, operadores e clientes externos) | 400 |
| Itens (com baixas, manutenção, empréstimos e empréstimos vencidos) | 60.000 |
| Transferências, em todos os status, com termos em PDF | 10.000 |
| Chamados, em todos os status, com linha do tempo e comentários | 21.000 |
| Histórico de movimentações e de alterações | 220.000 |
| Eventos de auditoria | 270.000 |

Suba o backend uma vez antes, para o Flyway criar as tabelas, e depois rode:

```bash
psql -h localhost -U SEU_USUARIO -d patrium -f backend/scripts/seed-dados-teste.sql
```

- Leva alguns minutos e roda em uma única transação: se algo falhar, nada é gravado.
- Não pode ser rodado duas vezes no mesmo banco. Para repetir, recrie o banco.
- Todos os usuários criados usam a senha `123456`. Matrículas: `adm002`–`adm005` (ADMIN), `op003`–`op080` (OPERATOR) e `user006`–`user320` (USER, clientes externos).
- **Nunca rode esse script em produção.**

### 3. Frontend

```bash
cd frontend
npm install
npm run dev
```

Abra **http://localhost:5173**. O frontend chama `/api` no próprio endereço, e o Vite repassa essas chamadas para o backend em `localhost:8082` (veja `vite.config.ts`). Assim, frontend e API ficam na mesma origem, como no Docker, e não é preciso configurar CORS.

| Script | O que faz |
|---|---|
| `npm run dev` | servidor de desenvolvimento com hot reload |
| `npm run build` | verificação de tipos e build de produção em `dist/` |
| `npm run preview` | serve o build de produção localmente |
| `npm run lint` | roda o ESLint |

---

## 🗂️ Estrutura do repositório

```
Patrium/
├── backend/                      API REST (Spring Boot)
│   ├── src/main/java/com/vins/patrium/
│   │   ├── controller/           endpoints REST
│   │   ├── service/              regras de negócio
│   │   ├── repository/           acesso a dados (Spring Data JPA)
│   │   ├── entity/               entidades e enums do domínio
│   │   ├── dto/                  objetos de entrada e saída
│   │   ├── security/             JWT, filtros e permissões
│   │   ├── infraestrutura/pdf/   geração de PDF
│   │   └── config/               inicialização (usuário admin)
│   ├── src/main/resources/
│   │   ├── db/migration/         migrações Flyway
│   │   └── templates/            modelos HTML dos PDFs (termo, relatórios)
│   ├── scripts/                  seed de dados de teste em massa
│   ├── docs/                     documentação da API
│   ├── Dockerfile
│   └── docker-entrypoint.sh      gera o segredo JWT na primeira subida
│
├── frontend/                     SPA (Vue 3)
│   ├── src/
│   │   ├── pages/                telas (Dashboard, Inventário, Transferências...)
│   │   ├── components/           componentes por domínio + design system (ui/)
│   │   ├── api/                  cliente HTTP tipado, um arquivo por recurso
│   │   ├── store/                estado da aplicação (auth, permissões, tema...)
│   │   ├── router/               rotas e menu
│   │   └── composables/ utils/   utilitários reutilizáveis
│   ├── docs/                     princípios de navegação
│   ├── Dockerfile
│   └── nginx.conf                serve a SPA e repassa /api ao backend
│
├── docker-compose.yml            sobe banco, API e frontend com um comando
└── .env.example                  configurações opcionais do Docker
```

---

## 📚 Documentação técnica

| Documento | Conteúdo |
|---|---|
| [backend/docs/API_BACKEND_ATUAL.md](backend/docs/API_BACKEND_ATUAL.md) | referência completa dos endpoints, permissões e formatos |
| [frontend/docs/NAVIGATION_PRINCIPLES.md](frontend/docs/NAVIGATION_PRINCIPLES.md) | princípios de navegação e UX |

---

## 📄 Licença

Distribuído sob a licença **Apache License 2.0**. Veja [LICENSE](LICENSE).
