package com.hrm.Service.job;

import com.hrm.Entity.PageCustom;
import com.hrm.Entity.hrm.HrmCandidate;
import com.hrm.Entity.hrm.HrmPosition;
import com.hrm.Entity.job.CvAssessmentScore;
import com.hrm.Entity.job.Disqualified;
import com.hrm.Exception.AppException;
import com.hrm.Exception.ErrorCode;
import com.hrm.Service.CloudinaryService;
import com.hrm.Service.hrm.HrmJson;
import com.hrm.dto.request.job.PromoteScreeningRequest;
import com.hrm.dto.response.job.PromoteScreeningResponse;
import com.hrm.dto.response.job.ScreeningCandidateResponse;
import com.hrm.repository.hrm.HrmCandidateRepository;
import com.hrm.repository.hrm.HrmPositionRepository;
import com.hrm.repository.job.CvAssessmentScoreRepository;
import com.hrm.repository.job.DisqualifiedRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class DisqualifiedService {
    DisqualifiedRepository disqualifiedRepository;
    CloudinaryService cloudinaryService;
    CvAssessmentScoreRepository cvAssessmentScoreRepository;
    HrmCandidateRepository hrmCandidateRepository;
    HrmPositionRepository hrmPositionRepository;

    // thêm
    public Disqualified createDisqualified(Disqualified request, MultipartFile file, String nameFile) throws IOException {
        Disqualified existing = findDuplicate(request.getEmail(), request.getPhone(), request.getPositionId(), request.getAssessmentId());
        if (existing != null)
            throw new AppException(ErrorCode.CV_DISQUALIFIED);
        String url = cloudinaryService.uploadFile(file, nameFile);
        request.setLinkFile(url);
        request.setUpdateTime(LocalDateTime.now());
        normalizeLegacyJobFields(request);

        return disqualifiedRepository.save(request);
    }

    public boolean getDisqualified(String email, String phone) {
        return disqualifiedRepository.existsByEmailAndPhone(email, phone);
    }

    public List<Disqualified> getAllDisqualified() {
        return disqualifiedRepository.findAll();
    }

    // lấy chi tiết 1 CV
    public Disqualified getDisqualifiedById(int id) {
        return disqualifiedRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.CV_NOT_EXISTED));
    }

    // cập nhật trạng thái duyệt / loại CV
    public Disqualified updateStatus(int id, int status) {
        Disqualified disqualified = getDisqualifiedById(id);
        disqualified.setStatus(status);
        disqualified.setUpdateTime(LocalDateTime.now());
        return disqualifiedRepository.save(disqualified);
    }

    public List<Disqualified> getDisqualifiedByPage(int pageNumber, int pageSize, String email, String phone, Integer status) {
        Pageable pageable = PageRequest.of(pageNumber - 1, pageSize);
        return disqualifiedRepository.findByFilters(email, phone, status, pageable).getContent();
    }

    public PageCustom getPagination(int pageNumber, int pageSize, String email, String phone, Integer status) {
        Pageable pageable = PageRequest.of(pageNumber - 1, pageSize);
        Page<Disqualified> page = disqualifiedRepository.findByFilters(email, phone, status, pageable);
        return PageCustom.builder()
                .totalPages(String.valueOf(page.getTotalPages()))
                .totalItems(String.valueOf(page.getTotalElements()))
                .totalItemsPerPage(String.valueOf(page.getNumberOfElements()))
                .currentPage(String.valueOf(pageNumber))
                .build();
    }

    public Page<Disqualified> searchScreeningCandidates(String email, String phone, Integer status, Integer stage,
                                                        String positionId, Integer jobPostingId, Integer assessmentId,
                                                        String recruitmentCandidateId, String keyword,
                                                        int pageNumber, int pageSize, String sort, String sortDirection) {
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDirection) ? Sort.Direction.ASC : Sort.Direction.DESC;
        String sortField = (sort == null || sort.isBlank()) ? "updateTime" : sort;
        Pageable pageable = PageRequest.of(Math.max(pageNumber - 1, 0), Math.max(pageSize, 1), Sort.by(direction, sortField));
        return disqualifiedRepository.findScreeningCandidates(email, phone, status, stage, positionId, jobPostingId,
                assessmentId, recruitmentCandidateId, keyword, pageable);
    }

    public ScreeningCandidateResponse toResponse(Disqualified d) {
        List<CvAssessmentScore> scores = cvAssessmentScoreRepository.findByCandidateIdOrderByRequirementIdAsc(d.getId());
        Map<String, Object> latestScore = null;
        if (!scores.isEmpty()) {
            double total = scores.stream().mapToDouble(CvAssessmentScore::getScore).sum();
            latestScore = new LinkedHashMap<>();
            latestScore.put("totalScore", total);
            latestScore.put("scoredCount", scores.size());
        }
        normalizeLegacyJobFields(d);
        return ScreeningCandidateResponse.builder()
                .disqualifiedId(d.getId())
                .recruitmentCandidateId(d.getRecruitmentCandidateId())
                .email(d.getEmail())
                .phone(d.getPhone())
                .dob(d.getDob())
                .linkFile(d.getLinkFile())
                .status(d.getStatus())
                .stage(d.getStage())
                .positionId(d.getPositionId())
                .jobPostingId(d.getJobPostingId())
                .assessmentId(d.getAssessmentId())
                .jobId(d.getJobId())
                .interviewTime(d.getInterviewTime())
                .updateTime(d.getUpdateTime())
                .latestScore(latestScore)
                .build();
    }

    public Disqualified findDuplicate(String email, String phone, String positionId, Integer assessmentId) {
        if ((email == null || email.isBlank()) && (phone == null || phone.isBlank())) return null;
        List<Disqualified> matches = disqualifiedRepository.findDuplicates(email, phone, positionId, assessmentId);
        if (matches.isEmpty()) return null;
        return matches.get(0);
    }

    @Transactional
    public PromoteScreeningResponse promote(int disqualifiedId, PromoteScreeningRequest request) {
        Disqualified disqualified = getDisqualifiedById(disqualifiedId);
        normalizeLegacyJobFields(disqualified);
        PromoteScreeningRequest req = request == null ? new PromoteScreeningRequest() : request;

        if (disqualified.getRecruitmentCandidateId() != null && !disqualified.getRecruitmentCandidateId().isBlank()) {
            HrmCandidate existing = hrmCandidateRepository.findById(disqualified.getRecruitmentCandidateId()).orElse(null);
            if (existing != null) {
                if (req.getRecruitmentCandidateId() == null || req.getRecruitmentCandidateId().isBlank()
                        || req.getRecruitmentCandidateId().equals(disqualified.getRecruitmentCandidateId())) {
                    return PromoteScreeningResponse.builder()
                            .disqualifiedId(disqualified.getId())
                            .recruitmentCandidateId(existing.getId())
                            .positionId(disqualified.getPositionId())
                            .linked(true)
                            .createdRecruitmentCandidate(false)
                            .idempotent(true)
                            .candidate(HrmJson.toMap(existing))
                            .build();
                }
                throw new AppException(ErrorCode.HRM_INVALID_REQUEST, "Hồ sơ sàng lọc đã liên kết với ứng viên tuyển dụng khác");
            }
        }

        HrmCandidate candidate;
        boolean created = false;
        if (req.getRecruitmentCandidateId() != null && !req.getRecruitmentCandidateId().isBlank()) {
            candidate = hrmCandidateRepository.findById(req.getRecruitmentCandidateId())
                    .orElseThrow(() -> new AppException(ErrorCode.HRM_INVALID_REQUEST, "Không tìm thấy ứng viên tuyển dụng"));
        } else {
            candidate = createCandidateFromScreening(disqualified, req);
            created = true;
        }

        if (req.getStage() != null && !req.getStage().isBlank()) {
            candidate.setStage(req.getStage());
        }
        if (candidate.getSource() == null || candidate.getSource().isBlank()) {
            candidate.setSource("CV Screening");
        }
        if (disqualified.getLinkFile() != null) {
            candidate.getAttributes().put("cvUrl", disqualified.getLinkFile());
        }
        candidate.getAttributes().put("screeningCandidateId", disqualified.getId());
        candidate.getAttributes().put("disqualifiedId", disqualified.getId());
        if (disqualified.getPositionId() != null) candidate.getAttributes().put("positionId", disqualified.getPositionId());
        if (disqualified.getAssessmentId() != null) candidate.getAttributes().put("assessmentId", disqualified.getAssessmentId());
        hrmCandidateRepository.save(candidate);

        disqualified.setRecruitmentCandidateId(candidate.getId());
        if ((disqualified.getPositionId() == null || disqualified.getPositionId().isBlank()) && req.getPositionId() != null) {
            disqualified.setPositionId(req.getPositionId());
        }
        disqualified.setUpdateTime(LocalDateTime.now());
        disqualifiedRepository.save(disqualified);

        return PromoteScreeningResponse.builder()
                .disqualifiedId(disqualified.getId())
                .recruitmentCandidateId(candidate.getId())
                .positionId(disqualified.getPositionId())
                .linked(true)
                .createdRecruitmentCandidate(created)
                .idempotent(false)
                .candidate(HrmJson.toMap(candidate))
                .build();
    }

    private HrmCandidate createCandidateFromScreening(Disqualified disqualified, PromoteScreeningRequest req) {
        String positionId = req.getPositionId() != null && !req.getPositionId().isBlank() ? req.getPositionId() : disqualified.getPositionId();
        HrmPosition position = (positionId == null || positionId.isBlank()) ? null
                : hrmPositionRepository.findById(positionId).orElse(null);
        if (position == null && (positionId == null || positionId.isBlank())) {
            throw new AppException(ErrorCode.HRM_INVALID_REQUEST, "positionId là bắt buộc khi tạo mới ứng viên tuyển dụng từ CV sàng lọc");
        }
        if (position == null) {
            throw new AppException(ErrorCode.HRM_INVALID_REQUEST, "Không tìm thấy vị trí tuyển dụng");
        }

        HrmCandidate candidate = new HrmCandidate();
        candidate.setId(nextCandidateId());
        String name = firstNonBlank(req.getName(), disqualified.getEmail(), "Ứng viên CV #" + disqualified.getId());
        candidate.setName(name);
        candidate.setInitials(firstNonBlank(req.getInitials(), initialsOf(name)));
        candidate.setRole(firstNonBlank(req.getRole(), position.getTitle()));
        candidate.setStage(req.getStage() != null && !req.getStage().isBlank() ? req.getStage() : "Applied");
        candidate.setApplied(firstNonBlank(req.getApplied(), LocalDate.now().toString()));
        candidate.setLocation(firstNonBlank(req.getLocation(), position.getLocation()));
        candidate.setEmail(firstNonBlank(req.getEmail(), disqualified.getEmail()));
        candidate.setPhone(firstNonBlank(req.getPhone(), disqualified.getPhone()));
        candidate.setExperience(req.getExperience());
        candidate.setSource(firstNonBlank(req.getSource(), "CV Screening"));
        Map<String, Object> attrs = new LinkedHashMap<>();
        attrs.put("positionId", position.getId());
        attrs.put("jobTitle", position.getTitle());
        attrs.put("cvUrl", disqualified.getLinkFile());
        attrs.put("disqualifiedId", disqualified.getId());
        if (disqualified.getAssessmentId() != null) attrs.put("assessmentId", disqualified.getAssessmentId());
        candidate.setAttributes(attrs);
        return hrmCandidateRepository.save(candidate);
    }

    private String firstNonBlank(String... values) {
        if (values == null) return null;
        for (String v : values) {
            if (v != null && !v.isBlank()) return v;
        }
        return null;
    }

    private String nextCandidateId() {
        int max = hrmCandidateRepository.findAll().stream()
                .map(HrmCandidate::getId)
                .filter(id -> id != null && id.startsWith("CAN-"))
                .mapToInt(id -> {
                    try { return Integer.parseInt(id.substring(4)); }
                    catch (NumberFormatException e) { return 1000; }
                })
                .max().orElse(1000);
        return "CAN-" + String.format("%04d", max + 1);
    }

    private String initialsOf(String name) {
        if (name == null || name.isBlank()) return "CV";
        String[] parts = name.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (!part.isBlank()) sb.append(Character.toUpperCase(part.charAt(0)));
            if (sb.length() == 2) break;
        }
        return sb.length() == 0 ? "CV" : sb.toString();
    }

    @Transactional
    public Map<String, Object> backfillPublicCareerLinks() {
        List<Disqualified> unlinked = disqualifiedRepository.findByRecruitmentCandidateIdIsNull();
        int linked = 0;
        List<Map<String, Object>> linkedItems = new ArrayList<>();
        List<Map<String, Object>> ambiguousItems = new ArrayList<>();
        List<Map<String, Object>> skippedItems = new ArrayList<>();

        for (Disqualified d : unlinked) {
            if (d.getEmail() == null || d.getEmail().isBlank()) {
                skippedItems.add(backfillItem(d, "MISSING_EMAIL", List.of()));
                continue;
            }
            List<HrmCandidate> candidates = hrmCandidateRepository.findAll().stream()
                    .filter(c -> c.getEmail() != null && c.getEmail().equalsIgnoreCase(d.getEmail()))
                    .toList();
            if (candidates.isEmpty()) {
                skippedItems.add(backfillItem(d, "NO_CANDIDATE_BY_EMAIL", List.of()));
                continue;
            }
            List<HrmCandidate> matched = candidates.stream().filter(c -> {
                Map<String, Object> attrs = c.getAttributes();
                if (attrs == null) return false;
                Object cvUrl = attrs.get("cvUrl");
                Object posId = attrs.get("jobId");
                Object posId2 = attrs.get("positionId");
                boolean cvMatch = cvUrl != null && d.getLinkFile() != null && String.valueOf(cvUrl).equals(d.getLinkFile());
                boolean posMatch = d.getPositionId() != null && ((posId != null && String.valueOf(posId).equals(d.getPositionId()))
                        || (posId2 != null && String.valueOf(posId2).equals(d.getPositionId())));
                return cvMatch || posMatch;
            }).toList();

            if (matched.size() == 1) {
                HrmCandidate c = matched.get(0);
                d.setRecruitmentCandidateId(c.getId());
                if ((d.getPositionId() == null || d.getPositionId().isBlank()) && c.getAttributes() != null) {
                    Object pos = c.getAttributes().get("positionId");
                    if (pos == null) pos = c.getAttributes().get("jobId");
                    if (pos != null) d.setPositionId(String.valueOf(pos));
                }
                d.setUpdateTime(LocalDateTime.now());
                disqualifiedRepository.save(d);
                c.getAttributes().put("screeningCandidateId", d.getId());
                c.getAttributes().put("disqualifiedId", d.getId());
                hrmCandidateRepository.save(c);
                linked++;
                Map<String, Object> item = backfillItem(d, "LINKED", List.of(c.getId()));
                item.put("recruitmentCandidateId", c.getId());
                linkedItems.add(item);
            } else if (matched.size() > 1) {
                ambiguousItems.add(backfillItem(d, "AMBIGUOUS_MATCH", matched.stream().map(HrmCandidate::getId).toList()));
            } else {
                skippedItems.add(backfillItem(d, "NO_STRONG_MATCH", candidates.stream().map(HrmCandidate::getId).limit(10).toList()));
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("scanned", unlinked.size());
        result.put("linked", linked);
        result.put("ambiguous", ambiguousItems.size());
        result.put("skipped", skippedItems.size());
        result.put("linkedItems", linkedItems);
        result.put("ambiguousItems", ambiguousItems);
        result.put("skippedItems", skippedItems);
        return result;
    }

    private Map<String, Object> backfillItem(Disqualified d, String reason, List<String> candidateIds) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("disqualifiedId", d.getId());
        item.put("email", d.getEmail());
        item.put("phone", d.getPhone());
        item.put("positionId", d.getPositionId());
        item.put("jobPostingId", d.getJobPostingId());
        item.put("assessmentId", d.getAssessmentId());
        item.put("linkFile", d.getLinkFile());
        item.put("reason", reason);
        item.put("candidateIds", candidateIds);
        return item;
    }

    public void normalizeLegacyJobFields(Disqualified d) {
        if (d == null) return;
        if (d.getJobPostingId() == null && d.getJobId() != null && (d.getPositionId() == null || d.getPositionId().isBlank())) {
            // legacy: jobId từng được dùng cho JobPosting; giữ lại làm jobPostingId nếu chưa có positionId
            d.setJobPostingId(d.getJobId());
        }
    }
}
