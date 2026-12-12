# Oficina Fácil

SaaS mobile-first para oficinas mecânicas gerenciarem ordens de serviço, PDF, Pix e retornos no WhatsApp.

## Stack

- **Backend:** Java 21, Spring Boot 3.4, JWT, JPA, Flyway, PostgreSQL
- **Frontend:** Ionic 9 + Angular 22, Capacitor (câmera/compartilhamento), pdfMake
- **Infra:** Docker multi-stage, `docker-compose.yml`

## Subir localmente

### 1. Banco e API (Docker)

```bash
cd C:\Users\romar\IdeaProjects\oficina-facil
docker compose up -d postgres
```

API local sem Docker (PostgreSQL do `docker compose` na porta **55440**):

```bash
cd backend
mvn spring-boot:run
```

### 2. Frontend

```bash
cd frontend
npm start
```

Abra `http://localhost:8100` (API em `http://localhost:8095`; Postgres na porta `55440`).

### 3. Stack completa (Docker)

```bash
docker compose up --build
```

A API no Docker responde em `http://localhost:8080`. Para testar o app Ionic contra essa API, ajuste `frontend/src/environments/environment.ts` (`apiUrl`) para `http://localhost:8080`.

### Testes backend

```bash
cd backend
mvn test
```

## Produção

- API: `https://api-oficinafacil.roraapp.com.br`
- Ajuste `JWT_SECRET`, senhas do Postgres e `CORS_ORIGINS` no `docker-compose.yml` ou variáveis de ambiente.
- Build web: `cd frontend && npm run build` — artefatos em `frontend/www`.