package com.hrm.repository.hrm;

import com.hrm.Entity.hrm.HrmOnboardingTask;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface HrmOnboardingTaskRepository extends JpaRepository<HrmOnboardingTask, String>, JpaSpecificationExecutor<HrmOnboardingTask> {
    List<HrmOnboardingTask> findAllByEmployee_Id(Integer employeeId);
}
