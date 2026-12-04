package com.hrm.Service.publicapi;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hrm.Entity.hrm.HrmCandidate;
import com.hrm.Entity.hrm.HrmFeedback;
import com.hrm.Entity.hrm.HrmPosition;
import com.hrm.Entity.job.Disqualified;
import com.hrm.Exception.PublicApiException;
import com.hrm.Service.CloudinaryService;
import com.hrm.repository.hrm.HrmCandidateRepository;
import com.hrm.repository.hrm.HrmFeedbackRepository;
import com.hrm.repository.hrm.HrmPositionRepository;
import com.hrm.repository.job.DisqualifiedRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Career Portal — dùng chung entity/bảng với Dashboard, không tạo bảng riêng. */
@Service
@RequiredArgsConstructor
@Slf4j
public class PublicCareerService {
    private static final long MAX_CV_BYTES = 10L * 1024 * 1024;
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "doc", "docx");
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "application/pdf", "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document");
    private static final String CV_FOLDER = "career-cv";
    private static final String EMAIL_REGEX = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";

    private final HrmPositionRepository positionRepository;
    private final HrmCandidateRepository candidateRepository;
    private final HrmFeedbackRepository feedbackRepository;
    private final DisqualifiedRepository disqualifiedRepository;
    private final CloudinaryService cloudinaryService;
    private final PublicRateLimiter rateLimiter;

    /* ------------------------------------------------------------ jobs */

    @Transactional(readOnly = true)
    public Map<String, Object> getJobs(String search, String department, String location, String type,
                                       String experience, String sort, int page, int pageSize) {
        List<Map<String, Object>> all = openPositions().stream()
                .map(this::toJobMap)
                .filter(job -> matches(job, search, department, location, type, experience))
                .sorted(comparator(sort))
                .toList();

        int safePage = Math.max(1, page);
        int safeSize = Math.min(100, Math.max(1, pageSize));
        int from = Math.min((safePage - 1) * safeSize, all.size());
        int to = Math.min(from + safeSize, all.size());

        List<HrmPosition> source = openPositions();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("items", all.subList(from, to));
        result.put("total", all.size());
        result.put("departments", distinct(source, HrmPosition::getDepartment));
        result.put("locations", distinct(source, HrmPosition::getLocation));
        result.put("employmentTypes", distinct(source, HrmPosition::getType));
        result.put("experienceLevels", distinct(source, HrmPosition::getExperience));
        return result;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getFeaturedJobs(int limit) {
        return openPositions().stream()
                .filter(p -> Boolean.TRUE.equals(p.getFeatured()))
                .sorted(Comparator.comparing(this::postedDate, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(Math.min(50, Math.max(1, limit)))
                .map(this::toJobMap)
                .toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getJobBySlug(String slugOrId) {
        HrmPosition position = openPositions().stream()
                .filter(p -> slugOrId.equals(p.getSlug()) || slugOrId.equals(p.getId()))
                .findFirst()
                .orElseThrow(() -> new PublicApiException(HttpStatus.NOT_FOUND,
                        "Tin tuyển dụng không tồn tại hoặc đã đóng."));
        return toJobMap(position);
    }

    /* ------------------------------------------------------------ stats */

    @Transactional(readOnly = true)
    public Map<String, Object> getStats() {
        List<HrmPosition> jobs = openPositions();
        List<Map<String, Object>> candidates = candidateRepository.findAll().stream()
                .map(c -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("stage", c.getStage());
                    m.put("attributes", c.getAttributes());
                    return m;
                }).toList();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("openJobs", jobs.size());
        result.put("totalCandidates", candidateRepository.count());
        result.put("departments", distinct(jobs, HrmPosition::getDepartment).size());
        result.put("locations", distinct(jobs, HrmPosition::getLocation).size());
        result.put("hiredThisYear", candidates.stream()
                .filter(c -> "Hired".equalsIgnoreCase(String.valueOf(c.get("stage"))))
                .filter(c -> appliedThisYear(c.get("attributes")))
                .count());
        return result;
    }

    /* ------------------------------------------------------ testimonials */

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getTestimonials() {
        return feedbackRepository.findAll().stream()
                .filter(f -> "quote".equalsIgnoreCase(f.getTone()))
                .filter(f -> f.getText() != null && !f.getText().isBlank())
                .sorted(Comparator.comparing(HrmFeedback::getId, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(20)
                .map(this::toTestimonial)
                .toList();
    }

    /* ------------------------------------------------------ applications */

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getApplications() {
        // Chỉ email + job slug/id. Không trả phone, CV hay bất kỳ dữ liệu cá nhân khác.
        return candidateRepository.findAll().stream()
                .filter(c -> c.getAttributes() != null && c.getAttributes().containsKey("jobId"))
                .map(c -> {
                    Map<String, Object> attrs = c.getAttributes();
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("email", c.getEmail());
                    item.put("jobSlug", attrs.get("jobSlug"));
                    item.put("jobId", attrs.get("jobId"));
                    return item;
                })
                .toList();
    }

    @Transactional
    public Map<String, Object> submitApplication(String clientIp, String jobSlug, String jobId,
                                                 String fullName, String email, String phone,
                                                 String currentPosition, String experienceYears,
                                                 String coverLetter, String portfolioUrl,
                                                 MultipartFile cv) {
        if (!rateLimiter.allow(clientIp == null ? "unknown" : clientIp)) {
            rateLimiter.evictOldEntries();
            throw new PublicApiException(HttpStatus.TOO_MANY_REQUESTS,
                    "Gửi hồ sơ quá nhanh. Vui lòng thử lại sau ít phút.");
        }

        // Re-validate job còn mở ngay tại thời điểm nộp.
        HrmPosition position = openPositions().stream()
                .filter(p -> (jobSlug != null && jobSlug.equals(p.getSlug())) || (jobId != null && jobId.equals(p.getId())))
                .findFirst()
                .orElseThrow(() -> new PublicApiException(HttpStatus.BAD_REQUEST,
                        "Vị trí tuyển dụng đã đóng hoặc hết hạn."));

        String normalizedEmail = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        validateApplication(fullName, normalizedEmail, phone, cv);

        boolean duplicate = candidateRepository.findAll().stream().anyMatch(c ->
                normalizedEmail.equals(c.getEmail() == null ? "" : c.getEmail().trim().toLowerCase(Locale.ROOT))
                        && position.getId().equals(String.valueOf(c.getAttributes().get("jobId"))));
        if (duplicate) {
            throw new PublicApiException(HttpStatus.CONFLICT,
                    "Bạn đã ứng tuyển vào vị trí này. Vui lòng không gửi lại hồ sơ trùng.",
                    "DUPLICATE_APPLICATION");
        }

        String cvUrl;
        try {
            cvUrl = cloudinaryService.uploadFile(cv, CV_FOLDER);
        } catch (IOException | RuntimeException e) {
            log.error("CV upload failed", e);
            throw new PublicApiException(HttpStatus.BAD_REQUEST, "Không thể tải file CV. Vui lòng thử lại.");
        }

        // Cùng bản ghi Candidate mà Dashboard /recruitment quản lý.
        HrmCandidate candidate = new HrmCandidate();
        candidate.setId(nextCandidateId());
        candidate.setName(fullName.trim());
        candidate.setInitials(initials(fullName));
        candidate.setRole(position.getTitle());
        candidate.setStage("Applied");
        candidate.setApplied(LocalDate.now().toString());
        candidate.setLocation(position.getLocation());
        candidate.setEmail(normalizedEmail);
        candidate.setPhone(phone == null ? "" : phone.trim());
        candidate.setExperience(experienceYears == null ? "" : experienceYears.trim() + " năm");
        candidate.setSource("Career Portal");
        Map<String, Object> attrs = new LinkedHashMap<>();
        attrs.put("jobId", position.getId());
        attrs.put("jobSlug", position.getSlug());
        attrs.put("jobTitle", position.getTitle());
        attrs.put("cvUrl", cvUrl);
        attrs.put("cvName", sanitizeFileName(cv.getOriginalFilename()));
        attrs.put("coverLetter", coverLetter == null ? "" : coverLetter);
        attrs.put("portfolioUrl", portfolioUrl == null ? "" : portfolioUrl);
        attrs.put("currentPosition", currentPosition == null ? "" : currentPosition);
        candidate.setAttributes(attrs);
        candidateRepository.save(candidate);

        // /list-cv đọc bảng disqualified — tạo bản ghi trỏ cùng jobId để Recruiter thấy CV ngay.
        Disqualified cvRecord = new Disqualified();
        cvRecord.setEmail(normalizedEmail);
        cvRecord.setPhone(phone == null ? "" : phone.trim());
        cvRecord.setLinkFile(cvUrl);
        cvRecord.setStatus(0);
        cvRecord.setUpdateTime(java.time.LocalDateTime.now());
        cvRecord.setPositionId(position.getId());
        cvRecord.setRecruitmentCandidateId(candidate.getId());
        cvRecord.setJobId(Integer.parseInt(position.getId().replaceAll("\\D+", ""))); // legacy
        cvRecord.setStage(0);
        disqualifiedRepository.save(cvRecord);

        candidate.getAttributes().put("screeningCandidateId", cvRecord.getId());
        candidate.getAttributes().put("disqualifiedId", cvRecord.getId());
        candidateRepository.save(candidate);

        position.setCandidates(position.getCandidates() + 1);
        positionRepository.save(position);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", candidate.getId());
        result.put("status", "Applied");
        result.put("screeningCandidateId", cvRecord.getId());
        result.put("recruitmentCandidateId", candidate.getId());
        return result;
    }

    /* ------------------------------------------------------------ helpers */

    private List<HrmPosition> openPositions() {
        LocalDate today = LocalDate.now();
        return positionRepository.findAll().stream()
                .filter(p -> !Boolean.FALSE.equals(p.getPublished()))
                .filter(p -> "Open".equalsIgnoreCase(p.getStatus()))
                .filter(p -> p.getDeadline() == null || !parseDate(p.getDeadline()).isBefore(today))
                .toList();
    }

    private LocalDate parseDate(String value) {
        try {
            return LocalDate.parse(value.trim().substring(0, Math.min(10, value.trim().length())));
        } catch (RuntimeException e) {
            return LocalDate.MAX;
        }
    }

    private Map<String, Object> toJobMap(HrmPosition p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.getId());
        m.put("slug", p.getSlug() != null && !p.getSlug().isBlank() ? p.getSlug() : fallbackSlug(p.getTitle()));
        m.put("title", p.getTitle());
        m.put("department", p.getDepartment());
        m.put("location", p.getLocation());
        m.put("type", p.getType());
        m.put("experience", p.getExperience() == null ? "" : p.getExperience());
        m.put("salary", p.getSalary() == null ? "" : p.getSalary());
        m.put("deadline", p.getDeadline() == null ? "" : p.getDeadline());
        m.put("postedAt", p.getPostedDate() == null ? "" : p.getPostedDate());
        m.put("openings", p.getOpenings());
        m.put("status", p.getStatus());
        m.put("published", !Boolean.FALSE.equals(p.getPublished()));
        m.put("featured", Boolean.TRUE.equals(p.getFeatured()));
        m.put("description", p.getDescription() == null ? "" : p.getDescription());
        m.put("responsibilities", nonNull(p.getResponsibilities()));
        m.put("requirements", nonNull(p.getRequirements()));
        m.put("benefits", nonNull(p.getBenefits()));
        return m;
    }

    private Map<String, Object> toTestimonial(HrmFeedback f) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", f.getId());
        m.put("name", f.getAuthor() == null ? "" : f.getAuthor());
        m.put("role", f.getSubject() == null ? "" : f.getSubject());
        m.put("quote", f.getText());
        m.put("initials", initials(f.getAuthor()));
        return m;
    }

    private boolean matches(Map<String, Object> job, String search, String department, String location,
                            String type, String experience) {
        if (hasText(search)) {
            String q = search.toLowerCase(Locale.ROOT);
            String haystack = List.of(job.get("title"), job.get("department"), job.get("description"))
                    .stream().map(String::valueOf).collect(Collectors.joining(" ")).toLowerCase(Locale.ROOT);
            if (!haystack.contains(q)) return false;
        }
        return equalsFilter(job.get("department"), department)
                && equalsFilter(job.get("location"), location)
                && equalsFilter(job.get("type"), type)
                && equalsFilter(job.get("experience"), experience);
    }

    private boolean equalsFilter(Object actual, String expected) {
        return !hasText(expected) || expected.equalsIgnoreCase(String.valueOf(actual));
    }

    private Comparator<Map<String, Object>> comparator(String sort) {
        if ("deadline".equalsIgnoreCase(sort)) {
            return Comparator.comparing(j -> String.valueOf(j.get("deadline")),
                    Comparator.nullsLast(Comparator.naturalOrder()));
        }
        if ("title".equalsIgnoreCase(sort)) {
            return Comparator.comparing(j -> String.valueOf(j.get("title")), String.CASE_INSENSITIVE_ORDER);
        }
        return Comparator.comparing(j -> String.valueOf(j.get("postedAt")),
                Comparator.nullsLast(Comparator.reverseOrder()));
    }

    private List<String> distinct(Collection<HrmPosition> jobs, java.util.function.Function<HrmPosition, String> fn) {
        return jobs.stream().map(fn).filter(this::hasText).distinct().sorted().toList();
    }

    private String postedDate(HrmPosition p) {
        return p.getPostedDate() == null ? "" : p.getPostedDate();
    }

    private boolean hasText(String s) {
        return s != null && !s.isBlank();
    }

    private boolean appliedThisYear(Object attributes) {
        if (!(attributes instanceof Map<?, ?> map)) return false;
        Object applied = map.get("applied");
        if (applied == null) applied = map.get("appliedAt");
        if (applied == null) return false;
        try {
            return LocalDate.parse(String.valueOf(applied).substring(0, 10)).getYear() == LocalDate.now().getYear();
        } catch (RuntimeException e) {
            return false;
        }
    }

    private String initials(String name) {
        if (!hasText(name)) return "";
        return java.util.Arrays.stream(name.trim().split("\\s+"))
                .limit(2).map(w -> w.substring(0, 1).toUpperCase(Locale.ROOT))
                .collect(Collectors.joining());
    }

    private String fallbackSlug(String title) {
        return String.valueOf(title == null ? "position" : title).toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
    }

    private List<String> nonNull(List<String> values) {
        return values == null ? List.of() : values;
    }

    private void validateApplication(String fullName, String email, String phone, MultipartFile cv) {
        if (!hasText(fullName)) throw new PublicApiException(HttpStatus.BAD_REQUEST, "Họ tên không được để trống.");
        if (!email.matches(EMAIL_REGEX)) throw new PublicApiException(HttpStatus.BAD_REQUEST, "Email không hợp lệ.");
        if (!hasText(phone)) throw new PublicApiException(HttpStatus.BAD_REQUEST, "Số điện thoại không được để trống.");
        if (cv == null || cv.isEmpty()) throw new PublicApiException(HttpStatus.BAD_REQUEST, "Vui lòng đính kèm file CV.");
        if (cv.getSize() > MAX_CV_BYTES) throw new PublicApiException(HttpStatus.BAD_REQUEST, "File CV không được vượt quá 10MB.");
        String original = cv.getOriginalFilename();
        if (!hasText(original) || !original.contains(".")) {
            throw new PublicApiException(HttpStatus.BAD_REQUEST, "Tên file CV không hợp lệ.");
        }
        String ext = original.substring(original.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new PublicApiException(HttpStatus.BAD_REQUEST, "CV chỉ hỗ trợ định dạng PDF, DOC hoặc DOCX.");
        }
        String contentType = cv.getContentType() == null ? "" : cv.getContentType().toLowerCase(Locale.ROOT);
        if (!ALLOWED_CONTENT_TYPES.contains(contentType)) {
            throw new PublicApiException(HttpStatus.BAD_REQUEST, "Định dạng file CV không được hỗ trợ.");
        }
    }

    /** Chỉ giữ tên file an toàn, chặn path traversal. */
    private String sanitizeFileName(String original) {
        String safe = original == null ? "cv" : original.replace('\\', '/');
        safe = safe.substring(safe.lastIndexOf('/') + 1).replaceAll("[^A-Za-z0-9._-]", "_");
        return safe.isEmpty() ? "cv" : safe;
    }

    private String nextCandidateId() {
        int max = candidateRepository.findAll().stream()
                .map(HrmCandidate::getId)
                .filter(id -> id != null && id.startsWith("CAN-"))
                .mapToInt(id -> {
                    try { return Integer.parseInt(id.substring(4)); }
                    catch (NumberFormatException e) { return 1000; }
                })
                .max().orElse(1000);
        return "CAN-" + String.format("%04d", max + 1);
    }
}
