# Pickrr — architecture and conventions

> Claude Code reads this file in every session of this project. It records decisions that are already settled.

## Language

- **Talk to the user in Vietnamese.**
- **Everything in the repository is English**: code, identifiers, comments, Javadoc, config comments, docs (including this file), commit messages, PRs, issues, milestones.

## Settled decisions

- **Modulith** (modular monolith) with **Spring Modulith**. Split into microservices later, only when truly needed.
- **No Spring Cloud.**
- Build: Gradle with Kotlin DSL (`*.gradle.kts`). Application code is **Java only**, no Kotlin.
- Tools (Java, Gradle) are managed by `mise.toml`; common commands are mise tasks (see Commands).
- Stack: Spring Boot 4.2, Spring Modulith 2.2, Java 25, JPA + PostgreSQL 18, Flyway, Bean Validation, Spring Security (OAuth2 Resource Server), springdoc, Lombok. Plugin/BOM versions are written directly in `build.gradle.kts`; library versions come from the Spring Boot / Spring Modulith BOMs.
- Project version has no suffix (`0.0.1`, never `-SNAPSHOT`).
- **Formatting**: IntelliJ's **default** Java code style; there is no `.editorconfig`. No external formatter (Spotless...). Never reformat Flyway migrations.
- **Few files**: keep the root directory lean; do not add config files unless really needed.
- **Lombok**: `@RequiredArgsConstructor` for constructor injection, `@Getter` on entities. JPA entities: `@NoArgsConstructor(access = PROTECTED)` plus factory methods; never `@Data`.

## Product

**Multi-vendor e-commerce marketplace**, like Shopee/Lazada. Every user can buy; to sell, a user opens a shop (`seller` module) — there is no separate "seller" role. JWT roles: `USER`, `ADMIN`.

### Modules

| Module | Responsibility | Status |
|---|---|---|
| `shared` | shared infrastructure (OPEN module): errors, security, OpenAPI | done |
| `identity` | registration, login, JWT issuing, accounts | not started |
| `seller` | shops, seller profiles | not started |
| `catalog` | products, categories, search | not started |
| `inventory` | stock, reservations on order | not started |
| `cart` | shopping cart | not started |
| `order` | orders (split per shop), order lifecycle | not started |
| `payment` | payments (mock first, then VNPay/MoMo) | not started |
| `shipping`, `review`, `promotion`, `notification` | | post-MVP |

## Technical foundation

- **Errors** and **pagination**: see API conventions below.
- **Security**: HS256 JWTs issued by `identity` (`POST /auth/login`, to be rebuilt), validated by the OAuth2 Resource Server (no custom filter). Key in `application.jwt.secret` (env `JWT_SECRET`, ≥ 32 chars). Current user: `@AuthenticationPrincipal Jwt jwt` → `UUID.fromString(jwt.getSubject())`. Authorization: `roles` claim → `ROLE_*`, use `@PreAuthorize`. Public endpoints are declared in `SecurityConfig`.
- **Swagger**: `/swagger-ui.html` (springdoc), spec at `/v3/api-docs`. Endpoints that need no token are annotated with an empty `@SecurityRequirements`.

## API conventions

### Paths

- All business endpoints live under `/api/v1/...` (e.g. `/api/v1/auth/signup`, `/api/v1/users`). Public endpoints are listed in `SecurityConfig` with the same prefix. Actuator, Swagger and `/v3/api-docs` stay outside the prefix.

### Errors

Every error response is a ProblemDetail (RFC 9457) with a stable `code` that clients can rely on (`detail` is human-readable and may change):

```json
{ "status": 409, "title": "Conflict", "detail": "Email already registered", "code": "USER_EMAIL_TAKEN" }
```

- Business errors: throw a subclass of `BusinessException` with a module-prefixed `UPPER_SNAKE_CASE` code — `BadRequestException("USER_PASSWORD_MISMATCH", ...)` → 400, `NotFoundException("SHOP_NOT_FOUND", ...)` → 404, `ConflictException("USER_EMAIL_TAKEN", ...)` → 409 (409 only for conflicts with existing state, not for invalid input). `BusinessException` is abstract on purpose.
- Fixed codes produced by `GlobalExceptionHandler`:

| Situation | Status | `code` |
|---|---|---|
| Bean Validation failed (also has `errors: {field: message}`) | 400 | `VALIDATION_FAILED` |
| `IllegalArgumentException` | 400 | `BAD_REQUEST` |
| Missing/invalid token (also from the security filter chain) | 401 | `UNAUTHORIZED` |
| Authenticated but not allowed (`@PreAuthorize`, filter chain) | 403 | `FORBIDDEN` |
| Unexpected exception (logged) | 500 | `INTERNAL_ERROR` |
| Built-in Spring MVC errors (no route, wrong method, bad media type...) | as Spring decides | HTTP status name, e.g. `NOT_FOUND`, `METHOD_NOT_ALLOWED` |

