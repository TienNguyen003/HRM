-- ============================================================
-- Dọn bảng legacy SAU KHI đã backup và xác nhận migration thành công.
-- KHÔNG chạy script này trên production khi chưa có backup.
-- Nguồn: docs/TABLE_USAGE.md mục 3 (kiểm tra bằng code ngày 25/11/2026).
-- ============================================================

-- 0) BACKUP BẮT BUỘC (chạy riêng, thay host/port/user cho đúng):
-- mysqldump -h <host> -P 3306 -u root -p --databases hrm > hrm_backup_$(date +%F).sql

-- 1) Kiểm tra số dòng còn lại trước khi drop (phải là 0 hoặc đã được import):
SELECT 'hrm_employee' AS tbl, COUNT(*) AS rows_left FROM hrm_employee
UNION ALL SELECT 'application_leave', COUNT(*) FROM application_leave
UNION ALL SELECT 'hrm_shift_schedule', COUNT(*) FROM hrm_shift_schedule
UNION ALL SELECT 'attendance', COUNT(*) FROM attendance;

-- 2) Chỉ chạy các DROP dưới đây sau khi đã đọc kết quả ở bước 1 và có backup.
--    Hibernate ddl-auto=update Không tự tạo lại các bảng này vì entity đã bị xóa.
DROP TABLE IF EXISTS hrm_employee;
DROP TABLE IF EXISTS application_leave;
DROP TABLE IF EXISTS hrm_shift_schedule;
DROP TABLE IF EXISTS attendance;

-- 3) Ghi nhận vào changelog vận hành (xem docs/RUNBOOK.md mục 3).
