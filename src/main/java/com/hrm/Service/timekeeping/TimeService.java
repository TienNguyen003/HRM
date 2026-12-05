package com.hrm.Service.timekeeping;

import com.hrm.Entity.PageCustom;
import com.hrm.Entity.timekeeping.TimeKeeping;
import com.hrm.Entity.user.Employee;
import com.hrm.Exception.AppException;
import com.hrm.Exception.ErrorCode;
import com.hrm.Mapper.timekeeping.TimeKeepingMapper;
import com.hrm.Service.role.DepartmentScope;
import com.hrm.dto.request.timekeeping.TimeKeepingRequest;
import com.hrm.dto.response.timekeeping.TimeKeepingRespone;
import com.hrm.repository.timekeeping.TimeRepository;
import com.hrm.repository.user.EmployeeRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PostAuthorize;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class TimeService {
	TimeRepository timeRepository;
	TimeKeepingMapper keepingMapper;
	EmployeeRepository employeeRepository;
	DepartmentScope departmentScope;
	
	public TimeKeepingRespone createTime(TimeKeepingRequest request) {
		int isCheck = timeRepository.exitsByDayId(request.getEmployeeId(), request.getDate());
		if(isCheck > 1)
			throw new AppException(ErrorCode.TIME_EXISTED);
		Employee employee = employeeRepository.findById(request.getEmployeeId())
				.orElseThrow(() -> new AppException(ErrorCode.EMPLOYEE_NOT_EXISTED));
		LocalTime time = LocalTime.parse(request.getTime());
		LocalTime defaultTime = LocalTime.parse("08:00:00");
		LocalTime startTime = LocalTime.parse("12:00:00");
		LocalTime endTime = LocalTime.parse("14:00:00");
		if (time.isAfter(defaultTime) && (time.isBefore(startTime) || time.isAfter(endTime))) employee.setLateness(employee.getLateness() + 1);

		employee.setTimekeeping(employee.getTimekeeping() - 1);
		TimeKeeping keeping = keepingMapper.toKeeping(request);
		keeping.setEmployee(employee);
		if (isCheck == 1) {
			keeping.setType(1);
			TimeKeeping timeKeeping = timeRepository.getTimeKeeping(request.getEmployeeId(), request.getDate());
			DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss");
			LocalTime timeCO = LocalTime.parse(timeKeeping.getTime(), timeFormatter);
			LocalTime requestTime = LocalTime.parse(request.getTime(), timeFormatter);

			Duration duration = Duration.between(timeCO, requestTime);
			float hoursDifference = duration.toHours();
			float minutesDifference = duration.toMinutes() % 60;

			float timeChange = employee.getVacationTime() - (hoursDifference + (minutesDifference / 60.0f));

			employee.setVacationTime(timeChange);
			employeeRepository.save(employee);
		}

		return keepingMapper.toKeepingRespone(timeRepository.save(keeping));
	}

	public List<TimeKeepingRespone> getAll(){
		return timeRepository.findAll().stream()
				.filter(t -> departmentScope.canReadEmployee(t.getEmployee()))
				.map(keepingMapper::toKeepingRespone).toList();
	}

	public List<TimeKeepingRespone> getTimes(String name, String date, String department, String office, Integer id, int pageNumber, int pageSize){
		Pageable pageable = PageRequest.of(pageNumber - 1, pageSize);
		if (departmentScope.isSuper()) {
			return timeRepository.findByName(name, date, department, office, id, pageable)
					.stream().map(keepingMapper::toKeepingRespone).toList();
		}
		List<TimeKeeping> scoped = timeRepository.findByName(name, date, department, office, id, Pageable.unpaged())
				.stream().filter(t -> departmentScope.canReadEmployee(t.getEmployee())).toList();
		int from = Math.max(0, (pageNumber - 1) * pageSize);
		if (from >= scoped.size()) return List.of();
		return scoped.subList(from, Math.min(from + pageSize, scoped.size()))
				.stream().map(keepingMapper::toKeepingRespone).toList();
	}

	public PageCustom getPagination(String name, String date, String department, String office, Integer id, int pageNumber, int pageSize){
		if (departmentScope.isSuper()) {
			Pageable pageable = PageRequest.of(pageNumber - 1, pageSize);
			Page<TimeKeeping> page = timeRepository.findByName(name, date, department, office, id, pageable);
			return PageCustom.builder()
					.totalPages(String.valueOf(page.getTotalPages()))
					.totalItems(String.valueOf(page.getTotalElements()))
					.totalItemsPerPage(String.valueOf(page.getNumberOfElements()))
					.currentPage(String.valueOf(pageNumber))
					.build();
		}
		List<TimeKeeping> scoped = timeRepository.findByName(name, date, department, office, id, Pageable.unpaged())
				.stream().filter(t -> departmentScope.canReadEmployee(t.getEmployee())).toList();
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

	@PostAuthorize("returnObject.employee != null and @selfAccessGuard.canReadEmployee(returnObject.employee.id, 'ATTD_VIEW')")
	public TimeKeepingRespone getTime(int id) {
		return keepingMapper.toKeepingRespone(timeRepository.findById(id)
				.orElseThrow(() -> new AppException(ErrorCode.TIME_NOT_EXISTED)));
	}
	
	public TimeKeepingRespone updateTime(int timeId, TimeKeepingRequest request) {
		TimeKeeping keeping = timeRepository.findById(timeId)
				.orElseThrow(() -> new AppException(ErrorCode.TIME_NOT_EXISTED));

		keepingMapper.updateKeeping(keeping, request);
		return keepingMapper.toKeepingRespone(timeRepository.save(keeping));
	}
	
	public void deleteTime(int id) {
		timeRepository.deleteById(id);
	}
}
