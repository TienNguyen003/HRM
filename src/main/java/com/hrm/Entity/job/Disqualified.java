package com.hrm.Entity.job;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Disqualified {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    int id;
    String email;
    String dob;
    String phone;
    String linkFile;
    int status;
    LocalDateTime updateTime;

    // pipeline tuyển dụng
    /** @deprecated Dùng positionId/jobPostingId. Giữ để backward-compatible. */
    Integer jobId;      // legacy: có thể là JobPosting.id hoặc số parse từ HrmPosition

    /** HrmPosition.id (POS-*) - vị trí tuyển dụng HRM master. */
    String positionId;

    /** JobPosting.id - tin tuyển dụng domain job/assessment legacy. */
    Integer jobPostingId;

    /** Assessment.id dùng cho lần sàng lọc/chấm điểm gần nhất. */
    Integer assessmentId;

    /** HrmCandidate.id (CAN-*) - liên kết sang ứng viên master tuyển dụng. */
    String recruitmentCandidateId;

    int stage = 0;      // 0 mới, 1 đã sàng lọc, 2 phỏng vấn, 3 đề xuất tuyển, 4 loại
    String interviewTime;
}
