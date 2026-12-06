# Tổng quan hệ thống HRM Backend

## 1. Mục đích

`hrm` là backend cho hệ thống quản lý nhân sự (HRM), cung cấp REST API cho các nghiệp vụ: nhân sự, tổ chức, chấm công, nghỉ phép, lương, tuyển dụng, tài liệu, nhiệm vụ và thông báo nội bộ.

- **Repository/module**: `com.hrm:hrm` (Spring Boot)
- **Ngôn ngữ/runtime**: Java 17, Spring Boot 3.3.0
- **API prefix**: `/api/`
- **Cổng mặc định**: `2003`

## 2. Công nghệ chính

| Thành phần | Công nghệ |
|---|---|
| Web API | Spring Boot Web (`spring-boot-starter-web`) |
| ORM/DB access | Spring Data JPA (Hibernate) |
| Database | MySQL 8 (runtime), H2 in-memory (test) |
| Migration | Flyway (baseline `V1`, `baseline-on-migrate`) |
| AuthN/AuthZ | Spring Security + OAuth2 Resource Server, JWT HS512 (Nimbus JOSE) |
| Validation | Jakarta Bean Validation |
| Mapping/boilerplate | MapStruct, Lombok |
| API docs | springdoc OpenAPI (Swagger UI) |
| Realtime | Spring WebSocket (STOMP, thông báo per-user) |
| Mail | Spring Mail (SMTP) |
| File/media | Cloudinary (`cloudinary-http44`) |
| PDF | Apache PDFBox 3 (đọc/trích xuất CV) |
| Observability | Spring Actuator (`health`, `info`), log kèm `requestId` |
| Build | Maven (wrapper `mvnw`/`mvnw.cmd`) |
| Đóng gói | Docker multi-stage (`eclipse-temurin:17-jre-alpine`) |

## 3. Cấu trúc mã nguồn

```text
src/main/java/com/hrm/
├── Controller/        # REST controllers
│   ├── hrm/           # Module HRM chuẩn: /api/hrm/* (HrmController)
│   ├── user/          # Auth, user, employee, bank, contracts
│   ├── office/        # Department, office, shift
│   ├── timekeeping/   # Chấm công (module cũ)
│   ├── day_off/       # Nghỉ phép / ngày lễ (module cũ)
│   ├── wage/          # Lương, payroll, advance, formula
│   ├── job/           # Tuyển dụng, CV, assessment
│   ├── notification/  # Thông báo (module cũ)
│   ├── document/      # Tài liệu
│   ├── task/          # Nhiệm vụ
│   ├── report/        # Báo cáo (module cũ)
│   ├── dashboard/     # Dashboard (module cũ)
│   ├── publicapi/     # API public (career portal)
│   └── ...
├── Service/           # Business logic
│   └── hrm/           # HrmService, PayrollCalculationService, SalaryFormulaEvaluator, ...
├── Entity/            # JPA entities (user, office, wage, job, hrm, ...)
├── repository/        # Spring Data JPA repositories (~58 repo)
├── dto/               # request/response DTOs
├── Mapper/            # MapStruct mappers
├── Webconfig/         # Security, JWT, CORS, rate limit, request id
├── Exception/         # Exception handling / error codes
├── enums/             # Enums dùng chung
└── LibraryConfig/     # Cấu hình thư viện/tích hợp
```

Tài nguyên khác:

- `src/main/resources/db/migration/` — Flyway migration (baseline).
- `src/test/resources/application-test.yml` — cấu hình test (H2).
- `docs/` — tài liệu kiến trúc, vận hành, schema, deprecation.

## 4. Kiến trúc tổng thể

```text
Client (FE / public career portal)
        |
        v
Spring Security filter chain
  - CORS (origin từ app.public-url)
  - RequestIdFilter (MDC + header X-Request-Id)
  - RateLimitFilter (chỉ /api/auth/token, 10 req/phút/IP)
  - JwtAuthenticationEntryPoint (401 JSON)
        |
        v
Controller  ->  Service  ->  Repository (JPA)  ->  MySQL/H2
```

Đặc điểm chính:

