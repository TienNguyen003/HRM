package com.hrm.repository.hrm;

import com.hrm.Entity.hrm.HrmOvertimeRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface HrmOvertimeRequestRepository extends JpaRepository<HrmOvertimeRequest, String>, JpaSpecificationExecutor<HrmOvertimeRequest> {
    List<HrmOvertimeRequest> findAllByEmployee_Id(Integer employeeId);

    List<HrmOvertimeRequest> findAllByEmployee_IdIn(List<Integer> employeeIds);
}
