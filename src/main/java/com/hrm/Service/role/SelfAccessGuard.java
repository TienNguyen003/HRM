package com.hrm.Service.role;

import com.hrm.Controller.RequiredPermission;
import com.hrm.Entity.user.User;
import com.hrm.Exception.AppException;
import com.hrm.Exception.ErrorCode;
import com.hrm.repository.user.UserRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

/**
 * Kiểm tra quyền truy cập dữ liệu theo chủ thể (self-scope) cho module API cũ.
 *
 * Một endpoint được phép đọc dữ liệu của người khác khi user có permission quản lý
 * (vd SALA_VIEW). Ngược lại, chỉ được đọc dữ liệu của chính mình, xác định qua
 * {@code User.employee.id} hoặc claim {@code idE} trong JWT.
 */
@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class SelfAccessGuard {
    RequiredPermission requiredPermission;
    UserRepository userRepository;
    com.hrm.repository.user.EmployeeRepository employeeRepository;
    DepartmentScope departmentScope;

    /** Cho phép nếu có fullPermission, hoặc employeeId là của chính người đăng nhập. */
    public void requireEmployee(int employeeId, String fullPermission) {
        if (requiredPermission.checkPermission(fullPermission)) return;
        Integer mine = currentEmployeeId();
        if (mine != null && mine == employeeId) return;
        throw new AppException(ErrorCode.UNAUTHORIZED);
    }

    /** Cho phép nếu có fullPermission, hoặc userId là của chính người đăng nhập. */
    public void requireUser(String userId, String fullPermission) {
        if (requiredPermission.checkPermission(fullPermission)) return;
        String mine = currentUserId();
        if (mine != null && mine.equals(userId)) return;
        throw new AppException(ErrorCode.UNAUTHORIZED);
    }

    /** Dùng trong SpEL: có quyền quản lý hoặc đang truy cập dữ liệu của chính mình. */
    public boolean canReadEmployee(int employeeId, String fullPermission) {
        if (requiredPermission.checkPermission(fullPermission)) {
            if (departmentScope.isManagerScoped()) {
                com.hrm.Entity.user.Employee target = employeeRepository.findById(employeeId).orElse(null);
                return departmentScope.canReadEmployee(target);
            }
            return true;
        }
        Integer mine = currentEmployeeId();
        return mine != null && mine == employeeId;
    }

    public boolean canReadUser(String userId, String fullPermission) {
        if (requiredPermission.checkPermission(fullPermission)) return true;
        String mine = currentUserId();
        return mine != null && mine.equals(userId);
    }

    public boolean isSelfEmployee(int employeeId) {
        Integer mine = currentEmployeeId();
        return mine != null && mine == employeeId;
    }

    public boolean isSelfUser(String userId) {
        String mine = currentUserId();
        return mine != null && mine.equals(userId);
    }

    public Integer currentEmployeeId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) return null;
        if (auth instanceof Jwt jwt) {
            Object claim = jwt.getClaim("idE");
            if (claim instanceof Number n) return n.intValue();
            if (claim != null) {
                try { return Integer.valueOf(String.valueOf(claim)); }
                catch (NumberFormatException ignored) { /* fallback xuống DB */ }
            }
        }
        User user = currentUser();
        return user != null && user.getEmployee() != null ? user.getEmployee().getId() : null;
    }

    public String currentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) return null;
        if (auth instanceof Jwt jwt) return jwt.getClaimAsString("id");
        User user = currentUser();
        return user != null ? user.getId() : null;
    }

    private User currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getName() == null || "anonymousUser".equals(auth.getName())) return null;
        return userRepository.findByUsername(auth.getName()).orElse(null);
    }
}
