package com.hrm.Service.report;

import com.hrm.Entity.wage.Payroll;
import com.hrm.dto.response.report.AttendanceReport;
import com.hrm.dto.response.report.LeaveReport;
import com.hrm.dto.response.report.PayrollReport;
import com.hrm.dto.response.report.SummaryReport;
import com.hrm.Entity.hrm.HrmLeaveRequest;
import com.hrm.repository.hrm.HrmLeaveRequestRepository;
import com.hrm.repository.job.JobPostingRepository;
import com.hrm.repository.timekeeping.TimeRepository;
import com.hrm.repository.user.EmployeeRepository;
import com.hrm.repository.wage.PayrollRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ReportService {
    EmployeeRepository employeeRepository;
    TimeRepository timeRepository;
    HrmLeaveRequestRepository leaveRequestRepository;
    PayrollRepository payrollRepository;
    JobPostingRepository jobPostingRepository;
    com.hrm.Service.role.DepartmentScope departmentScope;

    static final int LEAVE_PENDING = 0;
    static final int LEAVE_APPROVED = 1;
    static final int LEAVE_REJECTED = 2;
    static final int JOB_OPENING = 0;

    // báo cáo lương: tổng lương, số nhân viên, lương trung bình
    public PayrollReport generatePayroll() {
        List<Payroll> payrolls = payrollRepository.findAll();
        long totalEmployees;
        if (departmentScope.isManagerScoped()) {
            Integer myDept = departmentScope.currentDepartmentId();
            payrolls = payrolls.stream().filter(p -> myDept != null && p.getEmployee() != null
                    && myDept.equals(departmentScope.departmentIdOf(p.getEmployee()))).toList();
            totalEmployees = employeeRepository.findAll().stream()
                    .filter(e -> myDept != null && myDept.equals(departmentScope.departmentIdOf(e))).count();
        } else {
            totalEmployees = employeeRepository.count();
        }
        double totalPayroll = payrolls.stream()
                .mapToDouble(payroll -> parseNumber(payroll.getTotalSalary()))
                .sum();

        return PayrollReport.builder()
                .title("Báo cáo lương")
                .totalEmployees(totalEmployees)
                .totalPayroll(totalPayroll)
                .averageSalary(totalEmployees == 0 ? 0 : totalPayroll / totalEmployees)
                .generatedAt(now())
                .build();
    }

    // báo cáo chấm công: tổng lượt chấm công, số nhân viên có mặt hôm nay
    public AttendanceReport generateAttendance() {
        String today = LocalDate.now().toString();
        long totalEmployees = employeeRepository.count();
        int presentToday = timeRepository.countByDate(today);

        return AttendanceReport.builder()
                .title("Báo cáo chấm công")
                .totalAttendanceTimes(timeRepository.count())
                .presentToday(presentToday)
                .absentToday(Math.max(totalEmployees - presentToday, 0))
                .generatedAt(now())
                .build();
    }

    // báo cáo nghỉ phép: tổng đơn, số đơn theo trạng thái, tổng ngày nghỉ đã duyệt
    public LeaveReport generateLeave() {
        double totalLeaveDays = leaveRequestRepository.findAll().stream()
                .filter(leave -> "Approved".equals(leave.getStatus()))
                .mapToDouble(HrmLeaveRequest::getDays)
                .sum();

        return LeaveReport.builder()
                .title("Báo cáo nghỉ phép")
                .totalLeaves(leaveRequestRepository.count())
                .pendingLeaves(leaveRequestRepository.countByStatus("Pending"))
                .approvedLeaves(leaveRequestRepository.countByStatus("Approved"))
                .rejectedLeaves(leaveRequestRepository.countByStatus("Rejected"))
                .totalLeaveDays(totalLeaveDays)
                .generatedAt(now())
                .build();
    }

    // báo cáo tổng hợp tất cả chỉ số
    public SummaryReport generateSummary() {
        Map<String, Object> statistics = new LinkedHashMap<>();
        statistics.put("payroll", generatePayroll());
        statistics.put("attendance", generateAttendance());
        statistics.put("leave", generateLeave());
        statistics.put("openJobPostings", jobPostingRepository.countByStatus(JOB_OPENING));

        return SummaryReport.builder()
                .title("Báo cáo tổng hợp")
                .generatedAt(now())
                .statistics(statistics)
                .build();
    }

    private String now() {
        return String.valueOf(LocalDateTime.now());
    }

    private double parseNumber(String value) {
        if (value == null || value.isBlank()) return 0;
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
