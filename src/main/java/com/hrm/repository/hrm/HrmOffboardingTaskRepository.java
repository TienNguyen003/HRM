package com.hrm.repository.hrm;

import com.hrm.Entity.hrm.HrmOffboardingTask;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface HrmOffboardingTaskRepository extends JpaRepository<HrmOffboardingTask, String>, JpaSpecificationExecutor<HrmOffboardingTask> {
    List<HrmOffboardingTask> findAllByEmployee_Id(Integer employeeId);
}
