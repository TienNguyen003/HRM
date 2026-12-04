package com.hrm.dto.response.job;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PromoteScreeningResponse {
    Integer disqualifiedId;
    String recruitmentCandidateId;
    String positionId;
    boolean linked;
    boolean createdRecruitmentCandidate;
    boolean idempotent;
    Map<String, Object> candidate;
}
