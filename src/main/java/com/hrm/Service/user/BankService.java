package com.hrm.Service.user;

import com.hrm.Entity.PageCustom;
import com.hrm.Entity.user.Bank;
import com.hrm.Entity.user.Employee;
import com.hrm.Exception.AppException;
import com.hrm.Exception.ErrorCode;
import com.hrm.Mapper.user.BankMapper;
import com.hrm.Service.role.DepartmentScope;
import com.hrm.dto.request.user.bank.BankRequest;
import com.hrm.dto.request.user.bank.BankUpdateRequest;
import com.hrm.dto.response.user.BankRespone;
import com.hrm.repository.user.BankRepository;
import com.hrm.repository.user.EmployeeRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class BankService {
    BankRepository bankRepository;
    BankMapper bankMapper;
    EmployeeRepository employeeRepository;
    DepartmentScope departmentScope;

    // thêm danh sách
    public BankRespone createB(BankRequest request) {
        if (bankRepository.existsByNameAndAccount(request.getNameBank(), request.getNumberBank()))
            throw new AppException(ErrorCode.BANK_EXISTED);
        Employee employee = employeeRepository.findById(request.getEmployeeId())
                .orElseThrow(() -> new AppException(ErrorCode.EMPLOYEE_NOT_EXISTED));
        Bank bank = bankMapper.toBank(request);
        bank.setEmployee(employee);

        return bankMapper.toBankRespone(bankRepository.save(bank));
    }

    // cập nhật
    public BankRespone updateB(int bankId, BankUpdateRequest request) {
        Bank bank = bankRepository.findById(bankId)
                .orElseThrow(() -> new AppException(ErrorCode.BANK_NOT_EXISTED));
        Employee employee = employeeRepository.findById(request.getEmployeeId())
                .orElseThrow(() -> new AppException(ErrorCode.EMPLOYEE_NOT_EXISTED));

        if(bank.getEmployee().getId() != (request.getEmployeeId())) bank.setEmployee(employee);
        else if (bankRepository.existsByNameAndAccount(request.getNameBank(), request.getNumberBank()))
            throw new AppException(ErrorCode.BANK_EXISTED);

        bankMapper.updateBankUp(bank, request);

        return bankMapper.toBankRespone(bankRepository.save(bank));
    }

    public String updateStt(int bankId, int status) {
        Bank bank = bankRepository.findById(bankId)
                .orElseThrow(() -> new AppException(ErrorCode.BANK_NOT_EXISTED));

        bank.setStatus(status);
        bankMapper.toBankRespone(bankRepository.save(bank));
        return "Update success";
    }

    // lấy ra tất cả
    public List<BankRespone> getAllB(int pageNumber, int pageSize) {
        Pageable pageable = PageRequest.of(pageNumber - 1, pageSize);
        if (departmentScope.isSuper()) {
            return bankRepository.findAll(pageable)
                    .stream().map(bankMapper::toBankRespone).toList();
        }
        List<Bank> scoped = bankRepository.findAll().stream()
                .filter(b -> departmentScope.canReadEmployee(b.getEmployee())).toList();
        int from = Math.max(0, (pageNumber - 1) * pageSize);
        if (from >= scoped.size()) return List.of();
        return scoped.subList(from, Math.min(from + pageSize, scoped.size()))
                .stream().map(bankMapper::toBankRespone).toList();
    }

    // lấy theo id
    public BankRespone getById(int id) {
        Bank bank = bankRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.BANK_NOT_EXISTED));
        if (!departmentScope.canReadEmployee(bank.getEmployee()))
            throw new AppException(ErrorCode.UNAUTHORIZED);
        return bankMapper.toBankRespone(bank);
    }

    // lấy theo id nhan vien
    public List<BankRespone> getByEmployeeId(int id) {
        Employee target = employeeRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.EMPLOYEE_NOT_EXISTED));
        if (!departmentScope.canReadEmployee(target))
            throw new AppException(ErrorCode.UNAUTHORIZED);
        return bankRepository.findBankByEmployeeId(id)
                .stream().map(bankMapper::toBankRespone).toList();
    }

    // tìm kiếm
    public List<BankRespone> searchAllB
    (int pageNumber, int pageSize, String name, String nameDay, Integer status, Integer priority, Integer id, String sort, String desc) {
        Sort.Direction sortDirection = (desc.equals("desc")) ? Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(pageNumber - 1, pageSize, Sort.by(sortDirection, sort));
        if (departmentScope.isSuper()) {
            return bankRepository.findBankByNameAndNameBank(name, status, priority, nameDay, pageable, id)
                    .stream().map(bankMapper::toBankRespone).toList();
        }
        Pageable allPage = PageRequest.of(0, 100000, Sort.by(sortDirection, sort));
        List<Bank> scoped = bankRepository.findBankByNameAndNameBank(name, status, priority, nameDay, allPage, id)
                .stream().filter(b -> departmentScope.canReadEmployee(b.getEmployee())).toList();
        int from = Math.max(0, (pageNumber - 1) * pageSize);
        if (from >= scoped.size()) return List.of();
        return scoped.subList(from, Math.min(from + pageSize, scoped.size()))
                .stream().map(bankMapper::toBankRespone).toList();
    }

    public PageCustom getPagination(int pageNumber, String name, String nameBank, Integer status, Integer priority, Integer id){
        if (departmentScope.isSuper()) {
            Pageable pageable = PageRequest.of(pageNumber - 1, 30);
            Page<Bank> page = bankRepository.findBankByNameAndNameBank(name, status, priority, nameBank, pageable, id);
            return PageCustom.builder()
                    .totalPages(String.valueOf(page.getTotalPages()))
                    .totalItems(String.valueOf(page.getTotalElements()))
                    .totalItemsPerPage(String.valueOf(page.getNumberOfElements()))
                    .currentPage(String.valueOf(pageNumber))
                    .build();
        }
        Pageable allPage = PageRequest.of(0, 100000);
        List<Bank> scoped = bankRepository.findBankByNameAndNameBank(name, status, priority, nameBank, allPage, id)
                .stream().filter(b -> departmentScope.canReadEmployee(b.getEmployee())).toList();
        int pageSize = 30;
        int totalPages = scoped.isEmpty() ? 0 : (int) Math.ceil((double) scoped.size() / pageSize);
        int from = Math.max(0, (pageNumber - 1) * pageSize);
        int items = from >= scoped.size() ? 0 : Math.min(pageSize, scoped.size() - from);
        return PageCustom.builder()
                .totalPages(String.valueOf(totalPages))
                .totalItems(String.valueOf(scoped.size()))
                .totalItemsPerPage(String.valueOf(items))
                .currentPage(String.valueOf(pageNumber))
                .build();
    }

    // xóa
    public void deleteB(int id) {
        bankRepository.deleteById(id);
    }
}
