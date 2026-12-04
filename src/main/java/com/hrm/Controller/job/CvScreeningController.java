package com.hrm.Controller.job;

import com.hrm.Entity.PageCustom;
import com.hrm.Entity.job.Disqualified;
import com.hrm.Service.job.DisqualifiedService;
import com.hrm.dto.request.job.PromoteScreeningRequest;
import com.hrm.dto.response.ApiResponse;
import com.hrm.dto.response.job.PromoteScreeningResponse;
import com.hrm.dto.response.job.ScreeningCandidateResponse;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("${api.prefix}cv/screening-candidates")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class CvScreeningController {
    DisqualifiedService disqualifiedService;

    @PreAuthorize("@requiredPermission.checkPermission('CV_VIEW') or @requiredPermission.checkPermission('REC_VIEW')")
    @GetMapping
    public ApiResponse<List<ScreeningCandidateResponse>> list(
            @RequestParam(defaultValue = "1") int pageNumber,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(required = false) String email,
            @RequestParam(required = false) String phone,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Integer stage,
            @RequestParam(required = false) String positionId,
            @RequestParam(required = false) Integer jobPostingId,
            @RequestParam(required = false) Integer assessmentId,
            @RequestParam(required = false) String recruitmentCandidateId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false, defaultValue = "updateTime") String sort,
            @RequestParam(required = false, defaultValue = "desc") String sortDirection) {
        Page<Disqualified> page = disqualifiedService.searchScreeningCandidates(email, phone, status, stage, positionId,
                jobPostingId, assessmentId, recruitmentCandidateId, keyword, pageNumber, pageSize, sort, sortDirection);
        List<ScreeningCandidateResponse> result = page.getContent().stream().map(disqualifiedService::toResponse).toList();
        PageCustom pageCustom = PageCustom.builder()
                .totalPages(String.valueOf(page.getTotalPages()))
                .totalItems(String.valueOf(page.getTotalElements()))
                .totalItemsPerPage(String.valueOf(page.getNumberOfElements()))
                .currentPage(String.valueOf(pageNumber))
                .build();
        return ApiResponse.<List<ScreeningCandidateResponse>>builder()
                .result(result)
                .page(pageCustom)
                .build();
    }

    @PreAuthorize("@requiredPermission.checkPermission('CV_VIEW') or @requiredPermission.checkPermission('REC_VIEW')")
    @GetMapping("/{id}")
    public ApiResponse<ScreeningCandidateResponse> detail(@PathVariable int id) {
        return ApiResponse.<ScreeningCandidateResponse>builder()
                .result(disqualifiedService.toResponse(disqualifiedService.getDisqualifiedById(id)))
                .build();
    }

    @PreAuthorize("@requiredPermission.checkPermission('CV_EDIT') or @requiredPermission.checkPermission('REC_EDIT')")
    @PostMapping("/{disqualifiedId}/promote")
    public ApiResponse<PromoteScreeningResponse> promote(@PathVariable int disqualifiedId,
                                                         @RequestBody(required = false) PromoteScreeningRequest request) {
        return ApiResponse.<PromoteScreeningResponse>builder()
                .result(disqualifiedService.promote(disqualifiedId, request))
                .build();
    }

    @PreAuthorize("@requiredPermission.checkPermission('CV_EDIT') or @requiredPermission.checkPermission('REC_EDIT')")
    @PostMapping("/backfill-links")
    public ApiResponse<Map<String, Object>> backfillLinks() {
        return ApiResponse.<Map<String, Object>>builder()
                .result(disqualifiedService.backfillPublicCareerLinks())
                .build();
    }
}
