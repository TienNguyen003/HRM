package com.hrm.repository.hrm;

import com.hrm.Entity.hrm.HrmPayrollRun;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface HrmPayrollRunRepository extends JpaRepository<HrmPayrollRun, String>, JpaSpecificationExecutor<HrmPayrollRun> {
}
