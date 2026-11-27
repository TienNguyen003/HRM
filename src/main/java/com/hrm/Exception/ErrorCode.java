package com.hrm.Exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

@Getter
public enum ErrorCode {
	UNCATEGORIZED_EXCEPTION(5000001, "Uncategorized error", HttpStatus.INTERNAL_SERVER_ERROR),
	INVALID(4000001, "Invalid message key", HttpStatus.BAD_REQUEST),
	UNAUTHENTICATED(4010001, "Unauthenticated", HttpStatus.UNAUTHORIZED),
	UNAUTHORIZED(4030001, "You don't have permission", HttpStatus.FORBIDDEN),

	ACCOUNT_EXISTED(4090001, "Nhân viên đã có tài khoản.", HttpStatus.CONFLICT),

	// user name
	USERNAME_INVALID(4000002, "Tên đăng nhập phải có ít nhất 6 kí tự.", HttpStatus.BAD_REQUEST),
	USERNAME_NOT_EXISTED(4040001, "Tên đăng nhập không chính xác.", HttpStatus.NOT_FOUND),
	USER_NOT_EXISTED(4040002, "Tài khoản không chính xác.", HttpStatus.NOT_FOUND),
	USER_NOT_ACTIVE(4030002, "Tài khoản đã bị khóa.", HttpStatus.FORBIDDEN),
	USERNAME_EXISTED(4090002, "Tên đăng nhập đã tồn tại.", HttpStatus.CONFLICT),

	// password
	PASSWORD_INVALID(4000003, "Mật khẩu phải có ít nhất 6 kí tự", HttpStatus.BAD_REQUEST),
	PASSWORD_NO_INCORRECT(4010002, "Thông tin không chính xác. Vui lòng thử lại.", HttpStatus.UNAUTHORIZED),
	PASSWORD_NO_MATCH(4000004, "Mật khẩu mới không được trùng mật khẩu cũ.", HttpStatus.BAD_REQUEST),
	OLD_PASS_INCORRECT(4010003, "Mật khẩu cũ không chính xác. Vui lòng thử lại.", HttpStatus.UNAUTHORIZED),
	RESET_TOKEN_INVALID(4000005, "Link đặt lại mật khẩu không hợp lệ hoặc đã được sử dụng.", HttpStatus.BAD_REQUEST),
	RESET_TOKEN_EXPIRED(4000006, "Link đặt lại mật khẩu đã hết hạn.", HttpStatus.BAD_REQUEST),

	// nhân viên
	EMPLOYEE_NOT_EXISTED(4040003, "Nhân viên không tồn tại.", HttpStatus.NOT_FOUND),
	EMPLOYEE_EXISTED(4090003, "Nhân viên đã tồn tại.", HttpStatus.CONFLICT),

	// quyền
	ROLE_EXISTED(4090004, "Quyền đã tồn tại.", HttpStatus.CONFLICT),
	ROLE_NOT_EXISTED(4040004, "Quyền không tồn tại.", HttpStatus.NOT_FOUND),

	// phòng ban
	DEPARTMENT_EXISTED(4090005, "Phòng đã tồn tại.", HttpStatus.CONFLICT),
	DEPARTMENT_NOT_EXISTED(4040005, "Phòng không tồn tại.", HttpStatus.NOT_FOUND),

	// văn phòng
	OFFICE_EXISTED(4090006, "Văn phòng đã tồn tại.", HttpStatus.CONFLICT),
	OFFICE_NOT_EXISTED(4040006, "Văn phòng không tồn tại.", HttpStatus.NOT_FOUND),
	OFFICE_IN_USE(4090007, "Văn phòng đang được phòng ban hoặc nhân viên sử dụng.", HttpStatus.CONFLICT),

	// ngân hàng
	BANK_EXISTED(4090008, "Ngân hàng đã tồn tại.", HttpStatus.CONFLICT),
	BANK_NOT_EXISTED(4040007, "Ngân hàng không tồn tại.", HttpStatus.NOT_FOUND),

	// hợp đồng
	CONTRACT_NOT_EXISTED(4040008, "Hợp đồng không tồn tại", HttpStatus.NOT_FOUND),

	//ngày nghỉ
	DAYOFF_EXISTED(4090009, "Ngày nghỉ đã tồn tại.", HttpStatus.CONFLICT),
	DAYOFF_NOT_EXISTED(4040009, "Ngày nghỉ không tồn tại.", HttpStatus.NOT_FOUND),
	DAYCATE_NOT_EXISTED(4040010, "Danh mục ngày nghỉ không tồn tại.", HttpStatus.NOT_FOUND),
	DAYOFF_NOT_EDIT(4090010, "Ngày nghỉ không thể chỉnh sửa.", HttpStatus.CONFLICT),

