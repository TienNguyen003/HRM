package com.hrm.repository.hrm;

import com.hrm.Entity.hrm.HrmPayslip;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface HrmPayslipRepository extends JpaRepository<HrmPayslip, String>, JpaSpecificationExecutor<HrmPayslip> {
    List<HrmPayslip> findAllByEmployee_Id(Integer employeeId);

    /** Batch load payslips cua mot thang (tranh N+1 khi xem bang luong). */
    List<HrmPayslip> findByMonth(String month);
}
