# Plano de Ação Anual — Front-end (Angular 19)

Aplicação web em **Angular 19** (Standalone Components + Signals + FullCalendar) integrada à API RESTful Spring Boot (`plano-acao-backend`).

## Funcionalidades implementadas

- **Autenticação JWT:** Login, cadastro de conta, guarda de rotas e interceptor HTTP automático.
- **Dashboard Inicial:** Indicadores consolidados (`totalCadastrados`, `jaOcorreram`, `vaoAcontecer`, `pendentesPosRelatorio`), barra de progresso e listagem rápida dos eventos do período.
- **Filtro Global por Período:** Seleção dinâmica por **Ano** + **Anual / Semestre / Trimestre / Bimestre**.
- **Calendário Interativo (FullCalendar):** Visão Mensal, Semanal e Lista em `pt-BR`, carregamento sob demanda por intervalo visível, clique no dia para cadastrar evento e clique no evento para abrir o painel lateral.
- **Painel Lateral do Evento (Drawer):**
  - **Detalhes:** Visualização completa, edição e exclusão.
  - **Anexos (Pré e Pós-Evento):** Upload `multipart/form-data`, download via URL pré-assinada (MinIO/S3) e remoção.
  - **Histórico de Alterações:** Linha do tempo auditável mostrando quem mudou o quê (antes → depois).
- **Eventos & Relatórios:** Tabela filtrável por plano, período e status, com exportação em CSV e impressão/PDF pelo navegador.
- **Planos Anuais:** Listagem e criação dos ciclos anuais (`RASCUNHO`, `ATIVO`, `ENCERRADO`).
- **Central de Notificações:** Sino na barra superior com contador de não lidas, marcação individual e "marcar todas como lidas".

## Pré-requisitos

- Node.js 20+ e npm 10+
- Back-end (`plano-acao-backend`) e containers Docker (PostgreSQL + MinIO) em execução na porta `8080`.

## Como rodar

1. Suba o banco de dados e o MinIO na pasta do back-end:
   ```bash
   docker compose up -d
   ```

2. Inicie a API Spring Boot na pasta do back-end:
   ```bash
   mvn spring-boot:run
   ```

3. Instale as dependências e inicie o front-end Angular:
   ```bash
   npm install
   npm start
   ```

4. Acesse `http://localhost:4200`.

> A URL da API está configurada em `src/environments/environment.ts` (`http://localhost:8080/api/v1`), compatível com o CORS já liberado em `SecurityConfig.java` para `http://localhost:4200`.
