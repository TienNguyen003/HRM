package com.hrm.repository.user;

import com.hrm.Entity.user.Employee;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface EmployeeRepository extends JpaRepository<Employee, Integer>, JpaSpecificationExecutor<Employee> {
    Page<Employee> findAll(Pageable pageable);

    java.util.Optional<Employee> findByEmployeeCode(String employeeCode);

    boolean existsByEmployeeCode(String employeeCode);

    java.util.List<Employee> findByDepartment_Name(String departmentName);

    java.util.List<Employee> findByOffice_Name(String officeName);
}
