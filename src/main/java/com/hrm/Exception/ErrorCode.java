package com.hrm.Exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

@Getter
public enum ErrorCode {
	UNCATEGORIZED_EXCEPTION(504, "Uncategorized error", HttpStatus.INTERNAL_SERVER_ERROR),
	INVALID(504, "Invalid message key", HttpStatus.BAD_REQUEST),
	UNAUTHENTICATED(504, "Unauthenticated", HttpStatus.UNAUTHORIZED),
	UNAUTHORIZED(505, "You don't have permission", HttpStatus.FORBIDDEN),

	ACCOUNT_EXISTED(504, "Nhân viên đã có tài khoản.", HttpStatus.NOT_FOUND),

	// user name
	USERNAME_INVALID(500, "Tên đăng nhập phải có ít nhất 6 kí tự.", HttpStatus.BAD_REQUEST),
	USERNAME_NOT_EXISTED(504, "Tên đăng nhập không chính xác.", HttpStatus.NOT_FOUND),
	USER_NOT_EXISTED(504, "Tài khoản không chính xác.", HttpStatus.NOT_FOUND),
	USER_NOT_ACTIVE(503, "Tài khoản đã bị khóa.", HttpStatus.NOT_FOUND),
	USERNAME_EXISTED(502, "Tên đăng nhập đã tồn tại.", HttpStatus.BAD_REQUEST),

	// password
	PASSWORD_INVALID(500, "Mật khẩu phải có ít nhất 6 kí tự", HttpStatus.BAD_REQUEST),
	PASSWORD_NO_INCORRECT(500, "Thông tin không chính xác. Vui lòng thử lại.", HttpStatus.NOT_FOUND),
	PASSWORD_NO_MATCH(500, "Mật khẩu mới không được trùng mật khẩu cũ.", HttpStatus.NOT_FOUND),
	OLD_PASS_INCORRECT(500, "Mật khẩu cũ không chính xác. Vui lòng thử lại.", HttpStatus.NOT_FOUND),
	RESET_TOKEN_INVALID(400, "Link đặt lại mật khẩu không hợp lệ hoặc đã được sử dụng.", HttpStatus.BAD_REQUEST),
	RESET_TOKEN_EXPIRED(400, "Link đặt lại mật khẩu đã hết hạn.", HttpStatus.BAD_REQUEST),

	// nhân viên
	EMPLOYEE_NOT_EXISTED(504, "Nhân viên không tồn tại.", HttpStatus.NOT_FOUND),
	EMPLOYEE_EXISTED(504, "Nhân viên đã tồn tại.", HttpStatus.NOT_FOUND),

	// quyền
	ROLE_EXISTED(502, "Quyền đã tồn tại.", HttpStatus.BAD_REQUEST),
	ROLE_NOT_EXISTED(504, "Quyền không tồn tại.", HttpStatus.BAD_REQUEST),

	// phòng ban
	DEPARTMENT_EXISTED(502, "Phòng đã tồn tại.", HttpStatus.BAD_REQUEST),
	DEPARTMENT_NOT_EXISTED(504, "Phòng không tồn tại.", HttpStatus.BAD_REQUEST),

	// văn phòng
	OFFICE_EXISTED(502, "Văn phòng đã tồn tại.", HttpStatus.BAD_REQUEST),
	OFFICE_NOT_EXISTED(504, "Văn phòng không tồn tại.", HttpStatus.BAD_REQUEST),
	OFFICE_IN_USE(503, "Văn phòng đang được phòng ban hoặc nhân viên sử dụng.", HttpStatus.BAD_REQUEST),

	// ngân hàng
	BANK_EXISTED(502, "Ngân hàng đã tồn tại.", HttpStatus.NOT_FOUND),
	BANK_NOT_EXISTED(504, "Ngân hàng không tồn tại.", HttpStatus.NOT_FOUND),

	// hợp đồng
	CONTRACT_NOT_EXISTED(504, "Hợp đồng không tồn tại", HttpStatus.NOT_FOUND),

	//ngày nghỉ
	DAYOFF_EXISTED(502, "Ngày nghỉ đã tồn tại.", HttpStatus.BAD_REQUEST),
	DAYOFF_NOT_EXISTED(504, "Ngày nghỉ không tồn tại.", HttpStatus.BAD_REQUEST),
	DAYCATE_NOT_EXISTED(504, "Danh mục ngày nghỉ không tồn tại.", HttpStatus.BAD_REQUEST),
	DAYOFF_NOT_EDIT(503, "Ngày nghỉ không thể chỉnh sửa.", HttpStatus.BAD_REQUEST),

