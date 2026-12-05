package com.hrm.Service.user;

import com.hrm.Entity.PageCustom;
import com.hrm.Entity.user.Contracts;
import com.hrm.Entity.user.Employee;
import com.hrm.Exception.AppException;
import com.hrm.Exception.ErrorCode;
import com.hrm.Mapper.user.ContractsMapper;
import com.hrm.Service.role.DepartmentScope;
import com.hrm.dto.request.user.contract.ContractsRequest;
import com.hrm.dto.request.user.contract.ContractsUpdateRequest;
import com.hrm.dto.response.user.ContractsRespone;
import com.hrm.repository.user.ContractsRepository;
import com.hrm.repository.user.EmployeeRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ContractsService {
    ContractsRepository contractsRepository;
    ContractsMapper contractsMapper;
    EmployeeRepository employeeRepository;
    DepartmentScope departmentScope;

    // thêm danh sách
    public ContractsRespone createB(ContractsRequest request) {
        Employee employee = employeeRepository.findById(request.getEmployeeId())
                .orElseThrow(() -> new AppException(ErrorCode.EMPLOYEE_NOT_EXISTED));
        Contracts contracts = contractsMapper.toContracts(request);
        contracts.setEmployee(employee);

        return contractsMapper.toContractsRespone(contractsRepository.save(contracts));
    }

    // cập nhật
    public void updateB(int contractsId, ContractsUpdateRequest request) {
        Contracts contracts = contractsRepository.findById(contractsId)
                .orElseThrow(() -> new AppException(ErrorCode.CONTRACT_NOT_EXISTED));

        contractsMapper.updateContractsUp(contracts, request);

        contractsRepository.save(contracts);
    }

    public String updateStt(int id, int status) {
        Contracts contracts = contractsRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.CONTRACT_NOT_EXISTED));

        contracts.setStatus(status);
        contractsMapper.toContractsRespone(contractsRepository.save(contracts));

        return "Update success";
    }

    // lấy theo id
    public ContractsRespone getById(int contractsId) {
        Contracts contracts = contractsRepository.findById(contractsId)
                .orElseThrow(() -> new AppException(ErrorCode.CONTRACT_NOT_EXISTED));
        if (!departmentScope.canReadEmployee(contracts.getEmployee()))
            throw new AppException(ErrorCode.UNAUTHORIZED);
        return contractsMapper.toContractsRespone(contracts);
    }

    // tìm kiếm
    public List<ContractsRespone> searchAllB
    (int pageNumber, int pageSize, String name, Integer status, Integer id) {
        Pageable pageable = PageRequest.of(pageNumber - 1, pageSize);
        if (departmentScope.isSuper()) {
            return contractsRepository.findByName(name, status, id, pageable)
                    .stream().map(contractsMapper::toContractsRespone).toList();
        }
        List<Contracts> scoped = contractsRepository.findByName(name, status, id, Pageable.unpaged())
                .stream().filter(c -> departmentScope.canReadEmployee(c.getEmployee())).toList();
        int from = Math.max(0, (pageNumber - 1) * pageSize);
        if (from >= scoped.size()) return List.of();
        return scoped.subList(from, Math.min(from + pageSize, scoped.size()))
                .stream().map(contractsMapper::toContractsRespone).toList();
    }

    public PageCustom getPagination(int pageNumber, String name, Integer status, Integer id) {
        if (departmentScope.isSuper()) {
            Pageable pageable = PageRequest.of(pageNumber - 1, 30);
            Page<Contracts> page = contractsRepository.findByName(name, status, id, pageable);
            return PageCustom.builder()
                    .totalPages(String.valueOf(page.getTotalPages()))
                    .totalItems(String.valueOf(page.getTotalElements()))
                    .totalItemsPerPage(String.valueOf(page.getNumberOfElements()))
                    .currentPage(String.valueOf(pageNumber))
                    .build();
        }
        List<Contracts> scoped = contractsRepository.findByName(name, status, id, Pageable.unpaged())
                .stream().filter(c -> departmentScope.canReadEmployee(c.getEmployee())).toList();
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
    public void deleteB(int contractsId) {
        contractsRepository.deleteById(contractsId);
    }
}
