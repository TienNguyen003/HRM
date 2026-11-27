# API cũ đang bị thay thế bởi `/api/hrm/*`

Trạng thái: **deprecated nhưng vẫn hoạt động**. Không xoá đột ngột. FE nên chuyển dần theo bảng dưới đây.
Sau khi FE chuyển xong, các controller này sẽ bị gỡ trong một release có thông báo trước.

| Chức năng | API cũ (deprecated) | API chuẩn `/api/hrm/*` |
|---|---|---|
| Thông báo | `/api/notifications/*` | `/api/hrm/notifications/*` |
| Dashboard | `/api/dashboard/stats` | `/api/hrm/dashboard/overview` |
| Báo cáo | `/api/reports` | `/api/hrm/reports/overview` |
| Chấm công | `/api/checks/*` | `/api/hrm/attendance/*` |
| Nghỉ phép | `/api/day_off_letter/*` | `/api/hrm/leave/requests/*` |
| Lương tĩnh/động | `/api/salary_static_values/*`, `/api/salary_dynamic_values/*` | `/api/hrm/payroll-table`, `/api/hrm/payroll-runs/*` |
| Phiếu lương | `/api/salary_tables/*` | `/api/hrm/payslips/*` |
| Tài liệu NV | `/api/documents/*` | `/api/hrm/employees/{id}/documents` |
| Tăng ca | `/api/extra_requests/overtime` | `/api/hrm/overtime/*` |
| Tuyển dụng | `/api/job_postings/*`, `/api/check-cv/*` | `/api/hrm/recruitment/*` |
| Ca làm | `/api/shift` | `/api/hrm/shift-schedules`, `/api/hrm/rosters` |

## Khác biệt quan trọng FE cần lưu ý

- Module HRM dùng permission domain-action (`EMP_VIEW`, `PAYROLL_VIEW`...), module cũ dùng alias legacy (`USER_VIEW`, `SALA_VIEW`...).
  `PermissionCatalog` chuẩn hoá hai chiều, nhưng role nên được cấp theo tên canonical.
- Response list module HRM **không còn `allItems`** (từ P1-7); dùng `items` + `total` + `totalPages`.
- WebSocket thông báo: subscribe `/user/queue/notifications` và gửi `Authorization: Bearer <token>` trong lệnh CONNECT (từ P1-11).

## Nguyên tắc khi gỡ

1. Đợi FE chuyển xong và theo dõi access log ít nhất 2 tuần không còn call vào API cũ.
2. Gỡ theo từng nhóm, mỗi lần một release, kèm migration guide.
3. Không xoá bảng DB cũ khi chưa backup (xem `docs/TABLE_USAGE.md` mục 3).
