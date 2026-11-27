# Runbook vận hành HRM Backend

## 1. Lần đầu deploy / xoay secrets

1. Sinh khóa JWT mới: `openssl rand -hex 64` -> `JWT_SIGNER_KEY` (đổi key làm token cũ invalid, bắt user đăng nhập lại).
2. Xoay DB root password, Gmail app password, Cloudinary API key/secret.
3. Cập nhật `.env` trên server (KHÔNG commit file này).
4. Nếu DB trống và cần admin: `SEED_ADMIN_ENABLED=true`, `ADMIN_PASSWORD=<mạnh>`, start app, sau đó đặt lại `false`.

> Secrets từng nằm trong git history (các commit cũ `2fcf144`, `00cf9cd`, `cb8039b`).
> Đã chuyển sang env, nhưng history vẫn cần dọn bởi người quản trị repo (xem hướng dẫn trong báo cáo audit).

## 2. Backup & restore

```bash
mysqldump -h <host> -P 3306 -u root -p hrm > hrm_$(date +%F).sql
mysql -h <host> -P 3306 -u root -p hrm < hrm_YYYY-MM-DD.sql
```

Luôn backup trước khi chạy migration, drop bảng cũ, hoặc đổi `JPA_DDL_AUTO`.

## 3. Schema & Flyway

- `JPA_DDL_AUTO=update`: dùng trong lần đầu/lúc baseline để Hibernate bắt kịp schema hiện có.
- Sau khi đối chiếu xong: `JPA_DDL_AUTO=validate` để app fail-fast khi entity lệch DB.
- `FLYWAY_ENABLED=true`: `V1__baseline.sql` chỉ đánh dấu baseline, KHÔNG tạo/sửa bảng.
- Các migration tiếp theo (`V2__...`) phải được review + backup trước khi apply.

## 4. Theo dõi

- Health: `GET /actuator/health` (port 2003).
- Mọi response có header `X-Request-Id`; log có `[requestId]` để correlate.
- Đăng nhập bị giới hạn 10 lần/phút/IP (`RateLimitFilter`, trả 429). Multi-instance cần thay bằng Redis.

## 5. Sự cố thường gặp

| Triệu chứng | Nguyên nhân | Xử lý |
|---|---|---|
| `Context start failed: missing DB_PASSWORD` | Thiếu env | Điền `.env`, restart |
| `No qualifying bean ... String` | @Value trên field final | Đánh dấu `@NonFinal` (mẫu: `AuthenticationService`) |
| 401 trên mọi API | JWT key đổi | User đăng nhập lại |
| 403 dù đã đăng nhập | Thiếu permission canonical | Gán permission `ALL` hoặc permission domain-action tương ứng |
| Payroll chậm | Dữ liệu lương lớn | Đã batch query (P1-8); nếu vẫn chậm, chia theo department |

## 6. WebSocket

Client phải gửi `Authorization: Bearer <token>` trong lệnh STOMP CONNECT và subscribe
`/user/queue/notifications`. Broadcast `/topic/notifications` đã bị loại bỏ.