- 401/403 from Spring Security are routed to `GlobalExceptionHandler` via `HandlerExceptionResolver` in `SecurityConfig`, so there is a single place that formats errors.
- Tests for all of the above live in `GlobalExceptionHandlerTests`; add a case there when adding a new error type.

### Pagination

- List endpoints take a Spring Data `Pageable`: `?page=&size=&sort=field,asc|desc`. `page` is 0-based; default `size` is 20, maximum 100 (`spring.data.web.pageable.max-page-size`).
- Return `PageResponse<T>` (`store.pickrr.shared.web`), never Spring Data's `Page` directly:

```json
{ "content": [ ... ], "page": 0, "size": 20, "totalElements": 57, "totalPages": 3 }
```

- Map entities to DTOs before wrapping: `PageResponse.from(page.map(ProductResponse::from))`.

## Database

- Schema managed by **Flyway**: `src/main/resources/db/migration/V<n>__<module>_<description>.sql` (e.g. `V4__catalog_products.sql`). Hibernate `ddl-auto: validate`. Never edit a merged migration (not even formatting — Flyway checksums it); add a new one instead.
- Spring Modulith's event table (JDBC registry) lives in `V1__modulith_event_publication.sql`.
- Development: `DB_*` and `JWT_SECRET` in `.env` (template: `.env.example`; `.env` is never committed). Spring Boot reads `.env` itself (`spring.config.import: optional:file:.env[.properties]`), so it works from IntelliJ and Gradle. Local Postgres: `mise db:up`, or point to the homelab Postgres.
- Docker on the dev machine: **OrbStack** (8 GB RAM machine; OrbStack releases memory when idle).
- **DB tests use Testcontainers** (`postgres:18-alpine`, `@Import(TestcontainersConfiguration.class)`) and run as part of `mise build`. Tests that write data use `@Transactional` to roll back. Web-layer tests use `@WebMvcTest` + `@Import(SecurityConfig.class)` + `jwt()`.
- `compose.yaml` runs the app + `postgres:18-alpine`. The `Dockerfile` builds from source in multiple stages into a JRE Alpine image.

## CI/CD

