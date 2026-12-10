# Pickrr — định hướng kiến trúc

> File này Claude Code tự đọc ở mỗi session trong dự án. Ghi lại các quyết định kiến trúc đã chốt.

## Quyết định đã chốt

- **Modulith** (modular monolith) với **Spring Modulith**. Tách microservices sau, chỉ khi thật sự cần.
- **Không dùng Spring Cloud.**
- Build: Gradle với Kotlin DSL (`*.gradle.kts`). Code ứng dụng **chỉ dùng Java**, không viết Kotlin.
- Công cụ (Java, Gradle) quản lý bằng `mise.toml`. Chạy lệnh qua mise: `mise exec -- ./gradlew build`.
- Stack: Spring Boot 4.2, Spring Modulith 2.2, Java 25, JPA + PostgreSQL 18, Bean Validation, Lombok. Version ghi thẳng trong `build.gradle.kts`; thư viện để Spring Boot/Modulith BOM quản lý version.
- Version dự án không có hậu tố (`0.0.1`, không dùng `-SNAPSHOT`).
- **Format**: dùng formatter của IntelliJ theo `.editorconfig` (tối đa 120 ký tự, gộp về một dòng khi đủ ngắn). Không dùng formatter ngoài (Spotless...). Khi Claude viết code: viết sẵn theo phong cách này.
- **Ít file**: giữ thư mục gốc gọn, không thêm file cấu hình nếu không thật sự cần.
- **Lombok**: dùng `@RequiredArgsConstructor` cho constructor injection, `@Getter` cho entity. Entity JPA: `@NoArgsConstructor(access = PROTECTED)` và factory method, không dùng `@Data`.

## Sản phẩm

**Sàn thương mại điện tử nhiều người bán**, kiểu Shopee/Lazada. User nào cũng mua được; muốn bán thì mở shop (module `seller`), không có role "seller" riêng. Role trong JWT: `USER`, `ADMIN`.

### Module

| Module | Phụ trách | Trạng thái |
|---|---|---|
| `shared` | hạ tầng dùng chung (OPEN module): lỗi, security, OpenAPI | có |
| `identity` | đăng ký, đăng nhập, cấp JWT, tài khoản | chưa |
| `seller` | shop, hồ sơ người bán | chưa |
| `catalog` | sản phẩm, danh mục, tìm kiếm | chưa |
| `inventory` | tồn kho, giữ hàng khi đặt | chưa |
| `cart` | giỏ hàng | chưa |
| `order` | đặt hàng (tách đơn theo shop), trạng thái đơn | chưa |
| `payment` | thanh toán (giả lập trước, sau đó VNPay/MoMo) | chưa |
| `shipping`, `review`, `promotion`, `notification` | | sau MVP |

## Nền tảng kỹ thuật

- **Lỗi**: ném `NotFoundException` (404), `ConflictException` (409), `IllegalArgumentException` (400) từ `store.pickrr.shared.error`. `GlobalExceptionHandler` trả mọi lỗi dạng ProblemDetail; lỗi validation có thêm `errors: {field: message}`. Không tự viết try/catch trả lỗi trong controller.
- **Security**: JWT HS256 do `identity` cấp (`POST /auth/login`, sẽ làm lại), kiểm tra bằng OAuth2 Resource Server (không viết filter riêng). Khoá ở `pickrr.jwt.secret` (env `JWT_SECRET`, ≥ 32 ký tự). User hiện tại: `@AuthenticationPrincipal Jwt jwt` → `UUID.fromString(jwt.getSubject())`. Phân quyền: claim `roles` → `ROLE_*`, dùng `@PreAuthorize`. Endpoint công khai khai báo trong `SecurityConfig`.
- **Swagger**: `/swagger-ui.html` (springdoc), spec ở `/v3/api-docs`. Endpoint không cần token đánh dấu `@SecurityRequirements` (rỗng).

## Database

- Schema do **Flyway** quản lý: `src/main/resources/db/migration/V<n>__<module>_<mô_tả>.sql` (vd. `V4__catalog_products.sql`). Hibernate `ddl-auto: validate`. Không sửa migration đã merge; thay đổi thì thêm file mới.
- Bảng event của Spring Modulith (bản JDBC) nằm trong `V1__modulith_event_publication.sql`.
- Lúc dev: biến `DB_*` và `JWT_SECRET` trong `.env` (mẫu ở `.env.example`; `.env` không commit). Spring Boot tự đọc `.env` (`spring.config.import: optional:file:.env[.properties]`), chạy từ IntelliJ hay Gradle đều được. Postgres local: `docker compose up -d postgres`, hoặc trỏ tới Postgres trên homelab.
- Docker ở máy dev: **OrbStack** (máy 8GB RAM, OrbStack trả RAM lại khi rảnh).
- **Test cần DB dùng Testcontainers** (`postgres:18-alpine`, `@Import(TestcontainersConfiguration.class)`), chạy chung trong `./gradlew build`. Test ghi dữ liệu thì `@Transactional` để tự rollback. Test lớp web dùng `@WebMvcTest` + `@Import(SecurityConfig.class)` + `jwt()`.
- `compose.yaml` chạy app + `postgres:18-alpine`. `Dockerfile` build từ source, nhiều stage, image JRE alpine.

