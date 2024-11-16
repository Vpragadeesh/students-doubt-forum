# Students Doubt Forum

A college-only, subject-wise doubt and peer-study forum. Students register
with their college email, ask questions tagged by subject (DSA, DBMS, OS,
CN, OOP, Lab), answer with Markdown and code, upvote helpful answers, and
the asker marks one accepted solution. Answering earns reputation
(upvote +5, accepted answer +15) shown on a contributor leaderboard.

## Tech stack

- **Backend:** Java 17, Spring Boot 3.3, Spring Web, Spring Data JPA,
  Spring Security (stateless JWT), Bean Validation, Lombok.
- **Frontend:** React + Vite + TypeScript, Tailwind CSS, React Router,
  Axios, `react-markdown` + `remark-gfm` + `rehype-highlight`.
- **Database:** embedded H2 file database by default (no server to install);
  a PostgreSQL profile is included for a local Postgres.

## Prerequisites

- Java 17 (`java -version`)
- Node.js 18+ and npm
- No Maven needed — use the included `./mvnw` wrapper (first run downloads
  Maven and dependencies, internet required once).

## Run locally

Backend (terminal 1):

```bash
cd backend
./mvnw spring-boot:run
# API on http://localhost:8080
```

Frontend (terminal 2):

```bash
cd frontend
npm install
npm run dev
# App on http://localhost:5173
```

The backend stores data in a local H2 file at `backend/data/doubtforum.mv.db`
(created automatically, git-ignored). Delete the `backend/data` folder to
reset all local data.

### Demo data

To seed demo users and sample DSA/DBMS/OS questions:

```bash
cd backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=demo
```

Demo accounts (seeded only under the `demo` profile, only when no users exist;
override the password with the `DEMO_USER_PASSWORD` env var):

| Email | Password | Notes |
| --- | --- | --- |
| `alice@college.edu` | `password123` | Top contributor in the seed data |
| `bob@college.edu` | `password123` | |
| `carol@college.edu` | `password123` | Asked the BST question in the seed data |

Use your own college domain for real registrations (see
`COLLEGE_EMAIL_DOMAIN` below) — the demo accounts use `college.edu`, so
keep that default when trying the demo profile.

## Configuration (environment variables)

All backend config comes from environment variables with local-dev defaults
in `backend/src/main/resources/application.yml`. Nothing secret is committed.

| Variable | Default | Purpose |
| --- | --- | --- |
| `JWT_SECRET` | labelled dev-only fallback | JWT signing secret (≥ 32 characters). **Set a real random value outside local development.** |
| `JWT_EXPIRATION_MS` | `86400000` | Token lifetime in milliseconds (24 h) |
| `COLLEGE_EMAIL_DOMAIN` | `college.edu` | Registration only accepts emails ending with `@<this domain>` |
| `CORS_ORIGIN` | `http://localhost:5173` | Allowed frontend origin |
| `DB_URL` | `jdbc:h2:file:./data/doubtforum` | JDBC URL (overridden by the `postgres` profile default) |
| `DB_USERNAME` / `DB_PASSWORD` | `sa` / empty (H2) | Database credentials |
| `DEMO_USER_PASSWORD` | `password123` | Demo-profile seed password (local only) |
| `VITE_API_BASE_URL` | `http://localhost:8080` | Frontend → backend base URL (frontend `.env`) |

### Using local PostgreSQL instead of H2

Start your local PostgreSQL, create a database (e.g. `doubtforum`), then:

```bash
cd backend
DB_URL='jdbc:postgresql://localhost:5432/doubtforum' \
DB_USERNAME='your_pg_user' \
DB_PASSWORD='your_pg_password' \
./mvnw spring-boot:run -Dspring-boot.run.profiles=postgres
```

Never commit real passwords; pass them only through your shell environment.

## Tests

```bash
cd backend && ./mvnw test     # JUnit/MockMvc: auth, questions, answers, reputation, leaderboard
cd frontend && npm run build  # TypeScript typecheck + production build
```

## API summary

Public reads; writes need `Authorization: Bearer <token>` from login.

| Method & path | Purpose |
| --- | --- |
| `POST /api/auth/register` / `POST /api/auth/login` | College-email registration / JWT login |
| `GET /api/questions?tag=dsa,dbms&q=bst&page=0` | Paginated feed filtered by tag(s) + keyword |
| `POST /api/questions` · `PUT`/`DELETE /api/questions/{id}` | Create / edit / delete own question |
| `GET /api/questions/{id}` | Question detail with nested answer tree |
| `POST /api/questions/{id}/answers` | Answer or reply (`parentAnswerId`, max depth 2) |
| `POST /api/answers/{id}/upvote` | Toggle upvote (±5 reputation) |
| `PATCH /api/questions/{qId}/accept/{aId}` | Mark accepted solution (±15 reputation) |
| `GET /api/leaderboard?limit=10` | Top contributors by reputation |
| `GET /api/tags` | Subject tags |

Errors return `{timestamp, status, error, message, fieldErrors}` with
400 validation / 401 auth / 403 forbidden / 404 not found / 409 duplicate.

## Project structure

```
backend/    Spring Boot API (controller / service / repository / entity / dto / security)
frontend/   React SPA (api / context / components / pages)
docs/       Design spec and implementation plan
```

See `docs/superpowers/specs/2026-12-09-students-doubt-forum-design.md` for
the full design (schema, reputation rules, API and UX decisions).
