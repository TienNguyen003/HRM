package com.hrm.Service.user;

import com.hrm.Entity.office.Department;
import com.hrm.Entity.user.Employee;
import com.hrm.Entity.wage.Formula;
import com.hrm.Exception.AppException;
import com.hrm.Exception.ErrorCode;
import com.hrm.Mapper.user.EmployeeMapper;
import com.hrm.dto.request.user.employee.EmployeeRequest;
import com.hrm.dto.response.user.EmployeeRespone;
import com.hrm.repository.office.DepartmentRepository;
import com.hrm.repository.user.EmployeeRepository;
import com.hrm.repository.user.UserRepository;
import com.hrm.repository.wage.FormulaRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class EmployeeService {
    EmployeeMapper employeeMapper;
    EmployeeRepository employeeRepository;
    DepartmentRepository departmentRepository;
    UserRepository userRepository;
    FormulaRepository formulaRepository;
    com.hrm.Service.role.DepartmentScope departmentScope;

    // thêm danh sách
    public EmployeeRespone createB(EmployeeRequest request, String username) {
        if(userRepository.existsByUsername(username))
            throw new AppException(ErrorCode.USERNAME_EXISTED);

        Employee employee = employeeMapper.toEmployee(request);
        Department department = departmentRepository.findById(request.getDepartmentId())
                .orElseThrow(() -> new AppException(ErrorCode.DEPARTMENT_NOT_EXISTED));
        Formula formula = formulaRepository.findById(request.getFormulaId())
                .orElseThrow(() -> new AppException(ErrorCode.FORMULA_NOT_EXISTED));

        employee.setDepartment(department);
        employee.setFormula(formula);
        employee.setJoinedDateIso(request.getJoined_date());

        return employeeMapper.toEmployeeRespone(employeeRepository.save(employee));
    }

    // cập nhật
    public EmployeeRespone updateB(int employeeId, EmployeeRequest request) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new AppException(ErrorCode.EMPLOYEE_NOT_EXISTED));

        employeeMapper.updateEmployee(employee, request);
        Department department = departmentRepository.findById(request.getDepartmentId())
                .orElseThrow(() -> new AppException(ErrorCode.DEPARTMENT_NOT_EXISTED));
        Formula formula = formulaRepository.findById(request.getFormulaId())
                .orElseThrow(() -> new AppException(ErrorCode.FORMULA_NOT_EXISTED));

        employee.setDepartment(department);
        employee.setFormula(formula);
        employee.setJoinedDateIso(request.getJoined_date());

        return employeeMapper.toEmployeeRespone(employeeRepository.save(employee));
    }

    // lấy ra tất cả
    public List<EmployeeRespone> getAllB(int pageNumber, int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber - 1, pageSize);
        if (departmentScope.isManagerScoped()) {
            Integer myDept = departmentScope.currentDepartmentId();
            java.util.List<Employee> scoped = employeeRepository.findAll().stream()
                    .filter(e -> myDept != null && myDept.equals(departmentScope.departmentIdOf(e)))
                    .toList();
            int from = Math.max(0, (pageNumber - 1) * pageSize);
            if (from >= scoped.size()) return java.util.List.of();
            return scoped.subList(from, Math.min(from + pageSize, scoped.size()))
                    .stream().map(employeeMapper::toEmployeeRespone).toList();
        }
        if (departmentScope.isEmployeeScoped()) {
            Integer me = departmentScope.currentEmployeeId();
            if (me == null || pageNumber > 1) return java.util.List.of();
            return employeeRepository.findById(me)
                    .map(employeeMapper::toEmployeeRespone)
                    .map(java.util.List::of)
                    .orElse(java.util.List.of());
        }
        return employeeRepository.findAll(pageable)
                .stream().map(employeeMapper::toEmployeeRespone).toList();
    }

    // lấy theo id
    public EmployeeRespone getById(int id) {
        Employee emp = employeeRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.EMPLOYEE_NOT_EXISTED));
        if (!departmentScope.canReadEmployee(emp))
            throw new AppException(ErrorCode.UNAUTHORIZED);
        return employeeMapper.toEmployeeRespone(emp);
    }

    // xóa
    public void deleteB(int id) {
        employeeRepository.deleteById(id);
    }

}