## CI/CD

- `.github/workflows/ci.yml`.
- Job `build` (mọi push/PR): cài Java theo `mise.toml`, chạy `./gradlew build` (Testcontainers dùng Docker có sẵn trên runner).
- Job `image` (push lên `main` hoặc tag `v*`): build Dockerfile, đẩy lên `ghcr.io/sojunx/pickrr`. Chưa có bước deploy lên homelab.

## Quy trình làm việc (Git + GitHub)

- Kế hoạch: bảng Project https://github.com/users/sojunx/projects/7. Issue, milestone, PR, commit message viết **tiếng Anh**.
- Milestone theo tính năng, MVP trong 8 tuần (14/12/2026 – 07/02/2027): MVP 1 Accounts & Shops (tuần 1–2) → MVP 2 Catalog (3–4) → MVP 3 Cart & Checkout (5–6) → MVP 4 Payments & Release (7–8) → Post-MVP.
- Mỗi tuần là một sprint (field `Iteration` = Week 1…8), field `Estimate (h)`. Người dùng có khoảng **4 giờ/ngày (~25 giờ/tuần)**. Chỉ tạo issue cho tuần sắp tới; lên plan tuần sau vào cuối tuần.
- Khi làm xong việc: cập nhật trạng thái/checklist của **issue có sẵn**, không tạo issue mới nếu người dùng không yêu cầu.
- Trạng thái trên bảng: `Todo` → `In Progress` (đang làm) → `In Review` (đã mở PR) → `Done` (đã merge).
- `main` được bảo vệ (ruleset "Protect main"): không push thẳng, không force push, không xoá. Mọi thay đổi đi qua **PR**, phải có check `build` xanh, chỉ cho **squash merge**.
- Nhánh: `<type>/<issue>-<mô-tả-ngắn>`, ví dụ `feat/6-open-shop`, `fix/18-stock-race`. Type: `feat`, `fix`, `refactor`, `test`, `docs`, `build`, `ci`, `chore`.
- Commit/PR title theo Conventional Commits: `feat(seller): open a shop`. PR body có `Closes #<issue>` để issue tự đóng khi merge.
- **Claude không tự commit/push**; chỉ hướng dẫn, người dùng tự commit.

## Lệnh

- Build + toàn bộ test (cần Docker/OrbStack đang chạy): `mise exec -- ./gradlew build`
- Chạy app: `mise exec -- ./gradlew bootRun` (cần Postgres và `.env`)
- Swagger: http://localhost:8080/swagger-ui.html
- Sơ đồ module sinh ra ở `build/spring-modulith-docs/` sau khi chạy test.

## 1. Cấu trúc modulith

**Một** project Gradle, **một** Spring Boot app, **một** database. Module **không** phải Gradle subproject: mỗi module là một **package con trực tiếp** của package gốc `store.pickrr`.

```
pickrr/
├── mise.toml
├── settings.gradle.kts
├── build.gradle.kts
└── src/
    ├── main/java/store/pickrr/
    │   ├── PickrrApplication.java        # @SpringBootApplication, đặt ở package gốc
    │   ├── catalog/                      # module "catalog"
    │   │   ├── CatalogService.java       # ở package gốc của module = API công khai
    │   │   ├── ProductPublished.java     # event công khai
    │   │   └── internal/                 # package con = nội bộ, module khác không được đụng vào
    │   │       ├── ProductRepository.java
    │   │       └── ...
    │   └── order/                        # module "order"
    │       ├── OrderService.java
    │       └── internal/...
    ├── main/resources/application.yaml
    └── test/java/store/pickrr/
        └── ModularityTests.java          # ApplicationModules.of(PickrrApplication.class).verify()
```

### Quy tắc ranh giới module (Spring Modulith kiểm tra)

