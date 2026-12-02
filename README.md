# Sistema de Gestão de Plano de Ação Anual

Aplicação **Full-Stack** desenvolvida para planejamento, acompanhamento e governança de planos de ação anuais em equipe. O sistema substitui planilhas frágeis por uma plataforma web auditável com **calendário interativo**, **controle de anexos pré e pós-evento**, **ciclo de vida seguro de planos anuais**, **notificações automáticas de pendências**, **dashboard executivo** e **controle de acesso baseado em perfis (RBAC)**.

## Sobre o Projeto

Gerenciar planos de ação anuais em planilhas costuma gerar perda de histórico, links quebrados de relatórios, risco de sobrescrita de dados e dificuldade de acompanhamento por período.

Este projeto resolve esses problemas oferecendo:

- **Visão gerencial imediata** com indicadores em tempo real filtrados dinamicamente por **Ano, Semestre, Trimestre ou Bimestre** (calculados diretamente pelas datas, sem campos redundantes).
- **Governança e rastreabilidade** com histórico imutável de todas as alterações feitas em cada evento e no ciclo de vida dos planos (quem alterou, quando e valores *antes → depois*).
- **Ciclo de vida protegido para planos anuais**, com bloqueio automático em modo somente leitura ao encerrar um ano, exclusão permitida apenas para ciclos vazios e expurgo controlado exclusivo para `ADMIN` com limpeza completa no banco e no *Object Storage*.
- **Fluxo documental em duas etapas** (`PRE_EVENTO` e `POS_EVENTO`) integrado a *Object Storage* compatível com AWS S3.
- **Arquitetura pronta para produção**, com *hardening* de segurança, suíte de testes automatizados e separação de perfis (`dev` / `prod`).

## Principais Funcionalidades

- **Dashboard Executivo:** Cards com total de eventos cadastrados, já ocorridos, futuros e pendentes de relatório pós-evento, além de barra de progresso e listagem clicável por período.
- **Calendário Interativo (`FullCalendar`):** Visões mensal, semanal e agenda em português (`pt-BR`), carregamento sob demanda do intervalo visível, criação rápida ao clicar em um dia e painel lateral (*drawer*) de detalhes.
- **Gestão e Ciclo de Vida de Planos Anuais:**
  - Criação e listagem de ciclos anuais com contagem agregada de eventos (sem N+1).
  - **Encerramento em modo somente leitura:** ao mudar o status para `ENCERRADO`, o back-end e o front-end bloqueiam criação/edição/exclusão de eventos e upload/remoção de anexos daquele ano, preservando consulta, downloads e histórico para auditoria.
  - **Exclusão condicional:** ciclos só podem ser excluídos diretamente (`DELETE`) quando não possuem nenhum evento vinculado (`totalEventos == 0`), evitando perda acidental de dados.
  - **Expurgo seguro (`ADMIN`):** ciclos já encerrados podem ser expurgados mediante confirmação forte (digitação exata do ano), removendo notificações associadas, registrando auditoria de expurgo e limpando os arquivos físicos no MinIO/S3 após o *commit*.
- **Gestão de Anexos (Pré e Pós-Evento):** Upload de documentos diretamente para MinIO/AWS S3 com validação de assinatura binária (*magic bytes*) e download seguro via **URLs pré-assinadas** com expiração curta.
- **Histórico de Alterações (Auditoria):** Linha do tempo cronológica de criação, edição (campo a campo) e exclusão de eventos, mantida acessível mesmo após a remoção do evento.
- **Motor de Notificações Automáticas:** Job agendado (`@Scheduled`) que verifica diariamente eventos próximos sem relatório `PRE_EVENTO` e eventos encerrados sem relatório `POS_EVENTO`, com gatilho manual para administradores e proteção contra duplicidade.
- **Gestão de Usuários e RBAC:** Painel exclusivo para `ADMIN` com criação de contas, alteração de perfil (`ADMIN`, `GESTOR`, `MEMBRO`), ativação/desativação e redefinição de senha, com travas contra auto-bloqueio e remoção do último administrador.
- **Exportação de Relatórios:** Filtros combinados por plano, período e status com exportação em **CSV** (protegido contra *CSV Injection*) e impressão/PDF.

