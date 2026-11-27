package com.hrm.repository.hrm;

import com.hrm.Entity.hrm.HrmHrRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface HrmHrRequestRepository extends JpaRepository<HrmHrRequest, String>, JpaSpecificationExecutor<HrmHrRequest> {
    List<HrmHrRequest> findAllByEmployeeId(String employeeId);
}
