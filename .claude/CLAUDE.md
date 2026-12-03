# pickrr

Ecommerce marketplace (inspired by Shopee, Lazada, Amazon). A portfolio/CV project: no real users yet.
The owner is also using it to learn **planning** and **TDD**.

## Product outline

- One account can both **buy** and **sell**.
- A user can open **one or more stores**. Each store has **exactly one manager: its creator**
  (no staff, no co-owners, no ownership transfer).
- Proposed: "seller" is not a role. A user sells through the stores they own, and authorization
  checks "is this user the owner of this store?". (The V2 seed still has `buyer`/`seller`/`admin`
  roles; this is still open, see `.claude/PARKING_LOT.md`.)
- Stock: for now, the owner just edits the quantity per product. A separate warehouse service comes later.
- Payment: **SePay** (bank-transfer QR code + webhook when the money arrives). Tests simulate the
  webhook; they never need a real transfer.

## How we build it: vertical slices

Build the thinnest end-to-end flow first, then go back and deepen each part.

Slice 1 (walking skeleton), in order:

1. Account: register, log in (no Spring Security yet)
2. Store: create a store; only its owner can change it
3. Product: the owner lists a product with a stock quantity; anyone can view it
4. Order: a buyer orders a product (an order may need to be split per store)
5. Payment: pay with SePay; the webhook marks the order paid

Later slices deepen these (search, validation, cart across stores, shipping, reviews, warehouse).

## Working rules (the owner tends to drift onto side quests: protect the main goal)

- **One task = one failing test first.** Red → Green → Refactor. A task is done when the test is green
  and committed. Don't do anything that test doesn't need.
- **Side ideas go to `.claude/PARKING_LOT.md`**, then go straight back to the current task. Don't act on them mid-task.
- Before starting work, restate which slice/task we're on. If a request drifts off it, point that out
  and offer to park it.
- Each plan lives in `.claude/plans/`, each design in `.claude/specs/`.

## Stack & commands

- Spring Boot 4.2, Java 25, PostgreSQL + Flyway (`src/main/resources/db/migration`), JPA (`ddl-auto: validate`), Lombok.
- Tools are pinned in `mise.toml`. Run everything through mise:
    - `mise exec -- ./gradlew build`: compile + all tests
    - `mise exec -- ./gradlew test --tests '*UserServiceTest'`: one test class
  - `mise run seed`: seed the local DB with fake data (Python, `seeder/`)
- Tests use Testcontainers (`TestcontainersConfiguration`, `postgres:18-alpine`): Docker must be running.
- CI: `.github/workflows/ci-cd.yaml` (test → build image → deploy to staging/production on push).