## Arquitetura e Stack Tecnológica

```mermaid
flowchart LR
    subgraph Client["Front-end (Angular 19)"]
        UI["Standalone Components + Signals<br/>FullCalendar | Guards | JWT Interceptor"]
    end

    subgraph API["Back-end (Java 21 + Spring Boot 3.4)"]
        SEC["Spring Security 6 + JWT<br/>RateLimitFilter | RBAC"]
        CTRL["REST Controllers (/api/v1)"]
        SVC["Services + Auditoria<br/>@Scheduled Notificações"]
        SEC --> CTRL --> SVC
    end

    subgraph Infra["Infraestrutura (Docker Compose)"]
        DB[("PostgreSQL 16<br/>Flyway Migrations")]
        S3[("MinIO / AWS S3<br/>Presigned URLs")]
    end

    UI <-->|"HTTPS / JSON + Bearer JWT"| SEC
    SVC <-->|"Spring Data JPA / EntityGraph"| DB
    SVC <-->|"AWS SDK S3 v2"| S3
```

### Tecnologias Utilizadas

| Camada | Tecnologias |
| ----- | ----- |
| **Back-end** | Java 21, Spring Boot 3.4, Spring Security 6, Spring Data JPA (`Specification` + `@EntityGraph`), Flyway, JJWT 0.12, AWS SDK S3 v2, SpringDoc OpenAPI (Swagger), Lombok |
| **Front-end** | Angular 19 (Standalone Components & Signals), TypeScript, SCSS, FullCalendar (`@fullcalendar/angular`), RxJS |
| **Banco & Storage** | PostgreSQL 16, MinIO (compatível com AWS S3 / Cloudflare R2) |
| **Qualidade & Infra** | JUnit 5, Mockito, Spring MockMvc, Docker & Docker Compose, Maven |

## Diferenciais de Segurança e Engenharia

O projeto passou por uma auditoria completa de segurança e *hardening* cobrindo os principais riscos da OWASP:

- **Controle de Acesso (RBAC + Ownership):** Auto-cadastro público restrito ao perfil `MEMBRO` (prevenindo escalação de privilégio); endpoints protegidos com `@PreAuthorize` e regras de propriedade nos serviços (`MEMBRO` edita apenas seus próprios eventos; expurgo de ciclos e gestão de usuários restritos a `ADMIN`).
- **Proteção contra Perda de Dados:** Ciclos encerrados entram em modo somente leitura tanto na API (`409 Conflict`) quanto na interface; exclusão direta só é aceita em ciclos vazios; expurgo definitivo exige status `ENCERRADO`, perfil `ADMIN` e confirmação explícita do ano.
- **JWT Seguro:** Validação de tamanho mínimo da chave secreta (≥ 32 bytes), checagem estrita de `issuer` e `audience`, e verificação de usuário ativo no banco a cada requisição.
- **Rate Limiting:** Filtro dedicado (`RateLimitFilter`) limitando tentativas em `/auth/login` e `/auth/register` com retorno `429 Too Many Requests` e cabeçalho `Retry-After`.
- **Upload Blindado:** Allowlist estrita de extensões, validação real de **magic bytes**, bloqueio de *path traversal*, `Content-Type` definido pelo servidor e sanitização contra *Header Injection (CRLF)* no `Content-Disposition` (RFC 5987).
- **Proteção contra CSV Injection (CWE-1236):** Neutralização de fórmulas (`=`, `+`, `-`, `@`) na exportação de planilhas.
- **Consistência Transacional e Performance:** Eliminação de consultas **N+1** com `@EntityGraph` e queries agregadas, índice `UNIQUE` no banco contra *race conditions* nas notificações e sincronização transacional (`TransactionSynchronizationManager`) entre PostgreSQL e S3/MinIO para evitar arquivos órfãos ou exclusões prematuras.
- **Perfis `dev` e `prod`:** Segredos removidos do `application.yml` base; em produção, variáveis de ambiente são obrigatórias e o Swagger UI é desabilitado automaticamente.