1. **API công khai** = các type nằm ngay trong package gốc của module (`store.pickrr.order`). **Package con** (`store.pickrr.order.internal`, …) là nội bộ. Module khác chỉ được dùng API công khai.
2. **Không vòng phụ thuộc** giữa các module.
3. Khi cần giới hạn chặt module nào được phụ thuộc module nào: tạo `package-info.java` cho module với `@ApplicationModule(allowedDependencies = …)`. Mặc định không cần file này.
4. **Ưu tiên event** thay vì gọi trực tiếp: publish bằng `ApplicationEventPublisher`, nhận bằng `@ApplicationModuleListener`. Event được lưu vào bảng `event_publication` (Spring Modulith, bản JDBC) nên không mất khi listener lỗi.
5. **Dữ liệu riêng**: mỗi module sở hữu bảng của mình (schema hoặc tiền tố bảng riêng). Không join hay ghi trực tiếp vào bảng của module khác.
6. **Test**:
   - `ModularityTests` gọi `.verify()` để build fail ngay khi vi phạm ranh giới.
   - `@ApplicationModuleTest` để test tích hợp riêng từng module, không cần khởi động cả app.
7. **`store.pickrr.shared`** là module OPEN chỉ chứa hạ tầng kỹ thuật (lỗi, security, OpenAPI). Không đặt logic nghiệp vụ ở đây.

Giữ đúng các quy tắc này thì sau này tách một module ra thành service gần như chỉ là:
- chuyển package sang project mới;
- đổi lời gọi trực tiếp thành HTTP;
- đổi event trong tiến trình thành message queue.

## 2. Đặt tên

| Thứ | Quy ước | Ví dụ |
|---|---|---|
| Package gốc / Gradle `group` | Đảo ngược domain `pickrr.store` | `store.pickrr` |
| Module | Đặt theo **nghiệp vụ**, dùng danh từ số ít, viết thường. Không đặt theo kỹ thuật (`db`, `api`, `util`) | `catalog`, `order`, `payment` |
| Package | `store.pickrr.<module>`, phần nội bộ ở `store.pickrr.<module>.internal` | `store.pickrr.order.internal` |
| Service công khai | `<Module>Service` hoặc theo use case | `OrderService`, `PlaceOrder` |
| Event | Danh từ + động từ quá khứ | `OrderPlaced`, `ProductPublished` |
| Bảng DB | Số nhiều, snake_case, tiền tố module khi dễ trùng | `orders`, `order_items`, `catalog_categories` |
| Migration | `V<n>__<module>_<mô_tả>.sql` | `V4__catalog_products.sql` |

Khi tách thành microservices: artifact/Docker image là `pickrr-<module>`, hostname trùng tên module (`http://order:8080`).

Mẹo chia module: nếu hai phần luôn phải đổi cùng nhau, hoặc gọi nhau liên tục, thì chúng nên là một module.

## 3. Khi nào tách thành microservices

Chỉ tách một module ra khi có lý do cụ thể, ví dụ:
- cần scale riêng (tải lớn hơn hẳn phần còn lại);
- cần deploy độc lập với nhịp khác;
- một team riêng sở hữu nó;
- yêu cầu khác biệt về công nghệ hoặc độ tin cậy.

Chi phí lớn nhất của microservices nằm ở vận hành (deploy, debug khi request đi qua nhiều service, đồng bộ dữ liệu), không nằm ở code.

Lúc đó mới chuyển sang multi-project:
- `services/<tên>/`: mỗi service là một Spring Boot app riêng;
- `libs/<tên>-api/`: contract mà service khác dùng để gọi;
- `deploy/compose.yaml`: chạy cả hệ thống ở máy local.

## 4. Thay Spring Cloud bằng gì (khi đã lên microservices)

| Spring Cloud | Thay bằng |
|---|---|
| Eureka (tìm địa chỉ service) | DNS có sẵn của Docker Compose hoặc Kubernetes: gọi thẳng `http://catalog:8080` |
| Spring Cloud Gateway | Traefik hoặc nginx đứng trước, hoặc Ingress nếu chạy Kubernetes |
| Config Server | Biến môi trường + `application.yaml` theo profile, hoặc ConfigMap/Secret trên K8s |
| OpenFeign (gọi HTTP giữa service) | `RestClient` + interface `@HttpExchange` (có sẵn trong Spring Framework) |
| Circuit Breaker | Dùng thẳng thư viện Resilience4j |
| Sleuth (tracing) | Micrometer Tracing + OpenTelemetry qua Spring Boot Actuator |
| Spring Cloud Stream | Dùng thẳng `spring-kafka` hoặc `spring-amqp` |

Mỗi service chỉ là một Spring Boot app bình thường, không thêm lớp "ma thuật" nào.
