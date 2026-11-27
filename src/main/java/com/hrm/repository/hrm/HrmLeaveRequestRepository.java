package com.hrm.repository.hrm;

import com.hrm.Entity.hrm.HrmLeaveRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface HrmLeaveRequestRepository extends JpaRepository<HrmLeaveRequest, String>, JpaSpecificationExecutor<HrmLeaveRequest> {
    List<HrmLeaveRequest> findAllByEmployee_Id(Integer employeeId);

    List<HrmLeaveRequest> findAllByEmployee_IdIn(List<Integer> employeeIds);

    void deleteAllByEmployee_Id(Integer employeeId);

    java.util.Optional<HrmLeaveRequest> findByLegacyId(int legacyId);

    long countByStatus(String status);
}