## Estrutura do Repositório

```text
.
├── docs/
│   └── images/                          # Capturas de tela para o README
├── plano-acao-backend/
│   ├── docker-compose.yml               # PostgreSQL 16 + MinIO
│   ├── pom.xml
│   └── src/
│       ├── main/
│       │   ├── java/com/planoacao/
│       │   │   ├── config/              # OpenAPI, S3, AdminBootstrap (dev)
│       │   │   ├── controller/          # Endpoints REST (/api/v1)
│       │   │   ├── domain/              # Entidades JPA e Enums
│       │   │   ├── dto/                 # Records imutáveis com Bean Validation
│       │   │   ├── exception/           # GlobalExceptionHandler padronizado
│       │   │   ├── repository/          # JPA Repositories + @EntityGraph
│       │   │   ├── scheduler/           # Job @Scheduled de notificações
│       │   │   ├── security/            # JWT, RateLimitFilter e SecurityConfig
│       │   │   ├── service/             # Regras de negócio, Auditoria e S3
│       │   │   └── specification/       # Filtros dinâmicos de período e calendário
│       │   └── resources/
│       │       ├── application.yml
│       │       ├── application-dev.yml
│       │       ├── application-prod.yml
│       │       └── db/migration/        # V1__init_schema.sql e V2__hardening...
│       └── test/java/com/planoacao/     # Suíte de testes unitários e MockMvc (32 testes)
│
└── plano-acao-frontend/
    ├── angular.json
    ├── package.json
    └── src/app/
        ├── core/                        # Auth, Guards, JWT Interceptor, Models e Services
        ├── shared/                      # Componente reativo de filtro por período
        ├── layout/                      # AppShell (sidebar responsiva + notificações)
        └── features/
            ├── auth/                    # Login e cadastro
            ├── dashboard/               # Indicadores e visão geral
            ├── calendario/              # FullCalendar interativo
            ├── eventos/                 # Lista, modal de cadastro e drawer (dados/anexos/histórico)
            ├── planos/                  # Gestão, encerramento, exclusão e expurgo de ciclos
            └── usuarios/                # Gestão de usuários (exclusivo ADMIN)
```

## Como Executar Localmente

### Pré-requisitos

- **Java 21+** e **Maven 3.9+**
- **Node.js 20+** e **npm**
- **Docker** e **Docker Compose**

### 1. Clone o repositório

```bash
git clone [https://github.com/adrianRaulDev/plano-acao-anual.git](https://github.com/adrianRaulDev/plano-acao-anual.git)
cd plano-acao-anual
```

### 2. Suba o banco de dados e o MinIO (Object Storage)

```bash
cd plano-acao-backend
docker compose up -d
```

### 3. Inicie o Back-end (Spring Boot)

```bash
mvn spring-boot:run
```

> O Flyway aplicará automaticamente as migrations `V1` e `V2`, o bucket `plano-acao-anexos` será criado automaticamente no MinIO no primeiro upload e o perfil `dev` criará o administrador padrão caso não exista nenhum.

### 4. Inicie o Front-end (Angular)

Em um novo terminal:

```bash
cd plano-acao-frontend
npm install
npm start
```

### 5. Acesse a aplicação

| Serviço | URL | Credenciais Padrão (`dev`) |
| ----- | ----- | ----- |
| **Aplicação Web (Angular)** | `http://localhost:4200` | `admin@planoacao.local` / `Admin@123456` |
| **Documentação API (Swagger)** | `http://localhost:8080/swagger-ui/index.html` | Use o token JWT no botão **Authorize** |
| **Console MinIO (S3 Local)** | `http://localhost:9001` | `minioadmin` / `minioadmin_password` |