- `.github/workflows/ci.yml`.
- Job `build` (every push/PR): installs Java from `mise.toml`, runs `./gradlew build` (Testcontainers uses the runner's Docker).
- Job `image` (push to `main` or `v*` tags): builds the Dockerfile and pushes `ghcr.io/sojunx/pickrr`. No homelab deploy step yet.
- Dependencies are resolved through Google's Maven Central mirror first (avoids HTTP 429 on CI runners).

## Workflow (Git + GitHub)

- Plan: GitHub Project https://github.com/users/sojunx/projects/7.
- Feature milestones, MVP in 8 weeks (2026-12-14 → 2027-02-07): MVP 1 Accounts & Shops (weeks 1–2) → MVP 2 Catalog (3–4) → MVP 3 Cart & Checkout (5–6) → MVP 4 Payments & Release (7–8) → Post-MVP.
- Each week is a sprint (`Iteration` field = Week 1…8) with an `Estimate (h)` field. The user has about **4 hours/day (~25 hours/week)**. Only create issues for the coming week; plan the next week at the end of each week.
- When work is done: update the status/checklist of **existing issues**; never create new issues unless the user asks.
- Board statuses: `Todo` → `In Progress` (working) → `In Review` (PR open) → `Done` (merged). Project workflows move cards to In Review when a PR is linked and to Done when the issue closes.
- `main` is protected (ruleset "Protect main"): no direct pushes, no force pushes, no deletion. Every change goes through a **PR** with a green `build` check; **squash merge** only.
- Branches: `<type>/<issue>-<short-description>`, e.g. `feat/6-open-shop`, `fix/18-stock-race`. Types: `feat`, `fix`, `refactor`, `test`, `docs`, `build`, `ci`, `chore`, `style`.
- Commit messages and PR titles follow Conventional Commits: `feat(seller): open a shop`. PR body contains `Closes #<issue>`.
- **Claude never commits or pushes**; it only gives instructions and the user commits.
- Claude acts as a **mentor**: explain, give small steps, review the user's diff; write full code only when asked or when the user is stuck.

## Commands

mise tasks (`mise tasks` lists them):

- `mise build`: build + all tests (OrbStack must be running for Testcontainers)
- `mise test`: tests only
- `mise dev`: run the app locally (needs Postgres and `.env`)
- `mise db:up` / `mise db:down`: start / stop local Postgres (docker compose)
- Swagger: http://localhost:8080/swagger-ui.html
- Module diagrams are written to `build/spring-modulith-docs/` after the tests run.

## 1. Modulith structure

**One** Gradle project, **one** Spring Boot app, **one** database. Modules are **not** Gradle subprojects: each module is a **direct sub-package** of the root package `store.pickrr`.

```
pickrr/
├── mise.toml
├── settings.gradle.kts
├── build.gradle.kts
└── src/
    ├── main/java/store/pickrr/
    │   ├── PickrrApplication.java        # @SpringBootApplication, in the root package
    │   ├── catalog/                      # module "catalog"
    │   │   ├── CatalogService.java       # in the module's root package = public API
    │   │   ├── ProductPublished.java     # public event
    │   │   └── internal/                 # sub-package = internal, other modules must not touch it
    │   │       ├── ProductRepository.java
    │   │       └── ...
    │   └── order/                        # module "order"
    │       ├── OrderService.java
    │       └── internal/...
    ├── main/resources/application.yaml
    └── test/java/store/pickrr/
        └── ModularityTests.java          # ApplicationModules.of(PickrrApplication.class).verify()
```

### Module boundary rules (verified by Spring Modulith)

1. **Public API** = types directly in a module's root package (`store.pickrr.order`). **Sub-packages** (`store.pickrr.order.internal`, …) are internal. Other modules may only use the public API.
2. **No cycles** between modules.
3. To restrict which modules a module may depend on, add a `package-info.java` with `@ApplicationModule(allowedDependencies = …)`. Not needed by default.
4. **Prefer events** over direct calls: publish with `ApplicationEventPublisher`, consume with `@ApplicationModuleListener`. Events are stored in the `event_publication` table (Spring Modulith JDBC registry), so they are not lost when a listener fails.
5. **Own your data**: each module owns its tables (own schema or table prefix). Never join or write directly to another module's tables.
6. **Tests**:
   - `ModularityTests` calls `.verify()` so the build fails on boundary violations.
   - `@ApplicationModuleTest` for module-level integration tests without starting the whole app.
7. **`store.pickrr.shared`** is an OPEN module with technical infrastructure only (errors, security, OpenAPI). No business logic there.

Following these rules, extracting a module into a service later is mostly:
- move the package into a new project;
- turn direct calls into HTTP;
- turn in-process events into a message queue.

## 2. Naming

| Thing | Convention | Example |
|---|---|---|
| Root package / Gradle `group` | Reversed domain `pickrr.store` | `store.pickrr` |
| Module | Named after the **business capability**, singular lowercase noun. Never technical (`db`, `api`, `util`) | `catalog`, `order`, `payment` |
| Package | `store.pickrr.<module>`, internals in `store.pickrr.<module>.internal` | `store.pickrr.order.internal` |
| Public service | `<Module>Service` or per use case | `OrderService`, `PlaceOrder` |
| Event | Noun + past-tense verb | `OrderPlaced`, `ProductPublished` |
| DB table | Plural, snake_case, module prefix when names could clash | `orders`, `order_items`, `catalog_categories` |
| Migration | `V<n>__<module>_<description>.sql` | `V4__catalog_products.sql` |
| Error code | `UPPER_SNAKE_CASE`, prefixed by module/entity | `USER_EMAIL_TAKEN`, `SHOP_NOT_FOUND` |

When splitting into microservices: artifact/Docker image `pickrr-<module>`, hostname = module name (`http://order:8080`).

Module-splitting tip: if two parts always change together or call each other constantly, they belong in one module.

## 3. When to split into microservices

Only extract a module for a concrete reason, e.g.:
- it needs to scale independently (much higher load than the rest);
- it needs independent deployment on a different cadence;
- a separate team owns it;
- different technology or reliability requirements.

The biggest cost of microservices is operations (deployment, debugging requests across services, data consistency), not code.

Only then move to a multi-project layout:
- `services/<name>/`: one Spring Boot app per service;
- `libs/<name>-api/`: contracts other services use to call it;
- `deploy/compose.yaml`: runs the whole system locally.

## 4. Replacing Spring Cloud (once on microservices)

| Spring Cloud | Replacement |
|---|---|
| Eureka (service discovery) | Docker Compose or Kubernetes DNS: call `http://catalog:8080` directly |
| Spring Cloud Gateway | Traefik or nginx in front, or a Kubernetes Ingress |
| Config Server | Environment variables + profile-specific `application.yaml`, or ConfigMap/Secret on K8s |
| OpenFeign (HTTP between services) | `RestClient` + `@HttpExchange` interfaces (built into Spring Framework) |
| Circuit Breaker | Resilience4j directly |
| Sleuth (tracing) | Micrometer Tracing + OpenTelemetry via Spring Boot Actuator |
| Spring Cloud Stream | `spring-kafka` or `spring-amqp` directly |

Each service is just a plain Spring Boot app, with no extra "magic" layer.
