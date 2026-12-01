# Project Architecture & Agent Rules

## Tech Stack
- Backend: Java 21, Spring Boot 3, Maven, Spring Data JPA, H2 Database, Bean Validation, Lombok.
- Frontend: Single-page HTML + Vanilla JS (Fetch API) + Tailwind CSS (CDN) in `src/main/resources/static/index.html`.
- Testing: JUnit 5, `@SpringBootTest`, and `MockMvc`.

## Architectural Rules
- Follow strict layered architecture: `controller` -> `service` -> `repository` -> `entity`.
- Use Java `record` for all Request and Response DTOs inside `dto/`.
- Never put business rules or repository calls inside controllers; keep all business logic in `@Service` classes.
- Always validate request payloads with `@Valid` and handle errors centrally using a `@RestControllerAdvice` in `exception/` returning structured JSON errors with proper HTTP status codes (400, 404, 422).
- Add a `CommandLineRunner` data seeder on startup so the UI and API always have realistic initial data ready for demonstration.

## Autonomous Verification Workflow (CRITICAL)
1. **Plan First:** Before writing code for a new feature, briefly outline the entities, endpoints, and edge cases, and wait for confirmation if requirements are ambiguous.
2. **Test Everything:** For every backend feature implemented, write `MockMvc` integration tests covering both the happy path and validation/business rule failures.
3. **Self-Heal:** ALWAYS run `mvn test` after making backend changes. If compilation or any test fails, inspect the terminal output and fix it autonomously before finishing your turn.
4. **Clean UI:** Keep `index.html` clean, responsive, and user-friendly, displaying clear visual feedback for loading states, empty lists, and API error messages.