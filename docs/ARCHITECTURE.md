# Bản đồ kiến trúc HRM Backend (đã kiểm chứng bằng code)

## 1. Tổng thể

```
HTTP client (FE / public career portal)
        |
        v
Spring Security filter chain
  - CORS (WebConfig, origin từ app.public-url)
  - RequestIdFilter (MDC + header X-Request-Id)
  - RateLimitFilter (chỉ /api/auth/token, 10 req/phút/IP)
  - JwtAuthenticationEntryPoint (401 JSON)
        |
        v
Controller layer
  - /api/hrm/*          -> HrmController (module chuẩn, ~80 endpoint)
  - /api/*              -> module cũ (đã @Deprecated, xem API_DEPRECATION.md)
  - /api/auth/*         -> AuthenticationController (public)
        |
        v
Service layer
  - HrmService (2.4k dòng — monolith, tách dần theo domain)
  - PayrollCalculationService + SalaryFormulaEvaluator
  - AuthenticationService / PasswordResetService / UserService / RoleGuard
  - NotificationService (module cũ) + HrmAuditService
        |
        v
Repository layer (58 JPA repositories)
  - Specification + Pageable cho list endpoint (P1-7)
  - batch query cho payroll (P1-8)
        |
        v
MySQL 8 / H2(test)  <-- Flyway baseline (V1) + Hibernate ddl-auto
```

## 2. Luồng xác thực & phân quyền

1. `POST /api/auth/token` -> `AuthenticationService.authentication()` -> JWT HS512
   chứa `scope` (role + permission canonical), `id`, `idE`, `ver`, `jti`.
2. Mọi request khác: `CustomJwtDecoder.decode()` goi `introspectResponse()` -> kiểm tra
   chữ ký, blacklist (`invalidate_token`), `status`, `tokenVersion`.
3. `RequiredPermission.checkPermission()` chuan hoa alias qua `PermissionCatalog`, `ALL` = super.
4._service-level self-scope: `HrmService.scopedEmployeeId/assertOwnEmployee/assertOwnRecord`
   va `SelfAccessGuard` (module cũ) — fail-closed khi không có principal.

## 3. Module chức năng

| Domain | Entity chính | Controller | Ghi chú |
|---|---|---|---|
| Nhân sự | `employee`, `hrm_*` | `HrmController`, `EmployeeController` | mot entity duyet nhat; hrmId = employeeCode |
| Chấm công | `hrm_attendance`, `time_keeping` | `HrmController`, `TimeController` | 2 he thong song song |
| Nghỉ phép | `hrm_leave_request`, `hrm_leave_balance`, `day_off_*` | `HrmController`, `LeaveController` | co state machine + chặn tự duyệt |
| Lương | `wage*`, `payroll`, `advance`, `formula`, `hrm_payroll_run`, `hrm_payslip` | `PayrollController`, `HrmController` | tinh theo công thức an toàn (parser tu viet) |
| Tuyển dụng | `job_posting`, `assessment`, `cv_assessment_score`, `hrm_candidate` | `CheckCVController`, `HrmController` | PDFBox 3 |
| Thông báo | `notification`, `hrm_notification` | `NotificationController`, `HrmController` | WebSocket per-user |
| Hệ thống | `user`, `role`, `permission`, `invalidate_token`, `password_reset_token`, `hrm_audit_log` | `AuthenticationController`, `UserController`, `RoleController` | token version + audit |

## 4. Điểm mạnh đã xác nhận

- JWT có `tokenVersion` + blacklist → thu hồi token tức thì.
- `PermissionCatalog` là nguồn chân lý duy nhất cho alias legacy ↔ canonical.
- `SalaryFormulaEvaluator` không dùng ScriptEngine/SpEL → không RCE từ DB.
- Seed idempotent (`HrmSeeder` theo sample-key, `ApplicationInitConfig` khong ghi de).
- 34 tests xanh, trong đó có API contract + payroll + formula + reset-password.

## 5. Nợ kiến trúc (theo thứ tự nên xử lý)

1. **HrmService là monolith** (2.4k dòng, ~80 method): tách thành
   `EmployeeQueryService`, `AttendanceService`, `LeaveWorkflowService`,
   `RecruitmentService`, `PayrollRunService`, `OrganizationService`, `NotificationQueryService`.
   Giai đoạn 1: tách query/read-only trước (rủi ro thấp), giữ nguyên controller.
   Giai đoạn 2: tách write workflow. Can thiệp khi working tree đã sạch.
2. **Hai hệ API / permission song song**: đã deprecated module cũ; gỡ dần theo
   `docs/API_DEPRECATION.md` sau khi FE chuyển xong.
3. **Hai bảng chấm công / thông báo song song**: gom về `hrm_*` khi FE sẵn sàng.
4. **Rate limit in-memory**: thay Redis khi chạy multi-instance.
5. **Schema do Flyway baseline mỏng**: viết V2+ sau khi đối chiếu entity ↔ DB,
   rồi chuyển `JPA_DDL_AUTO=validate`.
6. **Bảng legacy**: xem `docs/sql/drop_legacy_tables.sql` (chỉ chạy sau backup).

## 6. Quy ước khi thay đổi

- Không dùng `@Value` trên field final với `@RequiredArgsConstructor` + `@FieldDefaults(makeFinal=true)`:
  phải thêm `@NonFinal` (mẫu: `AuthenticationService`, `HrmService`).
- File `src/main/resources` bị git ignore: mọi cấu hình mới phải thêm vào
  `application-example.yml` để có bản tracked.
- Mọi thay đổi contract (code lỗi, `allItems`, websocket destination) ghi vào
  `docs/API_DEPRECATION.md` hoặc `docs/RUNBOOK.md`.