	//lương
	WAGECATE_EXISTED(502, "Danh mục lương đã tồn tại.", HttpStatus.BAD_REQUEST),
	WAGECATE_NOT_EXISTED(504, "Danh mục lương không tồn tại.", HttpStatus.BAD_REQUEST),
	WAGE_NOT_EXISTED(504, "Lương không tồn tại.", HttpStatus.BAD_REQUEST),

	// luong theo thang
	PAYROLL_EMPLOYEE_EXISTED(502, "Nhân viên đã có bảng lương tháng.", HttpStatus.BAD_REQUEST),

	// ứng lương
	ADVANCE_NOT_EXISTED(504, "Phiếu ứng lương không tồn tại.", HttpStatus.BAD_REQUEST),
	ADVANCE_NOT_EDIT(503, "Thông tin không thể chỉnh sửa.", HttpStatus.BAD_REQUEST),
	ADVANCE_NOT_TOO_MONTH(503, "Lương cơ bản của bạn là %d, ứng lương không quá %d tháng lương.", HttpStatus.BAD_REQUEST),
	ADVANCE_NOT_TOO_TIME(503, "1 tháng chỉ được ứng lương %d lần.", HttpStatus.BAD_REQUEST),

	// đơn từ mở rộng (tăng ca, công tác, từ xa)
	EXTRA_NOT_EXISTED(504, "Đơn từ không tồn tại.", HttpStatus.NOT_FOUND),
	EXTRA_NOT_EDIT(503, "Đơn từ đã được xử lý, không thể chỉnh sửa.", HttpStatus.BAD_REQUEST),
	EXTRA_INVALID(500, "Thông tin đơn từ không hợp lệ.", HttpStatus.BAD_REQUEST),

	// công thức lương
	FORMULA_NOT_EXISTED(504, "Công thức không tồn tại.", HttpStatus.BAD_REQUEST),

	//chấm công
	TIME_NOT_EXISTED(504, "Không tồn tại.", HttpStatus.BAD_REQUEST),
	TIME_EXISTED(504, "Bạn đã chấm công rồi.", HttpStatus.BAD_REQUEST),

	// đánh giá hiệu suất
	REVIEW_NOT_EXISTED(504, "Đánh giá không tồn tại.", HttpStatus.NOT_FOUND),

	// tuyển dụng
	JOB_EXISTED(502, "Tin tuyển dụng đã tồn tại.", HttpStatus.BAD_REQUEST),
	JOB_NOT_EXISTED(504, "Tin tuyển dụng không tồn tại.", HttpStatus.NOT_FOUND),

	// check cv
	CV_ASSESSMENT_NOT_FOUND(504, "Bộ tiêu chí đánh giá không tồn tại.", HttpStatus.NOT_FOUND),
	CV_SCORE_INVALID(500, "Điểm đánh giá không hợp lệ: %s", HttpStatus.BAD_REQUEST),
	REQUIRE_NOT_EXISTED(504, "Yêu cầu chưa đã tồn tại.", HttpStatus.BAD_REQUEST),
	CV_DISQUALIFIED(503, "CV đã bị từ chối.", HttpStatus.BAD_REQUEST),
	CV_NOT_EXISTED(504, "CV không tồn tại.", HttpStatus.NOT_FOUND),
	REQUIRE_EXISTED(502, "Yêu cầu đã tồn tại.", HttpStatus.BAD_REQUEST),

	// tài liệu
	DOCUMENT_NOT_EXISTED(504, "Tài liệu không tồn tại.", HttpStatus.NOT_FOUND),

	// nhiệm vụ
	TASK_NOT_EXISTED(504, "Nhiệm vụ không tồn tại.", HttpStatus.NOT_FOUND),

	// hrm
	HRM_NOT_FOUND(504, "%s không tồn tại.", HttpStatus.NOT_FOUND),
	HRM_INVALID_REQUEST(500, "%s", HttpStatus.BAD_REQUEST);

	ErrorCode(int code, String message, HttpStatusCode statusCode) {
		this.code = code;
		this.message = message;
		this.statusCode = statusCode;
	}

	private int code;
	private String message;
	private HttpStatusCode statusCode;
}
