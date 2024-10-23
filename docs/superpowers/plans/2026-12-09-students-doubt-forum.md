# Students Doubt Forum Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build the approved college-only subject-wise doubt & peer-study forum: Spring Boot JWT REST API with atomic reputation on a locally-available DB, plus a React/Vite SPA with Markdown Q&A, tag filtering, and a leaderboard.

**Architecture:** Monorepo with `backend/` (layered Spring Boot 3 / Java 17 API, stateless JWT, JPA) and `frontend/` (React + Vite + TypeScript SPA). Default DB is a local H2 file database so the app runs with no server to start; a `postgres` profile (env-driven) targets local PostgreSQL when available. Reputation rules (upvote ±5, accept ±15) live in `@Transactional` services with atomic SQL updates behind a unique vote constraint.

**Tech Stack:** Java 17, Spring Boot 3.3.x, Spring Web, Spring Data JPA, Spring Security + JJWT 0.12.x, Bean Validation, Lombok, H2, PostgreSQL driver; React + Vite + TypeScript, Tailwind CSS v4 (`@tailwindcss/vite`), React Router, Axios, `react-markdown`, `remark-gfm`, `rehype-highlight`.

**Spec:** `docs/superpowers/specs/2026-12-09-students-doubt-forum-design.md`

## Global Constraints

