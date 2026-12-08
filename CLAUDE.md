# CLAUDE.md — Live MVP Build (Java / Spring Boot)

## Context
- We are building a **production-minded MVP in ~50 minutes**, live, with an interviewer watching.
- Domain is likely **fintech / spend management** (Brex-style): expenses, card transactions, budgets, approvals, reimbursements, vendors, employees.
- Priority order: **working end-to-end slice > correctness of money & state rules > tests > UI polish > extra features.**
- Every response should be short and concrete. No essays. Summarize what changed in 2-4 bullets at the end of each turn.

## Tech Stack (do not change without asking)
- Java 21, Spring Boot 3, Maven, Spring Web, Spring Data JPA, H2 (in-memory), Bean Validation.
- Lombok is allowed on entities only (`@Getter`, `@Setter`, `@NoArgsConstructor`). **Never use `@Data` on JPA entities.**
- Frontend: single file `src/main/resources/static/index.html` (Vanilla JS + Fetch API + Tailwind via CDN). No build step, no frameworks.
- Tests: JUnit 5, `@SpringBootTest` + `@AutoConfigureMockMvc`, AssertJ.
- Do **not** add new dependencies, Docker, auth, Flyway, or extra modules unless I explicitly ask.

## Commands (the agent's feedback loop)
- Compile fast: `mvn -q compile`
- Run one test class: `mvn -q test -Dtest=ExpenseControllerTest`
- Run all tests: `mvn -q test`
- Run app: `mvn spring-boot:run` → UI at http://localhost:8080, H2 console at /h2-console
- (If `./mvnw` exists, prefer it over `mvn`.)

## Workflow (follow on every feature)
1. **Plan (≤10 lines):** write/update `PLAN.md` with: core user journey, entities + fields, endpoints, business rules, edge cases, and what is explicitly OUT of scope. Only stop to ask me if a requirement is genuinely ambiguous; otherwise state the assumption in `PLAN.md` and proceed.
2. **Build in vertical slices:** entity → repository → service (rules) → DTOs → controller → test → UI. One slice fully working before starting the next.
3. **Verify:** run the targeted test, then `mvn -q test`. If anything fails, read the output, fix the root cause, re-run. Do not end a turn with a red build.
4. **Checkpoint:** after each green slice, suggest a git commit message (`feat: ...`, `test: ...`, `fix: ...`).
5. **Never** delete, skip, or weaken a test to make it pass. Never use `@Disabled`. If a test seems wrong, tell me why.

## Architecture Rules
- Packages: `controller`, `service`, `repository`, `entity`, `dto`, `exception`, `config`.
- Controllers: HTTP only (mapping, `@Valid`, status codes). No business logic, no repository calls.
- Services: all business rules and state transitions; `@Transactional` on write methods.
- DTOs: Java `record`s with Bean Validation annotations (`XxxRequest`, `XxxResponse`). Never expose entities in the API.
- Mapping: static `from(entity)` factory on response records. No MapStruct.
- Constructor injection only (no `@Autowired` on fields).

## Fintech Domain Rules (CRITICAL)
- **Money:** always `BigDecimal` (`precision = 19, scale = 2` on columns), never `double`/`float`. Store a `currency` (ISO 4217, e.g. `USD`) alongside amounts. Reject amount ≤ 0 unless the domain says otherwise.
- **Time:** `Instant` for timestamps (UTC), `LocalDate` for business dates. Entities get `createdAt` / `updatedAt`.
- **IDs:** `Long` auto-generated is fine for the MVP.
- **Status as enum + explicit state machine:** e.g. `PENDING → APPROVED | REJECTED`, `APPROVED → REIMBURSED`. Implement allowed transitions in the domain/service (e.g. `canTransitionTo`), and reject invalid ones with **409 Conflict**.
- **Business-rule violations** (over budget, over policy limit, duplicate) → **422 Unprocessable Entity** with a clear message.
- Aggregations (totals, spend per category/employee) are computed in the database/service with `BigDecimal`, never in the frontend.
- Use soft, auditable updates: don't hard-delete financial records; prefer status changes.

## API Conventions
- Base path `/api/v1`, plural nouns: `/api/v1/expenses`, `/api/v1/expenses/{id}/approve`.
- Actions that change state use `POST /{id}/<action>` (approve, reject, reimburse).
- `POST` create → **201** + `Location` header. `GET` missing → **404**. Validation → **400**. Invalid transition → **409**. Business rule → **422**.
- List endpoints support simple filters via query params (e.g. `?status=PENDING`) and return newest first.
- Error body (always, via `@RestControllerAdvice`):
  ```json
  { "timestamp": "...", "status": 422, "error": "BUSINESS_RULE_VIOLATION", "message": "Expense exceeds budget", "fields": { "amount": "must be greater than 0" } }
  ```
- Custom exceptions: `NotFoundException` (404), `InvalidStateTransitionException` (409), `BusinessRuleException` (422).

## Testing Standard
- One `MockMvc` integration test class per controller. Per endpoint cover: happy path, validation failure (400), not found (404), and each business rule / invalid transition (409/422).
- Unit test pure domain logic (state machine, calculations) without Spring.
- Tests must be independent: use `@Transactional` on test classes or clean repositories in `@BeforeEach`. Do not depend on seeder data in tests.
- Test names describe behavior: `approve_whenAlreadyRejected_returns409`.

## Seed Data
- A `CommandLineRunner` in `config/DataSeeder` creates realistic data (several employees, categories, ~10 records across all statuses, realistic merchants and amounts) so the UI looks alive at first load.
- Disable the seeder in tests (`@Profile("!test")` + `spring.profiles.active=test` in test config).

## Frontend (index.html)
- One page, clean and responsive: header, summary cards (totals), a form to create, a table/list with status badges and action buttons.
- Always show: loading state, empty state, and API error messages (use the `message` from the error body), plus success feedback after actions.
- Format money with `Intl.NumberFormat` using the record's currency; format dates in a readable local format.
- Client-side validation mirrors backend rules, but the backend is the source of truth.
- After any mutation, refetch the affected data (no stale UI).
- Keep JS organized: an `api` object for fetch calls, `render*` functions for UI, no inline `onclick` spaghetti.

## Scope Guardrails
- No authentication, no pagination framework, no caching, no async/messaging, no microservices.
- If something is useful but not core, add it to the "Next steps" section of `PLAN.md` instead of building it.
- Prefer finishing a smaller, fully tested journey over a large, half-working one.

## Definition of Done (per feature)
- [ ] `mvn -q test` is green
- [ ] Endpoint returns correct status codes and the standard error body
- [ ] Money uses `BigDecimal` + currency; status transitions enforced
- [ ] UI shows the feature with loading / empty / error states
- [ ] `PLAN.md` updated (done items, assumptions, next steps)
