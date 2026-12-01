package com.hrm.Controller.publicapi;

import com.hrm.Service.publicapi.PublicCareerService;
import com.hrm.dto.response.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/** Career Portal — public surface, không JWT. */
@RestController
@RequestMapping("${api.prefix}public")
@RequiredArgsConstructor
public class PublicCareerController {
    private final PublicCareerService service;

    @GetMapping("/jobs")
    public ApiResponse<Map<String, Object>> getJobs(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String experience,
            @RequestParam(required = false, defaultValue = "newest") String sort,
            @RequestParam(required = false, defaultValue = "1") int page,
            @RequestParam(required = false, defaultValue = "6") int pageSize) {
        return ApiResponse.<Map<String, Object>>builder()
                .result(service.getJobs(search, department, location, type, experience, sort, page, pageSize))
                .build();
    }

    @GetMapping("/jobs/featured")
    public ApiResponse<List<Map<String, Object>>> getFeaturedJobs(
            @RequestParam(required = false, defaultValue = "6") int limit) {
        return ApiResponse.<List<Map<String, Object>>>builder().result(service.getFeaturedJobs(limit)).build();
    }

    @GetMapping("/jobs/{slug}")
    public ApiResponse<Map<String, Object>> getJob(@PathVariable String slug) {
        return ApiResponse.<Map<String, Object>>builder().result(service.getJobBySlug(slug)).build();
    }

    @GetMapping("/stats")
    public ApiResponse<Map<String, Object>> getStats() {
        return ApiResponse.<Map<String, Object>>builder().result(service.getStats()).build();
    }

    @GetMapping("/testimonials")
    public ApiResponse<List<Map<String, Object>>> getTestimonials() {
        return ApiResponse.<List<Map<String, Object>>>builder().result(service.getTestimonials()).build();
    }

    /** Chỉ email + jobSlug/jobId để FE check trùng. */
    @GetMapping("/applications")
    public ApiResponse<List<Map<String, Object>>> getApplications() {
        return ApiResponse.<List<Map<String, Object>>>builder().result(service.getApplications()).build();
    }

    @PostMapping(value = "/applications", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<Map<String, Object>> apply(
            HttpServletRequest request,
            @RequestParam(required = false) String jobSlug,
            @RequestParam(required = false) String jobId,
            @RequestParam String fullName,
            @RequestParam String email,
            @RequestParam String phone,
            @RequestParam(required = false) String currentPosition,
            @RequestParam(required = false) String experienceYears,
            @RequestParam(required = false) String coverLetter,
            @RequestParam(required = false) String portfolioUrl,
            @RequestParam("cv") MultipartFile cv) {
        return ApiResponse.<Map<String, Object>>builder()
                .result(service.submitApplication(remoteIp(request), jobSlug, jobId, fullName, email, phone,
                        currentPosition, experienceYears, coverLetter, portfolioUrl, cv))
                .build();
    }

    private String remoteIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) return forwarded.split(",")[0].trim();
        return request.getRemoteAddr();
    }
}
