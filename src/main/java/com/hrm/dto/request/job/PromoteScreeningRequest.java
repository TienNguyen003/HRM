package com.hrm.dto.request.job;

import lombok.*;
import lombok.experimental.FieldDefaults;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PromoteScreeningRequest {
    /** HrmPosition.id (POS-*). Bắt buộc nếu tạo mới HrmCandidate. */
    String positionId;
    /** Link vào HrmCandidate có sẵn (CAN-*). */
    String recruitmentCandidateId;
    /** Stage HrmCandidate khi tạo mới/link. Default: Applied. */
    String stage;

    /** Optional overrides khi tạo mới HrmCandidate từ screening. */
    String name;
    String email;
    String phone;
    String experience;
    String location;
    String applied;
    String role;
    String source;
    String initials;
}
