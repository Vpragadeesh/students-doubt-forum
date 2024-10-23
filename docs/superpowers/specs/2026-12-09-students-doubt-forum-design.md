# Students Doubt Forum — Design

Date: 2026-12-09
Status: Draft — awaiting human approval
Repo: `students-doubt-forum` (monorepo: `backend/`, `frontend/`)

## Intent and why

A college-only, subject-wise doubt and peer-study forum where students post
questions tagged by subject, answer with Markdown/code, upvote helpful
answers, and mark an accepted solution. Reputation and a leaderboard make
helpful contributors visible.

Success looks like: a fresh clone runs locally with two commands, a student
can register with a college email, ask a DSA question, get a peer answer with
a code block, upvote it, have the asker accept it, and see the answerer's
reputation and leaderboard rank move. It should be straightforward to demo
and credible on a resume as a clean 3-tier app.

## Goals

- Stateless Spring Boot 3 REST API (Java 17) + React/Vite SPA + relational DB.
- College-email registration/login with JWT; unauthenticated users can read.
- Questions with many-to-many subject tags, keyword + tag filtering, pagination.
- Markdown answers, one level of nested replies (thread depth ≤ 2), upvote
  toggle, accept-solution, reputation, leaderboard.
- Atomic reputation: votes, `upvoteCount`, and reputation never drift apart.
- Consistent JSON error payload from a global exception handler.
- URL-synced tag filters, Write/Preview Markdown editor, code highlighting
  with copy button, loading/empty/error states with toasts.

## Non-goals

- Real SMTP email verification, password reset, OAuth/SSO.
- Admin/moderator tooling, reporting, file/image uploads.
- Real-time updates (WebSocket/polling), notifications, DMs.
- Production deployment, CI/CD pipeline, containerisation as the default path.
- MySQL support. Comments beyond depth-2 replies.

## Anti-goals (failure even if it “works”)

- Double-counted reputation, duplicate votes, self-upvotes, or accepting
  your own / a nested answer as the solution.
- Hard-coded secrets, real passwords, or a committed production JWT secret.
- A demo that only runs with Docker or a hand-started DB server.
- Tag rows deleted when a question is edited/deleted, or unbounded thread depth.

## Constraints and environment (verified 2026-12-09)

- Java 17.0.21, Node 26 / npm 12 available. No `mvn`/`gradle` on PATH → the
  backend ships a Maven wrapper (`mvnw`) from Spring Initializr; first run
  downloads Maven + dependencies (network required once).
- Docker client exists but the daemon is **not running**. PostgreSQL 18 and
  MySQL/MariaDB clients exist but **no DB server is running**
  (`pg_isready`: no response; services inactive). Therefore the default
  database must not require a server process.
- No secrets in the repo. Config comes from environment variables with
  clearly-labelled local-dev defaults (see Configuration).

## Approaches considered

### A — Full spec, Postgres via Docker (not chosen)
Postgres in Docker Compose for dev, H2 for tests, same frontend/backend.
Most production-like, but unusable here until Docker is running and adds
setup friction for a demo.

### B — Local-first demo DB (chosen by user, 2026-12-09)
Same code as A, but the **default runtime DB is an embedded H2 file database**
stored locally (`./data/doubtforum`), so `mvnw spring-boot:run` + `npm run dev`
just works and data persists across restarts. Tests use in-memory H2.
A `postgres` Spring profile (env-driven URL/credentials, PostgreSQL dialect)
is provided for when a local Postgres server is started; it is not required
to run or demo the app. This is the “local available database” reading that
matches the verified environment: if the user meant *start the local
Postgres server instead*, that changes only the default profile and needs
their DB user/database created locally — no credentials are guessed here.

### C — Strict backend-first roadmap (not chosen)
Finish all backend + tests, then all frontend. Lower API risk, but nothing
demoable until late. B still builds a vertical slice first (below).

**Chosen: B**, with B's DB change only — stack, API, and UX otherwise follow
the user's spec verbatim. Build order within B: one end-to-end slice
(auth → ask → answer → upvote/accept → leaderboard) verified running, then
the remaining pages/polish from the spec.

## Stack

- Backend: Java 17, Spring Boot 3.x, Spring Web, Spring Data JPA,
  Spring Security (stateless JWT), Bean Validation, Lombok, H2 (default) +
  PostgreSQL driver (profile), Maven wrapper.
- Frontend: React + Vite + **TypeScript** (builder's call from approach A:
  safer DTO contracts, small cost), Tailwind CSS, React Router,
  Axios with JWT interceptor, `react-markdown` + `remark-gfm` +
  `rehype-highlight` for code (lighter than `react-syntax-highlighter`;
  spec allowed either).

## Data model

