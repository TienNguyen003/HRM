package com.hrm.Service.wage;

import com.hrm.Entity.PageCustom;
import com.hrm.Entity.user.Bank;
import com.hrm.Entity.user.Employee;
import com.hrm.Entity.wage.Payroll;
import com.hrm.Exception.AppException;
import com.hrm.Exception.ErrorCode;
import com.hrm.Mapper.wage.PayRollMapper;
import com.hrm.Service.EmailService;
import com.hrm.dto.request.wage.payroll.PayrollEmailRequest;
import com.hrm.dto.request.wage.payroll.PayrollRequest;
import com.hrm.dto.request.wage.payroll.PayrollSttRequest;
import com.hrm.dto.response.wage.PayrollRespone;
import com.hrm.repository.user.BankRepository;
import com.hrm.repository.user.EmployeeRepository;
import com.hrm.repository.wage.PayrollRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PayrollService {
    EmailService emailService;
    PayrollRepository payrollRepository;
    PayRollMapper payRollMapper;
    EmployeeRepository employeeRepository;
    BankRepository bankRepository;
    com.hrm.Service.role.DepartmentScope departmentScope;

    // thêm danh sách
    public PayrollRespone create(PayrollRequest request){
        Employee employee = employeeRepository.findById(request.getEmployeeId())
                .orElseThrow(() -> new AppException(ErrorCode.EMPLOYEE_NOT_EXISTED));
        Bank bank = bankRepository.findById(request.getBankId())
                .orElseThrow(() -> new AppException(ErrorCode.BANK_NOT_EXISTED));
        if(payrollRepository.existsByEmployeeAndTime(request.getEmployeeId(), request.getTime()))
            throw new AppException(ErrorCode.PAYROLL_EMPLOYEE_EXISTED);

        Payroll payroll = payRollMapper.toPayRoll(request);
        payroll.setBank(bank);
        payroll.setEmployee(employee);

        return payRollMapper.toPayRollRespone(payrollRepository.save(payroll));
    }

    // cập nhật
    public PayrollRespone update(int payrollId, PayrollRequest request){
        Payroll payroll = payrollRepository.findById(payrollId)
                .orElseThrow(() -> new AppException(ErrorCode.WAGE_NOT_EXISTED));

        payRollMapper.updatePayRoll(payroll, request);

        return payRollMapper.toPayRollRespone(payrollRepository.save(payroll));
    }

    // cập nhật stt
    public String updateStt(List<PayrollSttRequest> request){
        List<Payroll> payrolls = new ArrayList<>();

        for (PayrollSttRequest requet : request) {
            Payroll payroll = payrollRepository.findById(requet.getId())
                    .orElseThrow(() -> new AppException(ErrorCode.WAGE_NOT_EXISTED));
            if (payroll.getStatus() != 0)
                throw new AppException(ErrorCode.HRM_INVALID_REQUEST, "Bảng lương này đã được xử lý.");

            payroll.setStatus(1);
            payrolls.add(payroll);
        }
        payrollRepository.saveAll(payrolls);

        return "Update success";
    }

    // cập nhật stt
    public String sendEmail(List<PayrollEmailRequest> request){
        List<Payroll> payrolls = new ArrayList<>();

        for (PayrollEmailRequest requet : request) {
            emailService.sendNotificationSalary(requet.getEmail(), requet.getContent(), "Thông báo lương");
        }

        return "Send success";
    }

    // lấy ra tất cả
    public List<PayrollRespone> getAllPayroll(){
        return payrollRepository.findAll()
                .stream().filter(this::inMyDepartment).map(payRollMapper::toPayRollRespone).toList();
    }

    // lấy theo id
    public PayrollRespone getPayroll(int wageIdEmployee){
        Payroll payroll = payrollRepository.findById(wageIdEmployee)
                .orElseThrow(() -> new AppException(ErrorCode.WAGE_NOT_EXISTED));
        if (!inMyDepartment(payroll)) throw new AppException(ErrorCode.UNAUTHORIZED);
        return payRollMapper.toPayRollRespone(payroll);
    }

    // tìm kiếm
    public List<PayrollRespone> searchAll(int pageNumber, int pageSize, String name, String time, Integer status, Integer id){
        Pageable pageable = PageRequest.of(pageNumber - 1, pageSize);
        return payrollRepository.findByNameAndTime(name, time, status, pageable, id)
                .stream().map(payRollMapper::toPayRollRespone).toList();
    }
    public PageCustom getPagination(int pageNumber, int pageSize, String name, String time, Integer status, Integer id){
        Pageable pageable = PageRequest.of(pageNumber - 1, pageSize);
        Page<Payroll> page = payrollRepository.findByNameAndTime(name, time, status, pageable, id);
        return PageCustom.builder()
                .totalPages(String.valueOf(page.getTotalPages()))
                .totalItems(String.valueOf(page.getTotalElements()))
                .totalItemsPerPage(String.valueOf(page.getNumberOfElements()))
                .currentPage(String.valueOf(pageNumber))
                .build();
    }

    // xóa
    public void deletPayroll(int payrollId){
        payrollRepository.deleteById(payrollId);
    }

    private boolean inMyDepartment(Payroll payroll) {
        if (!departmentScope.isManagerScoped()) return true;
        if (payroll == null) return false;
        Integer myDept = departmentScope.currentDepartmentId();
        if (myDept != null && payroll.getEmployee() != null
                && myDept.equals(departmentScope.departmentIdOf(payroll.getEmployee()))) return true;
        Integer me = departmentScope.currentEmployeeId();
        return me != null && payroll.getEmployee() != null && me == payroll.getEmployee().getId();
    }

}
