# Project Architecture & Agent Rules

## Tech Stack
- Backend: Java 21, Spring Boot 3+, Maven, Spring Data JPA, H2 Database, Bean Validation, Lombok.
- Frontend: Single-page HTML + Vanilla JS (Fetch API) + Tailwind CSS (CDN) in `src/main/resources/static/index.html`.
- Testing: JUnit 5, `@SpringBootTest`, and `MockMvc`.

## Domain & Architectural Standards
- **Layers:** `controller` -> `service` -> `repository` -> `model`. Keep business rules out of controllers.
- **Rich Domain Model:** Entities must encapsulate state transitions and invariants (e.g., `card.charge(amount)`). Never expose public setters on entities.
- **Entity Instantiation:** Use `@NoArgsConstructor(access = AccessLevel.PROTECTED)` for JPA and expose semantic static factory methods (e.g., `Card.issue(...)`).
- **DTOs & Mapping:** Use Java `record` for all Request/Response DTOs in `dto/`. Never return `@Entity` from controllers. Map entities via static `from(Entity)` on Response records (do not create separate Mapper classes).
- **Money & Transactions:** Always use `BigDecimal` for monetary values. Annotate state-changing `@Service` methods with `@Transactional`.
- **Logging:** Use Lombok `@Slf4j` in `@Service` and `@RestControllerAdvice` (`log.info` for state changes, `log.warn` for business rejections).
- **Validation & Errors:** Validate payloads with `@Valid`. Handle exceptions centrally in `@RestControllerAdvice` returning Spring's `ProblemDetail` (RFC 7807) with clear `detail`, proper status codes (400, 404, 422), and `setProperty("errors", ...)` for field errors.
- **Seed Data:** Include a `CommandLineRunner` seeder so the UI always starts with realistic data.
- **Null Safety:** Guard required domain invariants (IDs, amounts, mandatory fields) against `null`, handle genuinely optional fields/filters safely without NPE, use `.orElseThrow()` when a missing entity is an error (404), and return `Optional` when absence is expected.

## Testing Standards
- **Unit Tests:** Test rich domain entity logic directly with JUnit 5 using `@DisplayName` on classes/methods and a `@BeforeEach` `setUp()` method.
- **Integration Tests:** Extend an abstract `BaseIntegrationTest` configured with `@SpringBootTest`, `@AutoConfigureMockMvc`, `MockMvc`, `ObjectMapper`, and `@BeforeEach` database cleanup. Keep test data fixtures inside each specific test class, never in the base class.

## Autonomous Verification Workflow (CRITICAL)
1. **Plan First:** Outline the domain model, REST endpoints, and edge cases before writing code.
2. **Test Everything:** Write both domain unit tests and `MockMvc` integration tests covering happy paths, validation errors (400), and business rule rejections (422).
3. **Self-Heal:** ALWAYS run `mvn test` after backend changes and fix any compilation or test failures autonomously before concluding.
4. **Clean UI:** Keep `index.html` clean and responsive. On failed API calls (`!res.ok`), parse the `ProblemDetail` JSON (`error.detail`) and display clear alerts.