| Table | Key columns | Relationship / constraint |
| --- | --- | --- |
| `users` | `id`, `name`, `email`, `password_hash`, `reputation` | Unique `email`; college domain enforced in service/validation |
| `tags` | `id`, `name`, `slug` | Unique `slug` (e.g. `dsa`, `dbms`, `os-lab`) |
| `questions` | `id`, `title`, `body_md`, `author_id`, `created_at`, `updated_at` | `@ManyToOne` User; `@ManyToMany` Tag |
| `question_tags` | `question_id`, `tag_id` | Composite PK, owned by `Question` via `@JoinTable` |
| `answers` | `id`, `body_md`, `question_id`, `author_id`, `parent_answer_id`, `upvote_count`, `is_accepted`, `created_at` | Top-level (`parent_answer_id IS NULL`) or depth-2 reply; self-referencing `@ManyToOne parentAnswer` |
| `answer_votes` | `id`, `answer_id`, `user_id`, `created_at` | `UNIQUE(answer_id, user_id)` |

JPA decisions (from spec, binding):

- `Question.tags`: `@ManyToMany(fetch = LAZY)`, `Set<Tag>`, no
  `CascadeType.REMOVE` to Tag (deleting a question never deletes tags).
- Accepted state lives on the `Answer.isAccepted` flag (exactly zero or one
  accepted top-level answer per question); no separate
  `accepted_answer_id` column, to keep the switch-acceptance transaction
  in one place.
- Depth rule enforced in the service: a reply's parent must be top-level,
  so threads are at most 2 levels deep.
- New tags on question create/edit are slugified (lowercase, spaces→`-`),
  de-duplicated, and capped (builder: 5 per question).

Seed data: default subject tags (`DSA`, `DBMS`, `OS`, `CN`, `OOP`, `Lab`)
via a `CommandLineRunner` when the tags table is empty. Demo users/questions
are seeded **only** under a `demo` profile (or local profile guarded by an
env flag), with BCrypt-hashed passwords from a documented local-dev default
that must be overridden outside local use; never seeded in the `postgres`
profile by default.

## Backend design

Layered packages: `controller`, `service`, `repository`, `entity`, `dto`,
`exception`, `security`, `config`. Controllers are thin; rules live in
`@Transactional` services.

### API

| Method & path | Purpose | Auth / rule |
| --- | --- | --- |
| `POST /api/auth/register` | Register; validate college email domain | Public |
| `POST /api/auth/login` | Login, issue JWT | Public |
| `GET /api/questions?tag=dsa,dbms&q=bst&page=0&size=10` | Paginated feed, filter by tag(s) + keyword | Public |
| `POST /api/questions` | Create question with existing/new tags | Authenticated |
| `GET /api/questions/{id}` | Question + nested answer tree | Public |
| `PUT /api/questions/{id}` | Edit own question (title/body/tags) | Author only |
| `DELETE /api/questions/{id}` | Delete own question | Author only |
| `POST /api/questions/{id}/answers` | Top-level answer or reply (`parentAnswerId`) | Authenticated |
| `POST /api/answers/{id}/upvote` | Toggle upvote; adjust reputation | Authenticated, non-author |
| `PATCH /api/questions/{qId}/accept/{aId}` | Mark accepted solution | Question author; answer must be top-level |
| `GET /api/leaderboard?limit=10` | Top users by `reputation DESC` | Public |
| `GET /api/tags` | All subject tags | Public |

Question list filter semantics: multiple `tag` values (comma-separated) mean
“has **any** of these tags” (OR), matched on slug; `q` is a case-insensitive
substring match on title/body. Page response is Spring's `Page<T>` shape
(`content`, `totalElements`, `number`, `size`, …) — the frontend must not
assume a bare array.

DTOs (no entities leak to the API): `AuthRequest/Response`,
`QuestionRequest/Response` (with `author{id,name,reputation}`, `tags[]`,
`answerCount`, `acceptedAnswerId` derived from the flagged answer),
`AnswerRequest/Response` (with nested `replies[]`, `upvotedByMe` when
authenticated, `isAccepted`, `author{…}`), `LeaderboardEntry`
(rank, name, reputation, accepted-answer count).

### Reputation rules (all `@Transactional`)

- Upvote toggle: reject self-upvote (403). If no vote row: insert vote,
  `answers.upvote_count + 1`, author reputation `+5`. If vote exists:
  delete vote, `upvote_count − 1`, reputation `−5`. Reputation and counts
  updated with `@Modifying` atomic SQL
  (`UPDATE users SET reputation = reputation + :delta WHERE id = :id`,
  likewise for `upvote_count`) so concurrent voters don't lose updates;
  the `UNIQUE(answer_id, user_id)` constraint is the final guard against
  duplicate votes under races.
- Accept: only the question author; answer must belong to the question and
  be top-level. If a different answer was accepted, clear its flag and
  `−15` to its author; set the new flag and `+15`. Re-accepting the same
  answer is a no-op (no double award).
