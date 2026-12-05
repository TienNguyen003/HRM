package com.hrm.Service.user;

import com.hrm.Entity.PageCustom;
import com.hrm.Entity.user.Employee;
import com.hrm.Entity.user.User;
import com.hrm.Exception.AppException;
import com.hrm.Exception.ErrorCode;
import com.hrm.Mapper.user.UserMapper;
import com.hrm.Service.EmailService;
import com.hrm.Service.role.DepartmentScope;
import com.hrm.Service.role.RoleGuard;
import com.hrm.dto.request.user.user.UserChangePassRequest;
import com.hrm.dto.request.user.user.UserCreationRequest;
import com.hrm.dto.request.user.user.UserRsPass;
import com.hrm.dto.request.user.user.UserUpdateRequest;
import com.hrm.dto.response.user.UserResponse;
import com.hrm.repository.role.RoleRepository;
import com.hrm.repository.user.EmployeeRepository;
import com.hrm.repository.user.UserRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class UserService {
	EmailService emailService;
	UserRepository userRepository;
	RoleRepository roleRepository;
	EmployeeRepository employeeRepository;
	UserMapper userMapper;
	PasswordEncoder passwordEncoder;
	RoleGuard roleGuard;
	DepartmentScope departmentScope;
	PasswordResetService passwordResetService;
	
	public UserResponse createUser(UserCreationRequest request) {
		if(userRepository.existsByUsername(request.getUsername()))
			throw new AppException(ErrorCode.USERNAME_EXISTED);
		if (userRepository.existsByEmployeeId(request.getEmployeeId())) {
			throw new AppException(ErrorCode.ACCOUNT_EXISTED);
		}

		Employee employee = employeeRepository.findById(request.getEmployeeId())
				.orElseThrow(() -> new AppException(ErrorCode.EMPLOYEE_EXISTED));
		com.hrm.Entity.role.Role role = roleRepository.findById(request.getRoleName())
				.orElseThrow(() -> new AppException(ErrorCode.ROLE_NOT_EXISTED));
		roleGuard.assertAssignable(role);
		User user = userMapper.toUser(request);
		user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setMustChangePassword(true);

		user.setRole(role);
		user.setEmployee(employee);
		
		return userMapper.toUserResponse(userRepository.save(user));
	}

	public List<UserResponse> getAll(){
		return userRepository.findAll().stream()
				.filter(this::canReadUserRecord)
				.map(userMapper::toUserResponse).toList();
	}

	public List<UserResponse> getUsers(String name, String username, String department, String office, String role, int pageNumber, int pageSize){
		Pageable pageable = PageRequest.of(pageNumber - 1, pageSize);
		if (departmentScope.isSuper()) {
			return userRepository.findByName(name, username, department, office, role, pageable)
					.stream().map(userMapper::toUserResponse).toList();
		}
		List<User> scoped = userRepository.findByName(name, username, department, office, role, Pageable.unpaged())
				.stream().filter(this::canReadUserRecord).toList();
		int from = Math.max(0, (pageNumber - 1) * pageSize);
		if (from >= scoped.size()) return List.of();
		return scoped.subList(from, Math.min(from + pageSize, scoped.size()))
				.stream().map(userMapper::toUserResponse).toList();
	}

	public PageCustom getPagination(int pageNumber, String name, String username, String department, String office, String role){
		if (departmentScope.isSuper()) {
			Pageable pageable = PageRequest.of(pageNumber - 1, 30);
			Page<User> page = userRepository.findByName(name, username, department, office, role, pageable);
			return PageCustom.builder()
					.totalPages(String.valueOf(page.getTotalPages()))
					.totalItems(String.valueOf(page.getTotalElements()))
					.totalItemsPerPage(String.valueOf(page.getNumberOfElements()))
					.currentPage(String.valueOf(pageNumber))
					.build();
		}
		List<User> scoped = userRepository.findByName(name, username, department, office, role, Pageable.unpaged())
				.stream().filter(this::canReadUserRecord).toList();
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

	public UserResponse getUser(String id) {
		User user = userRepository.findById(id)
				.orElseThrow(() -> new AppException(ErrorCode.USERNAME_NOT_EXISTED));
		if (!canReadUserRecord(user))
			throw new AppException(ErrorCode.UNAUTHORIZED);
		return userMapper.toUserResponse(user);
	}

	private boolean canReadUserRecord(User user) {
		if (departmentScope.isSuper()) return true;
		String currentId = currentUserId();
		if (currentId != null && currentId.equals(user.getId())) return true;
		if (departmentScope.isManagerScoped()) {
			Integer myDept = departmentScope.currentDepartmentId();
			Integer targetDept = user.getEmployee() != null ? departmentScope.departmentIdOf(user.getEmployee()) : null;
			return myDept != null && myDept.equals(targetDept);
		}
		return false;
	}

	private String currentUserId() {
		var authentication = SecurityContextHolder.getContext().getAuthentication();
		return authentication instanceof Jwt jwt ? jwt.getClaimAsString("id") : null;
	}
	
	public UserResponse updateUser(String userId, UserUpdateRequest request) {
		User user = userRepository.findById(userId).orElseThrow(() -> new AppException(ErrorCode.USERNAME_NOT_EXISTED));

		userMapper.updateUser(user, request);

		com.hrm.Entity.role.Role role = roleRepository.findById(request.getRoleName())
				.orElseThrow(() -> new AppException(ErrorCode.ROLE_NOT_EXISTED));
		roleGuard.assertAssignable(role);
		user.setRole(role);
		bumpTokenVersion(user);

		return userMapper.toUserResponse(userRepository.save(user));
	}

	public String updateStt(String id, int status) {
		User user = userRepository.findById(id)
				.orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

		user.setStatus(status);
		bumpTokenVersion(user);
		userMapper.toUserResponse(userRepository.save(user));
		return "Update success";
	}
	
	public void deleteUser(String id) {
		User user = userRepository.findById(id).orElseThrow(() -> new AppException(ErrorCode.USERNAME_NOT_EXISTED));
		userRepository.deleteById(id);
		if (user.getEmployee() != null) employeeRepository.deleteById(user.getEmployee().getId());
	}

	public UserResponse getInfo(){
		var context = SecurityContextHolder.getContext();
		String name = context.getAuthentication().getName();
		User user = userRepository.findByUsername(name)
				.orElseThrow(() -> new AppException(ErrorCode.USERNAME_NOT_EXISTED));

		return userMapper.toUserResponse(user);
	}

	public String rsPass(UserRsPass request) {
		// new_pass trong request không còn được dùng để tạo token (P0-2).
		// Client gọi POST /api/auth/reset-password với token trong email để đặt mật khẩu mới.
		return passwordResetService.requestReset(request.getId(), request.getEmail());
	}

	public String changePass(UserChangePassRequest request) {
		User user = userRepository.findById(request.getId())
				.orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));
		if(!passwordEncoder.matches(request.getOld_pass(), user.getPassword()))
			throw new AppException(ErrorCode.OLD_PASS_INCORRECT);
		if(passwordEncoder.matches(request.getNew_pass(), user.getPassword()))
			throw new AppException(ErrorCode.PASSWORD_NO_MATCH);
		user.setPassword(passwordEncoder.encode(request.getNew_pass()));
        user.setMustChangePassword(false);
		bumpTokenVersion(user);
		userRepository.save(user);

		return "Change success";
	}

	private void bumpTokenVersion(User user) {
		user.setTokenVersion(user.getTokenVersion() + 1);
	}

	public String updatePass(String userId, String new_pass) {
		User user = userRepository.findById(userId)
				.orElseThrow(() -> new AppException(ErrorCode.USERNAME_NOT_EXISTED));

        user.setMustChangePassword(true);
		user.setPassword(passwordEncoder.encode(new_pass));
		bumpTokenVersion(user);
		userRepository.save(user);

		return "Update success";
	}
}
