# Plano de Ação Anual — Back-end (Java 21 + Spring Boot 3)

API RESTful blindada para gestão de planos de ação anuais com RBAC, filtros dinâmicos por período, auditoria imutável, upload validado por assinatura binária (S3/MinIO), rate limiting, headers de segurança HTTP e suíte de testes JUnit 5 + MockMvc.

## Pré-requisitos

- Java 21+
- Maven 3.9+
- Docker e Docker Compose

## Como subir em desenvolvimento (`profile=dev`, padrão)

1. Inicie o PostgreSQL e o MinIO:
   ```bash
   docker compose up -d
   ```

2. Execute a aplicação:
   ```bash
   mvn spring-boot:run
   ```

3. **Usuário ADMIN inicial (apenas em `dev`):** criado automaticamente no primeiro boot caso não exista nenhum administrador:
   - **E-mail:** `admin@planoacao.local`
   - **Senha:** `Admin@123456`
   - Contas criadas pela tela pública de auto-cadastro entram sempre como `MEMBRO`.

4. **Swagger UI (habilitado apenas em `dev`):** `http://localhost:8080/swagger-ui/index.html`

## Como rodar os testes automatizados

Não exige Docker (usa MockMvc + Mockito):
```bash
mvn test
```

## Produção (`SPRING_PROFILES_ACTIVE=prod`)

Em `prod`, o Swagger é desabilitado, o bootstrap do admin fica desligado e as variáveis abaixo são obrigatórias:
- `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`
- `JWT_SECRET` (mínimo 32 caracteres aleatórios)
- `CORS_ALLOWED_ORIGINS` (ex.: `https://seu-dominio.com`)
- `STORAGE_ENDPOINT`, `STORAGE_PUBLIC_ENDPOINT`, `STORAGE_BUCKET`, `STORAGE_ACCESS_KEY`, `STORAGE_SECRET_KEY`
