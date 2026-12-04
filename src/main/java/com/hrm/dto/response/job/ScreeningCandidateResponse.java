package com.hrm.dto.response.job;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.LocalDateTime;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ScreeningCandidateResponse {
    Integer disqualifiedId;
    String recruitmentCandidateId;
    String email;
    String phone;
    String dob;
    String linkFile;
    Integer status;
    Integer stage;
    String positionId;
    Integer jobPostingId;
    Integer assessmentId;
    /** @deprecated legacy field, giữ tương thích. */
    Integer jobId;
    String interviewTime;
    LocalDateTime updateTime;
    Map<String, Object> latestScore;
}