- Deleting an answer/question does **not** retroactively claw back
  reputation (builder's call; keeps transactions simple and demo-stable).

### Auth & security

- Stateless JWT filter; `BCryptPasswordEncoder`; passwords never stored or
  returned in plaintext.
- College domain: `COLLEGE_EMAIL_DOMAIN` env, default `college.edu`
  (user did not supply a real domain; override before real use).
- CORS: `http://localhost:5173` only.
- Public reads; writes require a valid token; ownership checks in services.

### Errors

`@RestControllerAdvice` `GlobalExceptionHandler` returns
`{timestamp, status, error, message, fieldErrors}`:

- `ResourceNotFoundException` → 404
- `ForbiddenActionException` (self-upvote, non-author accept/edit) → 403
- `DuplicateResourceException` / `DataIntegrityViolationException` → 409
- `MethodArgumentNotValidException` → 400 with per-field messages
- Bad/expired JWT and bad credentials → 401 (never leak which field failed
  on login)

### Configuration

`application.yml` uses env placeholders throughout, e.g.
`${JWT_SECRET}`, `${COLLEGE_EMAIL_DOMAIN:college.edu}`,
`${DB_URL:jdbc:h2:file:./data/doubtforum}`, `${DB_USERNAME:sa}` /
`${DB_PASSWORD:}` for H2, `${CORS_ORIGIN:http://localhost:5173}`.
`JWT_SECRET` has a clearly-labelled local-dev fallback value so the demo
runs with zero env setup; the design requires overriding it for any
non-local use (documented in the README the builder writes).
Profiles: `local` (default, H2 file), `postgres`, `demo` (seeding),
`test` (in-memory H2). Note: H2 file path `./data/` is git-ignored.

## Frontend design

Structure: `api/`, `components/common/`, `components/forum/`, `pages/`,
`context/` (auth context + JWT storage, Axios interceptor attaches the
token and clears it on 401).

Pages/routes:

- `/` — Question feed: search box, `<TagFilterBar/>` chips (`DSA`, `DBMS`,
  `OS`, `CN`, `OOP`, `Lab`, …) synced to `useSearchParams`
  (`?tags=dsa,dbms&q=…`), “Clear” chip, pagination, question cards
  (title, tags, author, answer count, accepted badge), leaderboard sidebar
  widget, loading skeletons and empty states.
- `/questions/:id` — Detail: Markdown body, `<AnswerCard/>` list with
  Accepted badge, optimistic upvote toggle, “Mark as Accepted” shown only
  when `currentUser.id === question.author.id`, collapsible depth-2 reply
  threads, reply form.
- `/leaderboard` — Rank, name, accepted-answer count, reputation.
- `/login`, `/register` — Forms using `<FormField/>` to render server
  `fieldErrors` inline.

Components as spec'd: `<Modal/>` (Escape, backdrop click, focus trap),
`<FormField/>`, `<AskQuestionModal/>` (create + edit; title, Markdown body,
tag multi-select allowing new tags), `<MarkdownRenderer/>`
(`react-markdown` + `remark-gfm` + syntax highlighting + copy-code button),
Write/Preview tab toggle in editors, toast notifications for API errors.
Optimistic upvote rolls back on API error.

## Build order (within the chosen approach)

1. Skeleton: monorepo, Maven-wrapper backend boots on H2 file DB, Vite
   frontend boots, CORS wired, README run instructions. Verify both start.
2. Vertical slice: entities/repositories, seed tags, register/login/JWT,
   create/list/get question, create answer, upvote, accept, leaderboard —
   backend tests for the reputation rules; minimal UI exercising them.
3. Full UI: feed filters + URL sync, detail page threads, modals, Markdown
   preview/highlighting, leaderboard page, toasts/skeletons/empty states.
4. Demo polish: `demo` profile seed (realistic DSA/DBMS questions with code
   and peer answers), README (setup, env vars, demo accounts, profiles).

## Verification

- Backend: JUnit/MockMvc tests covering — college-domain rejection,
  duplicate-email 409, self-upvote 403, upvote on/off adjusts counts and
  reputation by exactly ±5, accept-switch moves ±15 with no double award,
  non-author accept 403, nested-reply depth rejection, tag OR-filter +
  keyword + pagination. `./mvnw test` must pass.
- Frontend: `npm run build` (typecheck + Vite build) must pass.
- Manual smoke: `curl` register → login → ask → answer → upvote → accept →
  leaderboard reflects the changes; same flow in the browser.

## What's left to the builder

- Exact Spring Boot 3.x patch version and dependency versions.
- DTO field names beyond those specified, component styling details,
  toast/icon library choices.
- Exact demo-seed content and local-dev demo credentials.
- Whether Tailwind v4 or v3 (whichever the scaffold produces cleanly).

## Open questions for the human

- Real college email domain to replace the `college.edu` default (does not
  block building; one env var).
- Confirm: local H2 file default (B as interpreted above) vs. starting the
  local Postgres server as the default — affects only the default profile.