- **Controller mỏng**, nghiệp vụ tập trung ở tầng Service.
- **`HrmService` là service trung tâm** của module HRM (monolith, đang được tách dần theo domain).
- **Truy vấn danh sách** dùng `Specification` + `Pageable`; payroll dùng batch query để giảm N+1.
- **Lỗi/response** trả về JSON nhất quán; mọi response có `X-Request-Id` để truy vết log.

## 5. Mô hình API: module chuẩn và module cũ

Hệ thống đang có hai lớp API song song:

| Nhóm | Đường dẫn | Trạng thái |
|---|---|---|
| Module HRM chuẩn | `/api/hrm/*` | Đang dùng, chuẩn hoá dần |
| Module cũ | `/api/*` (nhiều controller domain) | `@Deprecated`, vẫn hoạt động để tương thích |
| Xác thực | `/api/auth/*` | Public (login/introspect/refresh/reset...) |
| Public career | `/api/public/*` (publicapi) | Public |

Nguyên tắc chuyển đổi:

- FE mới bám theo `/api/hrm/*`.
- Module cũ sẽ được gỡ theo lộ trình trong `docs/API_DEPRECATION.md` (chỉ gỡ khi FE đã chuyển và access log không còn gọi API cũ).
- Khác biệt cần lưu ý: module HRM dùng permission tên chuẩn (domain-action, ví dụ `EMP_VIEW`, `PAYROLL_VIEW`); module cũ dùng alias legacy (`USER_VIEW`, `SALA_VIEW`...). `PermissionCatalog` chuẩn hoá hai chiều.

## 6. Các miền nghiệp vụ chính

| Miền | Chức năng tiêu biểu | Dữ liệu chính |
|---|---|---|
| Nhân sự | Hồ sơ nhân viên, hợp đồng, ngân hàng, phân công | `employee`, `user`, `contracts`, `bank` |
| Tổ chức | Phòng ban, văn phòng, ca làm, roster | `department`, `officei`, `shift`, `hrm_roster` |
| Chấm công | Check-in/out, bảng công, tổng hợp | `hrm_attendance` (mới), `time_keeping` (cũ, song song) |
| Nghỉ phép | Đơn nghỉ, số dư, duyệt/từ chối, ngày lễ | `hrm_leave_request`, `hrm_leave_balance`, `hrm_leave_policy`, `day_off_*`, `holiday` |
| Lương | Công thức, payroll run, payslip, tạm ứng | `formula`, `wage*`, `payroll`, `advance`, `hrm_payroll_run`, `hrm_payslip` |
| Tuyển dụng | Tin tuyển dụng, ứng viên, đánh giá CV, phỏng vấn | `job_posting`, `assessment`, `cv_assessment_score`, `hrm_candidate`, `hrm_interview` |
| Hiệu suất | KPI, mục tiêu, review, feedback, growth | `hrm_goal`, `hrm_kpi`, `hrm_review`, `hrm_feedback`, `hrm_growth` |
| On/Offboarding | Checklist tiếp nhận/nghỉ việc | `hrm_onboarding_task`, `hrm_offboarding_task` |
| Phúc lợi & yêu cầu | Benefit, enrollment, HR request, announcement, event | `hrm_benefit*`, `hrm_hr_request`, `hrm_announcement`, `hrm_company_event` |
| Tài liệu & nhiệm vụ | Tài liệu nhân viên, task | `document`, `hrm_document`, `task` |
| Thông báo | Thông báo in-app + realtime | `notification` (cũ), `hrm_notification` (mới, song song) |
| Hệ thống | Audit log, reference/seed data | `hrm_audit_log`, `hrm_reference_data`, `hrm_seed_log` |

> Ghi chú: hệ thống đang có một số bảng/entity song song do quá trình chuyển đổi (chấm công, thông báo, API cũ/mới). Xem chi tiết tại `docs/TABLE_USAGE.md` và `docs/ARCHITECTURE.md`.

## 7. Xác thực, phân quyền và bảo mật