## Testes Automatizados

O back-end conta com **32 testes automatizados** distribuídos em **7 classes** (JUnit 5, Mockito e Spring MockMvc), cobrindo RBAC, *Rate Limiting*, validação JWT, bloqueio de uploads maliciosos, ciclo de vida e expurgo de planos anuais, modo somente leitura, regras de usuários e cálculos de período — executáveis **sem necessidade de Docker**:

```bash
cd plano-acao-backend
mvn test
```

## Principais Endpoints da API (`/api/v1`)

| Módulo | Método | Endpoint | Acesso |
| ----- | ----- | ----- | ----- |
| **Auth** | `POST` | `/auth/login` · `/auth/register` | Público (com Rate Limit) |
| **Auth** | `GET` | `/auth/me` | Autenticado |
| **Dashboard** | `GET` | `/dashboard/resumo?ano=&tipoPeriodo=&numeroPeriodo=` | Autenticado |
| **Planos** | `GET` | `/planos` | Autenticado |
| **Planos** | `POST` / `PATCH` / `DELETE` | `/planos` · `/planos/{id}/status` · `/planos/{id}` (se vazio) | `ADMIN`, `GESTOR` |
| **Planos** | `POST` | `/planos/{id}/expurgar` (ciclo `ENCERRADO` + confirmação do ano) | `ADMIN` |
| **Eventos** | `GET` / `POST` / `PUT` / `DELETE` | `/eventos` · `/eventos/{id}` | Autenticado (RBAC + Ownership) |
| **Auditoria** | `GET` | `/eventos/{id}/historico` | Autenticado |
| **Anexos** | `GET` / `POST` / `DELETE` | `/eventos/{id}/anexos` · `/anexos/{id}/download` | Autenticado (RBAC + Ownership) |
| **Notificações** | `GET` / `PATCH` / `POST` | `/notificacoes` · `/notificacoes/verificar-pendencias` | Autenticado / `ADMIN` |
| **Usuários** | `GET` / `POST` / `PATCH` | `/usuarios` · `/usuarios/gerenciar` · `/usuarios/{id}/perfil` · `/status` · `/senha` | Autenticado / `ADMIN` |

## Configuração para Produção (`SPRING_PROFILES_ACTIVE=prod`)

Em ambiente produtivo, ative o profile `prod` e forneça obrigatoriamente as variáveis de ambiente abaixo:

| Variável | Descrição |
| ----- | ----- |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Conexão JDBC e credenciais do PostgreSQL |
| `JWT_SECRET` | Chave secreta forte com no mínimo 32 caracteres |
| `STORAGE_ENDPOINT`, `STORAGE_PUBLIC_ENDPOINT` | Endpoints interno e público do S3 / R2 / MinIO |
| `STORAGE_BUCKET`, `STORAGE_ACCESS_KEY`, `STORAGE_SECRET_KEY`, `STORAGE_REGION` | Credenciais e bucket do Object Storage |
| `CORS_ALLOWED_ORIGINS` | Domínio(s) permitido(s) do front-end (ex.: `https://planoacao.suaempresa.com`) |

## Capturas de Tela

| Dashboard Executivo | Calendário Interativo |
| :---: | :---: |
| ![Dashboard Executivo](docs/images/dashboard.png) | ![Calendário Interativo](docs/images/calendario.png) |

| Detalhes, Anexos e Histórico | Gestão de Usuários (ADMIN) |
| :---: | :---: |
| ![Detalhes, Anexos e Histórico](docs/images/evento-drawer.png) | ![Gestão de Usuários (ADMIN)](docs/images/usuarios-admin.png) |

## Autor

Desenvolvido por **[Adrian Raul](https://github.com/adrianRaulDev)**
