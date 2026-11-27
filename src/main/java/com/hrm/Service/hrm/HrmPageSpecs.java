package com.hrm.Service.hrm;

import com.hrm.Entity.hrm.*;
import com.hrm.Entity.user.Employee;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.domain.Sort;

import java.util.function.Function;

/**
 * Specification dùng chung để đẩy filter/sort/paging của module HRM xuống DB.
 * Thay thế kiểu findAll() + lọc trong Java ở HrmService.
 */
public final class HrmPageSpecs {
    private HrmPageSpecs() {}

    private static <T> Specification<T> eq(String field, Object value) {
        return (root, query, cb) -> value == null || String.valueOf(value).isBlank()
                ? cb.conjunction()
                : cb.equal(root.get(field), value);
    }

    private static <T> Specification<T> like(String field, String value) {
        return (root, query, cb) -> value == null || value.isBlank()
                ? cb.conjunction()
                : cb.like(cb.lower(root.get(field)), "%" + value.toLowerCase() + "%");
    }

    /** employeeId có thể là EMP-xxxxx (employeeCode) hoặc id số (module cũ). */
    private static <T> Specification<T> employee(String value) {
        return (root, query, cb) -> {
            if (value == null || value.isBlank()) return cb.conjunction();
            var employee = root.get("employee");
            var byCode = cb.equal(employee.get("employeeCode"), value);
            if (value.matches("\\d+")) {
                try {
                    return cb.or(byCode, cb.equal(employee.get("id"), Integer.parseInt(value)));
                } catch (NumberFormatException ignored) { /* giữ byCode */ }
            }
            return byCode;
        };
    }

    /** Entity có cột employeeId dạng String (EMP-xxxxx) thay vì quan hệ ManyToOne. */
    private static <T> Specification<T> employeeString(String value) {
        return eq("employeeId", value);
    }

    public static Specification<Employee> employeeDirectory(String search, String department, String status,
                                                             String position, String employmentType, String location) {
        return Specification.allOf(
                eq("departmentName", department), eq("status", status), eq("position", position),
                eq("employmentType", employmentType), eq("location", location),
                (root, query, cb) -> {
                    if (search == null || search.isBlank()) return cb.conjunction();
                    String q = "%" + search.toLowerCase() + "%";
                    return cb.or(
                            cb.like(cb.lower(root.get("name")), q),
                            cb.like(cb.lower(root.get("employeeCode")), q),
                            cb.like(cb.lower(root.get("email")), q),
                            cb.like(cb.lower(root.get("position")), q),
                            cb.like(cb.lower(root.get("phone_number")), q));
                });
    }

    public static Specification<HrmAttendance> attendance(String date, String department,
                                                           String employeeId, String status) {
        return Specification.allOf(eq("date", date), eq("department", department),
                employee(employeeId), eq("status", status));
    }

    public static Specification<HrmLeaveRequest> leave(String search, String status,
                                                        String type, String employeeId) {
        return Specification.allOf(
                eq("status", status), eq("type", type), employee(employeeId),
                (root, query, cb) -> {
                    if (search == null || search.isBlank()) return cb.conjunction();
                    String q = "%" + search.toLowerCase() + "%";
                    return cb.or(cb.like(cb.lower(root.get("employeeName")), q),
                            cb.like(cb.lower(root.get("id")), q),
                            cb.like(cb.lower(root.get("reason")), q));
                });
    }

    public static Specification<HrmOvertimeRequest> overtime(String employeeId, String department, String status) {
        return Specification.allOf(employee(employeeId), eq("department", department), eq("status", status));
    }

    public static Specification<HrmPayrollRun> payrollRun(String month, String department, String status) {
        return Specification.allOf(eq("month", month), eq("department", department), eq("status", status));
    }

    public static Specification<HrmPayslip> payslip(String employeeId, String month) {
        return Specification.allOf(employee(employeeId), eq("month", month));
    }

    public static Specification<HrmHrRequest> hrRequest(String status, String employeeId) {
        return Specification.allOf(eq("status", status), employeeString(employeeId));
    }

    public static <T> Specification<T> task(String employeeId, String status) {
        return Specification.allOf(employee(employeeId), eq("status", status));
    }

    /** Chuyển sortDirection thành Sort an toàn (whitelist field do caller truyền). */
    public static Sort sort(String field, String direction, String defaultField) {
        String name = (field == null || field.isBlank()) ? defaultField : field;
        Sort.Direction dir = "desc".equalsIgnoreCase(direction) ? Sort.Direction.DESC : Sort.Direction.ASC;
        return Sort.by(dir, name);
    }

    /** Map HrmJson sang dạng dùng chung để tránh lặp code ở service. */
    public static <T> Function<T, java.util.Map<String, Object>> mapper() {
        return HrmJson::toMap;
    }
}