- **Đăng nhập**: `POST /api/auth/token` cấp JWT HS512 chứa `scope` (role + permission), `id`, `idE`, `ver` (token version), `jti`.
- **Xác thực request**: `CustomJwtDecoder` kiểm tra chữ ký, trạng thái blacklist (`invalidate_token`), `status`, `tokenVersion` → cho phép thu hồi token tức thì.
- **Phân quyền**: kiểm tra permission ở tầng service/controller (`RequiredPermission`/guard). `PermissionCatalog` là nguồn chuẩn hoá tên quyền (canonical + alias legacy); `ALL` là quyền đặc quyền.
- **Self-scope**: các thao tác nhạy cảm giới hạn theo chính nhân viên đang đăng nhập (`scopedEmployeeId` / `SelfAccessGuard`), fail-closed khi thiếu principal.
- **Bảo vệ endpoint nhạy cảm**: rate limit đăng nhập 10 req/phút/IP (in-memory).
- **Mật khẩu/secret**: mật khẩu băm BCrypt; secrets cấu hình qua biến môi trường (`.env`), không hardcode.
- **CORS**: giới hạn theo `app.public-url`.
- **Công thức lương**: `SalaryFormulaEvaluator` dùng parser tự viết (không dùng ScriptEngine/SpEL) để tránh RCE từ dữ liệu công thức.

## 8. Tích hợp & hạ tầng

- **MySQL 8**: lưu trữ chính. Kết nối cấu hình qua `DB_URL/DB_USERNAME/DB_PASSWORD`.
- **Flyway**: quản lý migration; hiện tại baseline `V1`, `JPA_DDL_AUTO` mặc định `update` (chuyển `validate` sau khi ổn định schema).
- **SMTP Mail**: gửi email (ví dụ đặt lại mật khẩu/thông báo).
- **Cloudinary**: lưu trữ file/media upload.
- **WebSocket**: đẩy thông báo realtime; client gửi `Authorization: Bearer <token>` khi CONNECT và subscribe `/user/queue/notifications`.
- **Actuator**: health/info cho giám sát (`/actuator/health`).

## 9. Cấu hình & chạy hệ thống

### Biến môi trường bắt buộc

`DB_PASSWORD`, `JWT_SIGNER_KEY`, `MAIL_USERNAME`, `MAIL_PASSWORD`,
`CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET`.

Các biến quan trọng khác: `DB_URL`, `DB_USERNAME`, `APP_PUBLIC_URL`, `JPA_DDL_AUTO`, `FLYWAY_ENABLED`, `SEED_*`, `ADMIN_*`. Xem mẫu tại `application-example.yml` và `.env.example`.

### Chạy local

```bash
# 1. Chuẩn bị env
cp .env.example .env   # điền giá trị thật

# 2. Chạy ứng dụng
./mvnw spring-boot:run
```

### Chạy bằng Docker Compose

```bash
docker compose up --build
```

`docker-compose.yml` khởi chạy MySQL 8 + backend; backend đọc cấu hình từ `.env`.

### Endpoint vận hành

- Swagger UI: `http://localhost:2003/swagger-ui.html`
- OpenAPI: `http://localhost:2003/api-docs`
- Health: `http://localhost:2003/actuator/health`

## 10. Kiểm thử

```bash
./mvnw test
```

- Test chạy với profile `test`, dùng H2 in-memory (`src/test/resources/application-test.yml`), **không cần MySQL thật**.
- Có test bao phủ API contract, payroll/formula, reset-password và các luồng nghiệp vụ chính.

## 11. Tài liệu liên quan trong `docs/`

| Tài liệu | Nội dung |
|---|---|
| `docs/ARCHITECTURE.md` | Bản đồ kiến trúc, luồng auth, nợ kỹ thuật |
| `docs/API_DEPRECATION.md` | Ánh xạ API cũ -> `/api/hrm/*` và quy tắc gỡ |
| `docs/TABLE_USAGE.md` | Bảng đang dùng / song song / legacy có thể drop |
| `docs/RUNBOOK.md` | Vận hành, backup/restore, xoay secret, sự cố thường gặp |
| `docs/sql/hrm_schema.sql` | Schema SQL tham chiếu |
| `docs/sql/drop_legacy_tables.sql` | Script drop bảng legacy (chỉ chạy sau backup) |