- Java 17; Spring Boot 3.3.x; Maven wrapper (`mvnw`) — no system Maven/Gradle assumed on PATH.
- Default runtime DB: H2 file `jdbc:h2:file:./data/doubtforum` (git-ignored `./data/`); tests use in-memory H2; `postgres` profile uses only `${DB_URL}`, `${DB_USERNAME}`, `${DB_PASSWORD}` env vars.
- No secrets committed: `${JWT_SECRET}` (labelled local-dev fallback only), `${COLLEGE_EMAIL_DOMAIN:college.edu}`, `${CORS_ORIGIN:http://localhost:5173}`, `${VITE_API_BASE_URL:http://localhost:8080}`.
- College-email registration only; BCrypt passwords; stateless JWT (24 h expiry); public reads, authenticated writes, author-only edit/delete/accept.
- Reputation: upvote toggle ±5, accept-switch ±15, re-accept same answer = no-op, self-upvote = 403, no clawback on delete. `UNIQUE(answer_id, user_id)` on `answer_votes`; atomic `@Modifying` updates for reputation and `upvote_count`.
- Threads max depth 2 (a reply's parent must be top-level); accepted answer must be top-level on the same question, exactly zero or one per question via `Answer.isAccepted`.
- Tags: OR filter semantics on slug (`?tags=dsa,dbms` matches either), max 5 tags/question, new tags slugified + de-duplicated, deleting a question never deletes tags. Question list returns Spring `Page<T>` JSON.
- Errors: `{timestamp, status, error, message, fieldErrors}` — 404 not-found, 403 forbidden action, 409 duplicate/data-integrity, 400 validation, 401 auth (login failures must not reveal which field failed).
- Seed subject tags `DSA, DBMS, OS, CN, OOP, Lab` when tags table is empty; demo users/questions only under the `demo` profile.
- Verification gates: `./mvnw test` passes and `npm run build` passes before the final handoff smoke test.

## Review Focus

- Anonymous or expired-JWT write attempt (create/upvote/accept) → expect 401 and no state change, while reads still succeed without a token. Pinned in Task 3 (security) and Task 6 (accept/upvote orders).
- Duplicate submissions under race/retry (same user voting twice, double-register) → exactly one vote/row and count increments once; loser gets 409 or constraint failure, never a 500 with drifted counts. Pinned in Task 2 (constraint) and Task 6 (toggle bookkeeping).
- Hostile or malformed Markdown (raw `<script>`, unclosed fences, huge bodies) → rendered inert (no `rehype-raw` anywhere), escaped as text, and oversized/blank bodies rejected 400 with `fieldErrors`. Pinned in Task 4/5 DTO validation and Task 9 (`MarkdownRenderer` must not enable raw HTML).
- Cross-question / wrong-depth references (reply to an answer of another question, reply to a reply, accepting a nested or foreign answer) → 400 with no reputation movement. Pinned in Task 5 (reply rules) and Task 6 (accept rules).
- Empty/edge filter state (unknown tag slug, no keyword hits, page beyond last) → empty feed with `totalElements: 0`, not an error or a 500. Pinned in Task 4.

## File Structure

Backend (`backend/src/main/java/com/doubtforum/`):

- `DoubtForumApplication.java` — entry point.
- `config/SecurityConfig.java`, `config/CorsConfig.java` (fold into SecurityConfig if cleaner), `config/DataSeeder.java`, `config/DemoDataSeeder.java`.
- `security/JwtService.java`, `security/JwtAuthFilter.java`, `security/AppUserDetailsService.java` (or principal built directly from user id in the filter — one approach, kept consistent).
- `entity/User.java`, `entity/Tag.java`, `entity/Question.java`, `entity/Answer.java`, `entity/AnswerVote.java`.
- `repository/UserRepository.java`, `TagRepository.java`, `QuestionRepository.java`, `AnswerRepository.java`, `AnswerVoteRepository.java`.
- `dto/` — `AuthRequest`, `RegisterRequest`, `AuthResponse`, `UserResponse`, `TagResponse`, `QuestionRequest`, `QuestionResponse`, `AnswerRequest`, `AnswerResponse`, `LeaderboardEntryResponse`, `PageResponse` mapping is Spring's built-in `Page`.
- `service/AuthService.java`, `TagService.java`, `QuestionService.java`, `AnswerService.java` (create answers, tree assembly, accept), `VoteService.java`, `LeaderboardService.java`.
- `controller/AuthController.java`, `QuestionController.java`, `AnswerController.java`, `TagController.java`, `LeaderboardController.java`.
- `exception/ResourceNotFoundException.java`, `ForbiddenActionException.java`, `DuplicateResourceException.java`, `GlobalExceptionHandler.java`.
- Resources: `src/main/resources/application.yml`, `application-postgres.yml`, `application-test.yml` (or test properties), `src/test/java/com/doubtforum/...` mirroring services/controllers.

Frontend (`frontend/src/`):

- `api/types.ts` (DTO mirrors + `Page<T>`), `api/client.ts` (Axios instance + JWT interceptor), `api/auth.ts`, `api/questions.ts`, `api/answers.ts`, `api/leaderboard.ts`, `api/tags.ts`.
- `context/AuthContext.tsx`, `context/ToastContext.tsx`.
- `components/common/Modal.tsx`, `components/common/FormField.tsx`, `components/common/Toast.tsx`.
- `components/forum/MarkdownRenderer.tsx`, `components/forum/MarkdownEditor.tsx`, `components/forum/TagFilterBar.tsx`, `components/forum/QuestionCard.tsx`, `components/forum/AnswerCard.tsx`, `components/forum/AskQuestionModal.tsx`, `components/forum/LeaderboardWidget.tsx`.
- `pages/FeedPage.tsx`, `pages/QuestionDetailPage.tsx`, `pages/LeaderboardPage.tsx`, `pages/LoginPage.tsx`, `pages/RegisterPage.tsx`, `App.tsx` (routes), `main.tsx`.
- `index.css` (Tailwind v4 `@import "tailwindcss";` + small custom styles).

---

### Task 1: Scaffold monorepo — backend boots on H2 file DB, frontend builds

**Files:**
- Create: `backend/` (Spring Initializr project), `frontend/` (Vite react-ts), `.gitignore`, `backend/src/main/resources/application.yml`

**Interfaces:**
- Produces: `backend` runnable via `./mvnw spring-boot:run`; `frontend` runnable via `npm run dev` on `http://localhost:5173`; root package `com.doubtforum`, app class `DoubtForumApplication`.

- [ ] **Step 1: Generate backend via Initializr (network needed once)**

```bash
curl -s "https://start.spring.io/starter.zip" \
  -d type=maven-project -d language=java -d packaging=jar \
  -d javaVersion=17 -d bootVersion=3.3.5 \
  -d groupId=com.doubtforum -d artifactId=doubt-forum -d name=doubt-forum \
  -d dependencies=web,data-jpa,security,validation,lombok,h2,postgresql \
  -o /tmp/doubt-forum.zip
mkdir -p backend && unzip -qo /tmp/doubt-forum.zip -d backend
```
Add JJWT 0.12.x (`jjwt-api`, `jjwt-impl`, `jjwt-jackson`) to `backend/pom.xml` (Task 3 uses them).

- [ ] **Step 2: Configure `application.yml`** — H2 file datasource `jdbc:h2:file:./data/doubtforum;DB_CLOSE_ON_EXIT=FALSE`, `jpa.hibernate.ddl-auto: update` (default profile), `server.port: 8080`, env placeholders for `JWT_SECRET`, `COLLEGE_EMAIL_DOMAIN`, `CORS_ORIGIN` per Global Constraints. Add root `.gitignore`: `data/`, `backend/target/`, `frontend/node_modules/`, `frontend/dist/`, `.env*`.

- [ ] **Step 3: Scaffold frontend**

```bash
npm create vite@latest frontend -- --template react-ts
cd frontend && npm install react-router-dom axios react-markdown remark-gfm rehype-highlight
npm install -D tailwindcss @tailwindcss/vite
```
Wire Tailwind v4 in `vite.config.ts` (`tailwindcss()` plugin) and `src/index.css` (`@import "tailwindcss";`). Add `homepage`-agnostic default Vite config otherwise.

- [ ] **Step 4: Verify both boot**

Run: `cd backend && ./mvnw -q test` → existing `contextLoads` passes.
Run: `cd frontend && npm run build` → succeeds.
Run: `cd backend && ./mvnw spring-boot:run` in background; expect log `Started DoubtForumApplication`; Ctrl-C after confirming.

- [ ] **Step 5: Commit**

```bash
git add backend frontend .gitignore
git commit -m "chore: scaffold Spring Boot backend and React Vite frontend"
```

### Task 2: Entities, repositories, seed subject tags

**Files:**
- Create: `entity/User.java`, `entity/Tag.java`, `entity/Question.java`, `entity/Answer.java`, `entity/AnswerVote.java`, `repository/*.java` (5), `config/DataSeeder.java`
- Test: `src/test/java/com/doubtforum/repository/ConstraintTest.java`

**Interfaces:**
- Produces: `User{id,name,email,passwordHash,reputation=0}`; `Tag{id,name,slug}` unique slug; `Question{id,title,bodyMd,author,tags:Set<Tag>,createdAt,updatedAt}` owning `@ManyToMany` via `@JoinTable(name="question_tags")`, LAZY, no cascade REMOVE; `Answer{id,bodyMd,question,author,parentAnswer,upvoteCount=0,isAccepted=false,createdAt}`; `AnswerVote{id,answer,user,createdAt}` with `UNIQUE(answer_id,user_id)`.
- Repository methods used later: `UserRepository.findByEmail(String)`, `TagRepository.findBySlug(String)`, `findBySlugIn(Collection<String>)`, `AnswerRepository.findByQuestionIdAndParentAnswerIsNullOrderByCreatedAtAsc(Long)`, `findByParentAnswerIdOrderByCreatedAtAsc(Long)`, `AnswerVoteRepository.findByAnswerIdAndUserId(Long,Long)`, `existsByAnswerIdAndUserId(Long,Long)`.
- `DataSeeder` (`CommandLineRunner`): if `tagRepository.count()==0`, insert `DSA/dsa, DBMS/dbms, OS/os, CN/cn, OOP/oop, Lab/lab`.

- [ ] **Step 1: Write failing constraint test** — `@DataJpaTest` (in-memory H2): saving two `AnswerVote`s with same `(answer,user)` throws `DataIntegrityViolationException`; duplicate user email and duplicate tag slug likewise.

- [ ] **Step 2: Run** `./mvnw -Dtest=ConstraintTest test` → FAIL (entities missing).

- [ ] **Step 3: Implement** entities/repositories/seeder exactly as Interfaces above (`GenerationType.IDENTITY`, `@PrePersist/@PreUpdate` or Auditing for timestamps, getters/setters via Lombok).

- [ ] **Step 4: Run** `./mvnw -Dtest=ConstraintTest test` → PASS. Check `question_tags` join table is created (boot once against the file DB and inspect log/`./data`).

- [ ] **Step 5: Commit** `feat: add JPA entities, repositories, and seed subject tags`.

### Task 3: JWT auth, security config, global exception handling

**Files:**
- Create: `security/JwtService.java`, `security/JwtAuthFilter.java`, `config/SecurityConfig.java`, `service/AuthService.java`, `controller/AuthController.java`, `dto/RegisterRequest.java`, `dto/LoginRequest.java`, `dto/AuthResponse.java`, `dto/UserResponse.java`, `exception/*.java` (4), `exception/GlobalExceptionHandler.java`
- Test: `src/test/java/com/doubtforum/controller/AuthControllerTest.java`

**Interfaces:**
- Produces: `POST /api/auth/register {name,email,password}` → `201 AuthResponse{token,user{id,name,email,reputation}}`; `POST /api/auth/login {email,password}` → `200 AuthResponse`. JWT: subject=user id, 24 h expiry, secret from `JWT_SECRET` env.
- `JwtService.generateToken(User)`, `extractUserId(String)`, `isTokenValid(String, Long userId)`; filter sets `SecurityContext` authentication with principal = user id (controllers obtain current user id via a `CurrentUser` helper/`@AuthenticationPrincipal` — pick one, use everywhere).
- Security rules: permit `POST /api/auth/**`, `GET /api/questions/**`, `GET /api/tags`, `GET /api/leaderboard`; everything else authenticated; 401 JSON (same error shape) on auth failure, CORS from `CORS_ORIGIN`.
- `GlobalExceptionHandler` (`@RestControllerAdvice`) → `{timestamp,status,error,message,fieldErrors}` mapping 404/403/409/400 per Global Constraints; `DataIntegrityViolationException` → 409.

- [ ] **Step 1: Write failing tests** (MockMvc, test props: `COLLEGE_EMAIL_DOMAIN=test.edu`, fixed test `JWT_SECRET`): register with `x@gmail.com` → 400 + `fieldErrors.email`; register `x@test.edu` → 201 + token; duplicate email → 409; login wrong password → 401 without field detail; `POST /api/questions` without token → 401; `GET /api/questions` without token → not 401 (404 until Task 4 is acceptable).

- [ ] **Step 2: Run** `./mvnw -Dtest=AuthControllerTest test` → FAIL.

- [ ] **Step 3: Implement** service (domain check: email endsWith `@`+domain, case-insensitive; BCrypt hash; duplicate check), JWT service/filter, security config, advice. Validation on DTOs: `@NotBlank` name, `@Email` email, `@Size(min=8)` password.

- [ ] **Step 4: Run** tests → PASS.

- [ ] **Step 5: Commit** `feat: add JWT auth, security config, and global exception handling`.

### Task 4: Questions — create/edit/delete, tag-filtered paginated feed

**Files:**
- Create: `dto/QuestionRequest.java`, `dto/QuestionResponse.java`, `dto/TagResponse.java`, `service/TagService.java`, `service/QuestionService.java`, `controller/QuestionController.java`, `controller/TagController.java`; modify `repository/QuestionRepository.java`
- Test: `src/test/java/com/doubtforum/controller/QuestionControllerTest.java`

**Interfaces:**
- Produces: `POST /api/questions` (auth) → 201 `QuestionResponse{id,title,bodyMd,author{id,name,reputation},tags[{id,name,slug}],answerCount,acceptedAnswerId,createdAt,updatedAt}`; `PUT/DELETE /api/questions/{id}` author-only; `GET /api/questions/{id}` → same shape (answers added in Task 5); `GET /api/questions?tag=dsa,dbms&q=bst&page=0&size=10` → Spring `Page<QuestionResponse>` sorted `createdAt DESC`, tag filter OR on slug, `q` case-insensitive substring on title/body, unknown slug → empty page; `GET /api/tags` → `TagResponse[]` sorted by name.
- `TagService.getOrCreateByNames(List<String>)`: trim, slugify (lowercase, whitespace→`-`, strip non `[a-z0-9-]`), de-dupe by slug, create missing; `QuestionRequest.tags` `@Size(max=5)`, title `@NotBlank @Size(max=200)`, body `@NotBlank`.
- `QuestionService.listQuestions(List<String> tagSlugs, String q, Pageable)`, `createQuestion(Long authorId, QuestionRequest)`, `updateQuestion(Long id, Long authorId, QuestionRequest)`, `deleteQuestion(Long id, Long authorId)`, `getQuestion(Long id)`.

- [ ] **Step 1: Write failing tests:** create question with new tag `os-lab` → tag row created with slug `os-lab`, response contains it; 6 tags → 400 `fieldErrors.tags`; blank title → 400; other user edits/deletes → 403; missing id → 404; seed 3 questions (tags dsa/dbms, one with “BST”), assert `?tag=dsa,dbms` returns all matching (OR), `?q=bst` returns 1, `?tag=unknown` returns empty page with `totalElements:0`; deleting a question leaves its tag in `tags` table.

- [ ] **Step 2: Run** `./mvnw -Dtest=QuestionControllerTest test` → FAIL.

- [ ] **Step 3: Implement** JPQL filtering query in `QuestionRepository` (`select distinct q ... left join q.tags t where (:tags empty or t.slug in :tags) and (:q = '' or lower(q.title) like ... or lower(q.bodyMd) like ...)`), services, controllers. `answerCount`/`acceptedAnswerId` computed from answers (0/null until Task 5 creates answers).

- [ ] **Step 4: Run** tests → PASS.

- [ ] **Step 5: Commit** `feat: add question CRUD, tags, and filtered paginated feed`.

### Task 5: Answers — create top-level/nested, detail tree

**Files:**
- Create: `dto/AnswerRequest.java`, `dto/AnswerResponse.java`, `service/AnswerService.java` (create + tree; accept added in Task 6), `controller/AnswerController.java`; modify `dto/QuestionResponse.java`, `service/QuestionService.java`
- Test: `src/test/java/com/doubtforum/controller/AnswerControllerTest.java`

**Interfaces:**
- Produces: `POST /api/questions/{questionId}/answers` (auth) `{bodyMd, parentAnswerId?}` → 201 `AnswerResponse{id,bodyMd,author{id,name,reputation},questionId,parentAnswerId,upvoteCount,isAccepted,upvotedByMe,replies:[],createdAt}`; `GET /api/questions/{id}` now includes `answers: AnswerResponse[]` (top-level, `createdAt` ASC, each with nested `replies` ASC) plus correct `answerCount` (all answers incl. replies) and `acceptedAnswerId`.
- `AnswerService.createAnswer(Long questionId, Long authorId, AnswerRequest)`, `AnswerService.getAnswerTree(Long questionId, Long currentUserIdOrNull)` (`upvotedByMe=false` when anonymous).
- Rules: parent must exist (404), belong to same question (400), and be top-level (400 — depth ≤ 2 enforced here).

- [ ] **Step 1: Write failing tests:** answer a question → 201, appears in detail tree; reply with `parentAnswerId` of top-level → nested under it; reply to a reply → 400; parent from another question → 400; unknown parent → 404; blank body → 400; anonymous create → 401; detail for anonymous shows `upvotedByMe:false`.

- [ ] **Step 2: Run** `./mvnw -Dtest=AnswerControllerTest test` → FAIL.

- [ ] **Step 3: Implement** service + tree assembly (fetch top-level + replies, group by parent id, map DTOs), wire into `GET /api/questions/{id}`.

- [ ] **Step 4: Run** tests → PASS.

- [ ] **Step 5: Commit** `feat: add answers with depth-2 nested replies and detail tree`.

### Task 6: Upvote toggle and accept-solution with atomic reputation

**Files:**
- Create: `service/VoteService.java`; modify `service/AnswerService.java` (add accept), `controller/AnswerController.java` (`POST /api/answers/{id}/upvote`, `PATCH /api/questions/{qId}/accept/{aId}`), `repository/UserRepository.java`, `repository/AnswerRepository.java` (atomic updates)
- Test: `src/test/java/com/doubtforum/service/ReputationTest.java`

**Interfaces:**
- Produces: `POST /api/answers/{id}/upvote` → updated `AnswerResponse`; `PATCH /api/questions/{qId}/accept/{aId}` → updated `AnswerResponse`. Atomic repo methods: `UserRepository.adjustReputation(Long id, int delta)`, `AnswerRepository.adjustUpvoteCount(Long id, int delta)` via `@Modifying UPDATE ... SET x = x + :delta`.
- `VoteService.toggleUpvote(Long answerId, Long userId)`: self-upvote → `ForbiddenActionException`; no vote → insert + count +1 + author rep +5; vote exists → delete + count −1 + rep −5. All `@Transactional`.
- `AnswerService.acceptAnswer(Long questionId, Long answerId, Long currentUserId)`: only question author (403 otherwise); answer must be on this question and top-level (400 otherwise); previous accepted (if different) cleared −15 to its author; new accepted +15; same answer re-accepted = no-op. All `@Transactional`.

- [ ] **Step 1: Write failing tests** (service-level, fresh users rep=0): upvote → `upvoteCount=1`, author rep=5; toggle again → 0/0; self-upvote → 403 and rep stays 0; accept → author rep=15, `isAccepted=true`; switch accept to another answer → first author rep=0 and flag false, second rep=15; re-accept same → rep unchanged; non-author accept → 403; accept nested answer → 400; anonymous upvote → 401.

- [ ] **Step 2: Run** `./mvnw -Dtest=ReputationTest test` → FAIL.

- [ ] **Step 3: Implement** per Interfaces (rely on Task 2 unique constraint; do not read-modify-write entity counters).

- [ ] **Step 4: Run** `./mvnw -Dtest=ReputationTest,ConstraintTest test` → PASS.

- [ ] **Step 5: Commit** `feat: atomic upvote toggle and accept-solution reputation rules`.

### Task 7: Leaderboard endpoint and demo-profile seed data

**Files:**
- Create: `dto/LeaderboardEntryResponse.java`, `service/LeaderboardService.java`, `controller/LeaderboardController.java`, `config/DemoDataSeeder.java`
- Test: `src/test/java/com/doubtforum/controller/LeaderboardControllerTest.java`

**Interfaces:**
- Produces: `GET /api/leaderboard?limit=10` → `[{rank,name,reputation,acceptedAnswerCount}]` ordered `reputation DESC`, limit default 10 capped at 100; `acceptedAnswerCount` = count of user's answers with `isAccepted=true`.
- `LeaderboardService.getTop(int limit)`.
- `DemoDataSeeder` (`@Profile("demo")`, `CommandLineRunner`): only when users table empty — create demo users from `${DEMO_USER_PASSWORD}` (local-dev default documented in README, BCrypt-hashed), 2–3 questions (DSA BST + DBMS SQL with code fences in `bodyMd`), peer top-level answers, one accepted answer arranged so leaderboard order is non-trivial. Must not run under default/`postgres` profiles.

- [ ] **Step 1: Write failing tests:** create users with reputations 30/10/20 via repo updates and one accepted answer for the 30-rep user → GET leaderboard returns order 30,20,10 with ranks 1,2,3 and correct `acceptedAnswerCount`; `limit=2` returns 2; `limit=500` capped (returns ≤100, no error).

- [ ] **Step 2: Run** `./mvnw -Dtest=LeaderboardControllerTest test` → FAIL.

- [ ] **Step 3: Implement** JPQL/projection query (`select u, count(a) ... where a.isAccepted=true group by u order by u.reputation desc`) merged with zero-accepted users, seeder as above.

- [ ] **Step 4: Run** tests → PASS; boot once with `--spring.profiles.active=demo` against a throwaway H2 file and `curl localhost:8080/api/leaderboard` → seeded ranks.

- [ ] **Step 5: Commit** `feat: leaderboard endpoint and demo-profile seed data`.

### Task 8: Frontend foundation — API layer, auth context, routing, feed page

**Files:**
- Create: `src/api/types.ts`, `src/api/client.ts`, `src/api/auth.ts`, `src/api/questions.ts`, `src/api/tags.ts`, `src/context/AuthContext.tsx`, `src/context/ToastContext.tsx`, `components/common/Toast.tsx`, `components/forum/TagFilterBar.tsx`, `components/forum/QuestionCard.tsx`, `components/forum/LeaderboardWidget.tsx`, `pages/FeedPage.tsx`, `pages/LoginPage.tsx`, `pages/RegisterPage.tsx`, `src/api/leaderboard.ts` (widget's fetch); modify `src/App.tsx`, `src/main.tsx`
- Test: `npm run build` (typecheck + bundle) is the gate for this task.

**Interfaces:**
- Produces: `types.ts` mirroring backend DTOs (`User`, `Tag`, `QuestionListItem`, `Page<T>`, `AuthResponse`, `LeaderboardEntry`). `client.ts`: Axios `baseURL = import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080'`; request interceptor adds `Authorization: Bearer <token>` from `localStorage['doubtforum_token']`; response interceptor on 401 clears token+user and navigates to `/login`.
- `AuthContext`: `{user, token, login(email,password), register(name,email,password), logout()}`; persists `doubtforum_token` + `doubtforum_user` in localStorage.
- `ToastContext`: `showToast(message, type)` rendering stacked toasts (auto-dismiss 4 s).
- Routes in `App.tsx`: `/` FeedPage, `/login`, `/register` (detail/leaderboard routes added Tasks 9–10). FeedPage: `useSearchParams` keys `tags` (csv), `q`, `page`; fetches list + tags + leaderboard widget; skeleton cards while loading, empty-state message, error toast on failure; “Ask a question” button → `/login` when anonymous (modal itself in Task 10); `TagFilterBar` chips from `/api/tags` with active state + Clear.
- Login/Register pages: controlled forms posting via `api/auth.ts`; on success navigate `/`; server `fieldErrors` rendered under fields (Task 10's `FormField` styles it; here render `fieldErrors[field]` text directly).

- [ ] **Step 1: Implement** files per Interfaces (this task is scaffolding-heavy; no failing-test step — the build is the check, per spec verification).

- [ ] **Step 2: Verify** `cd frontend && npm run build` → PASS. Start backend (`./mvnw spring-boot:run`, default H2) and `npm run dev`; manually: register `a@college.edu` → lands on feed; reload keeps session; ask button while logged out redirects to login first (after logout).

- [ ] **Step 3: Commit** `feat: frontend API layer, auth context, routing, and question feed`.

### Task 9: Question detail — Markdown rendering, nested answers, upvote/accept UX

**Files:**
- Create: `src/api/answers.ts`, `components/forum/MarkdownRenderer.tsx`, `components/forum/MarkdownEditor.tsx`, `components/forum/AnswerCard.tsx`, `pages/QuestionDetailPage.tsx`; modify `src/App.tsx` (route `/questions/:id`), `src/api/questions.ts` (`getQuestion(id)`)
- Test: `npm run build` + manual smoke (Step 3).

**Interfaces:**
- `MarkdownRenderer({content})`: `ReactMarkdown` + `remarkGfm` + `rehypeHighlight`; custom `pre` component wraps blocks in a relative container with a “Copy” button (`navigator.clipboard.writeText` on the code text, “Copied” label 1.5 s). **Do not** add `rehype-raw` or `allowDangerousHtml`.
- `MarkdownEditor({value,onChange,label})`: Write/Preview tabs; Preview renders `MarkdownRenderer`; used here for answers and in Task 10's modal.
- `AnswerCard({answer, questionAuthorId, currentUserId, onUpvote, onAccept, onReply, depth})`: Accepted badge when `isAccepted`; upvote button (▲ count, filled when `upvotedByMe`) — hidden/disabled for own answers; “Mark as Accepted” only when `currentUserId === questionAuthorId && !answer.parentAnswerId && !answer.isAccepted`; nested `replies` rendered recursively but reply box only at depth 0 (reply-to-reply impossible in UI, matching backend depth rule).
- Adds `QuestionDetail` to `api/types.ts`: `QuestionResponse & { answers: AnswerResponse[] }` (with `AnswerResponse` also added there, `replies: AnswerResponse[]` recursive).
- `QuestionDetailPage`: loads `GET /api/questions/:id`; optimistic upvote (toggle locally, revert + toast on error); accept calls API then refetches/updates state; answer form (top-level) + per-answer reply forms post then refetch; loading skeleton + error toast.

- [ ] **Step 1: Implement** per Interfaces.

- [ ] **Step 2: Verify** `npm run build` → PASS.

- [ ] **Step 3: Manual smoke** (backend demo profile + frontend dev): open a seeded question — code block highlighted with working Copy; upvote another user's answer → count/rep update, toggle off reverts (refresh page, `upvotedByMe` persists); as the asker, accept → badge moves and survives reload; reply nests under its answer; attempting raw HTML in an answer renders as literal text.

- [ ] **Step 4: Commit** `feat: question detail with Markdown, nested replies, upvote and accept UX`.

### Task 10: Modals (ask/edit), leaderboard page, polish, README, final verification

**Files:**
- Create: `components/common/Modal.tsx`, `components/common/FormField.tsx`, `components/forum/AskQuestionModal.tsx`, `pages/LeaderboardPage.tsx`; modify `pages/FeedPage.tsx` + `pages/QuestionDetailPage.tsx` (wire modal; edit button for author), `pages/LoginPage.tsx` + `pages/RegisterPage.tsx` (retrofit `FormField` for server `fieldErrors`), `src/App.tsx` (route `/leaderboard`), `README.md` (root)
- Test: full gates in Step 3.

**Interfaces:**
- `Modal({isOpen,onClose,title,children})`: Escape closes, backdrop click closes, initial focus inside, body scroll locked while open.
- `FormField({label,error,children})`: label + control + red `error` text (fed from server `fieldErrors`).
- `AskQuestionModal({isOpen,onClose,onSaved,initial?})`: title input, `MarkdownEditor` body, tag picker (chips from `GET /api/tags` multi-select + free-text “add new tag” that adds a chip); submit → `POST /api/questions` or `PUT /api/questions/{id}` when `initial` present; inline `fieldErrors` on failure; used from FeedPage (“Ask”) and QuestionDetailPage (“Edit”, author only).
- `LeaderboardPage`: full table (rank, name, accepted answers, reputation) reusing the Task 8 endpoint; `LeaderboardWidget` already on feed links here.
- `README.md`: prerequisites (Java 17, Node), backend run (`cd backend && ./mvnw spring-boot:run`), frontend run (`npm install && npm run dev`), env-var table (all Global Constraints vars), profiles (`local` default H2 file, `postgres` with example env — no real credentials, `demo` seed command `./mvnw spring-boot:run -Dspring-boot.run.profiles=demo`), demo accounts created by the seeder, test commands.

- [ ] **Step 1: Implement** per Interfaces.

- [ ] **Step 2: Verify gates:** `cd backend && ./mvnw test` → PASS; `cd frontend && npm run build` → PASS.

- [ ] **Step 3: Final smoke (the design's success story):** fresh backend on demo profile + frontend dev → register a new `student@college.edu`, ask a DSA question with a code block via the modal, answer it as a second user, upvote (+5), accept as asker (+15), confirm `/leaderboard` ordering changed and tag filter `?tags=dsa` on the feed URL survives reload.

- [ ] **Step 4: Commit** `feat: ask/edit modals, leaderboard page, README, and demo polish`.