	//lương
	WAGECATE_EXISTED(4090011, "Danh mục lương đã tồn tại.", HttpStatus.CONFLICT),
	WAGECATE_NOT_EXISTED(4040011, "Danh mục lương không tồn tại.", HttpStatus.NOT_FOUND),
	WAGE_NOT_EXISTED(4040012, "Lương không tồn tại.", HttpStatus.NOT_FOUND),

	// luong theo thang
	PAYROLL_EMPLOYEE_EXISTED(4090012, "Nhân viên đã có bảng lương tháng.", HttpStatus.CONFLICT),

	// ứng lương
	ADVANCE_NOT_EXISTED(4040013, "Phiếu ứng lương không tồn tại.", HttpStatus.NOT_FOUND),
	ADVANCE_NOT_EDIT(4090013, "Thông tin không thể chỉnh sửa.", HttpStatus.CONFLICT),
	ADVANCE_NOT_TOO_MONTH(4000007, "Lương cơ bản của bạn là %d, ứng lương không quá %d tháng lương.", HttpStatus.BAD_REQUEST),
	ADVANCE_NOT_TOO_TIME(4000008, "1 tháng chỉ được ứng lương %d lần.", HttpStatus.BAD_REQUEST),

	// đơn từ mở rộng (tăng ca, công tác, từ xa)
	EXTRA_NOT_EXISTED(4040014, "Đơn từ không tồn tại.", HttpStatus.NOT_FOUND),
	EXTRA_NOT_EDIT(4090014, "Đơn từ đã được xử lý, không thể chỉnh sửa.", HttpStatus.CONFLICT),
	EXTRA_INVALID(4000009, "Thông tin đơn từ không hợp lệ.", HttpStatus.BAD_REQUEST),

	// công thức lương
	FORMULA_NOT_EXISTED(4040015, "Công thức không tồn tại.", HttpStatus.NOT_FOUND),

	//chấm công
	TIME_NOT_EXISTED(4040016, "Không tồn tại.", HttpStatus.NOT_FOUND),
	TIME_EXISTED(4090015, "Bạn đã chấm công rồi.", HttpStatus.CONFLICT),

	// đánh giá hiệu suất
	REVIEW_NOT_EXISTED(4040017, "Đánh giá không tồn tại.", HttpStatus.NOT_FOUND),

	// tuyển dụng
	JOB_EXISTED(4090016, "Tin tuyển dụng đã tồn tại.", HttpStatus.CONFLICT),
	JOB_NOT_EXISTED(4040018, "Tin tuyển dụng không tồn tại.", HttpStatus.NOT_FOUND),

	// check cv
	CV_ASSESSMENT_NOT_FOUND(4040019, "Bộ tiêu chí đánh giá không tồn tại.", HttpStatus.NOT_FOUND),
	CV_SCORE_INVALID(4000010, "Điểm đánh giá không hợp lệ: %s", HttpStatus.BAD_REQUEST),
	REQUIRE_NOT_EXISTED(4040020, "Yêu cầu chưa đã tồn tại.", HttpStatus.NOT_FOUND),
	CV_DISQUALIFIED(4090017, "CV đã bị từ chối.", HttpStatus.CONFLICT),
	CV_NOT_EXISTED(4040021, "CV không tồn tại.", HttpStatus.NOT_FOUND),
	REQUIRE_EXISTED(4090018, "Yêu cầu đã tồn tại.", HttpStatus.CONFLICT),

	// tài liệu
	DOCUMENT_NOT_EXISTED(4040022, "Tài liệu không tồn tại.", HttpStatus.NOT_FOUND),

	// nhiệm vụ
	TASK_NOT_EXISTED(4040023, "Nhiệm vụ không tồn tại.", HttpStatus.NOT_FOUND),

	// hrm
	HRM_NOT_FOUND(4040024, "%s không tồn tại.", HttpStatus.NOT_FOUND),
	HRM_INVALID_REQUEST(4000011, "%s", HttpStatus.BAD_REQUEST);

	ErrorCode(int code, String message, HttpStatusCode statusCode) {
		this.code = code;
		this.message = message;
		this.statusCode = statusCode;
	}

	private int code;
	private String message;
	private HttpStatusCode statusCode;
}
