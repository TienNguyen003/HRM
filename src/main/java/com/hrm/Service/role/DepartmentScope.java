package com.hrm.Service.role;

import com.hrm.Entity.office.Department;
import com.hrm.Entity.user.Employee;
import com.hrm.repository.user.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.stream.Collectors;

/**
 * Phân quyền xem nhân viên theo phòng ban cho trưởng phòng (role QUẢN LÝ).
 *
 * <p>Hiện {@code EMP_VIEW}/{@code USER_VIEW} cho phép xem toàn hệ thống. Tài khoản trưởng phòng
 * (role {@code QUẢN LÝ}, không có quyền super {@code ALL}) chỉ được xem nhân viên trong phòng ban
 * của chính mình (cộng thêm chính mình). {@code ADMIN}/{@code ALL} vẫn xem toàn hệ thống.
 */
@Component
@RequiredArgsConstructor
public class DepartmentScope {

    /** Role trưởng phòng trong hệ thống (không phải một permission). */
    public static final String MANAGER_ROLE = "ROLE_QUẢN_LÝ";

    final EmployeeRepository employeeRepository;
    final com.hrm.repository.user.UserRepository userRepository;

    /** Có quyền super (ALL) hay không. */
    public boolean isSuper() {
        return authorities().contains(PermissionCatalog.SUPER);
    }

    /** Là trưởng phòng (role QUẢN LÝ) và không phải super. */
    public boolean isManagerScoped() {
        return !isSuper() && authorities().contains(MANAGER_ROLE);
    }

    /** id DB nhân viên đang đăng nhập (claim idE), null nếu không có. */
    public Integer currentEmployeeId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) return null;
        Jwt jwt = null;
        if (auth instanceof Jwt j) jwt = j;
        else if (auth instanceof org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken t) jwt = t.getToken();
        else if (auth.getPrincipal() instanceof Jwt p) jwt = p;
        if (jwt != null) {
            Object claim = jwt.getClaim("idE");
            if (claim instanceof Number n) return n.intValue();
            if (claim != null) {
                try { return Integer.parseInt(String.valueOf(claim)); }
                catch (NumberFormatException ignored) { /* noop */ }
            }
        }
        // fallback: map authentication name -> user -> employee
        String name = auth.getName();
        if (name != null && !"anonymousUser".equals(name)) {
            return userRepository.findByUsername(name)
                    .map(com.hrm.Entity.user.User::getEmployee)
                    .map(Employee::getId)
                    .orElse(null);
        }
        return null;
    }

    /** id phòng ban của người đang đăng nhập, null nếu không có. */
    public Integer currentDepartmentId() {
        Integer id = currentEmployeeId();
        if (id == null) return null;
        return employeeRepository.findById(id)
                .map(Employee::getDepartment)
                .map(Department::getId)
                .orElse(null);
    }

    /** Phòng ban của một nhân viên (id DB), null nếu không có. */
    public Integer departmentIdOf(Integer employeeId) {
        if (employeeId == null) return null;
        return employeeRepository.findById(employeeId)
                .map(Employee::getDepartment)
                .map(Department::getId)
                .orElse(null);
    }

    public Integer departmentIdOf(Employee e) {
        return e == null || e.getDepartment() == null ? null : e.getDepartment().getId();
    }

    /** Trưởng phòng chỉ xem nhân viên cùng phòng; luôn cho phép xem chính mình. */
    public boolean canReadEmployee(Employee employee) {
        if (employee == null) return false;
        if (isSuper()) return true;
        Integer me = currentEmployeeId();
        if (me != null && me == employee.getId()) return true;
        if (!isManagerScoped()) return true; // không áp dụng scoping cho role khác; giữ hành vi hiện có
        Integer myDept = currentDepartmentId();
        return myDept != null && myDept.equals(departmentIdOf(employee));
    }

    private Set<String> authorities() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getAuthorities() == null) return Set.of();
        return auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .map(PermissionCatalog::canonical)
                .collect(Collectors.toSet());
    }
}
