package com.hrm.Service.job;

import com.hrm.Entity.job.Assessment;
import com.hrm.Entity.job.CvAssessmentScore;
import com.hrm.Entity.job.Requirements;
import com.hrm.Exception.AppException;
import com.hrm.Exception.ErrorCode;
import com.hrm.dto.request.job.CvScoreRequest;
import com.hrm.repository.job.AssessmentRepository;
import com.hrm.repository.job.CvAssessmentScoreRepository;
import com.hrm.repository.job.DisqualifiedRepository;
import com.hrm.repository.job.RequireRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Chấm điểm ứng viên theo tiêu chí lưu trong DB. */
@Service
@RequiredArgsConstructor
public class CvAssessmentService {
    private final CvAssessmentScoreRepository scoreRepository;
    private final DisqualifiedRepository disqualifiedRepository;
    private final AssessmentRepository assessmentRepository;
    private final RequireRepository requireRepository;

    @Transactional
    public Map<String, Object> scoreCandidate(int candidateId, CvScoreRequest request) {
        if (!disqualifiedRepository.existsById(candidateId))
            throw new AppException(ErrorCode.CV_NOT_EXISTED);

        Assessment assessment = assessmentRepository.findById(request.getAssessmentId())
                .orElseThrow(() -> new AppException(ErrorCode.CV_ASSESSMENT_NOT_FOUND));

        Map<Integer, Requirements> requirements = requireRepository.getByAssessmentId(assessment.getId()).stream()
                .collect(Collectors.toMap(Requirements::getId, Function.identity()));
        if (requirements.isEmpty())
            throw new AppException(ErrorCode.CV_SCORE_INVALID, "Bộ tiêu chí chưa có tiêu chí con");

        String actor = currentActor();
        List<CvAssessmentScore> saved = new ArrayList<>();
        double totalScore = 0;
        double maxScore = 0;

        for (CvScoreRequest.ScoreItem item : request.getScores()) {
            Requirements r = requirements.get(item.getRequirementId());
            if (r == null)
                throw new AppException(ErrorCode.CV_SCORE_INVALID,
                        "Tiêu chí " + item.getRequirementId() + " không thuộc bộ tiêu chí " + assessment.getId());
            double score = item.getScore() == null ? 0 : item.getScore();
            if (score < 0 || score > r.getWeight())
                throw new AppException(ErrorCode.CV_SCORE_INVALID,
                        "Điểm của '" + r.getTitle() + "' phải nằm trong [0, " + r.getWeight() + "]");

            CvAssessmentScore entity = scoreRepository.findByCandidateIdAndRequirementId(candidateId, r.getId())
                    .orElseGet(CvAssessmentScore::new);
            entity.setCandidateId(candidateId);
            entity.setRequirementId(r.getId());
            entity.setScore(score);
            entity.setComment(item.getComment());
            entity.setAssessedBy(actor);
            entity.setAssessedAt(LocalDateTime.now());
            saved.add(scoreRepository.save(entity));

            totalScore += score;
            maxScore += r.getWeight();
        }

        com.hrm.Entity.job.Disqualified disqualified = disqualifiedRepository.findById(candidateId).orElse(null);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("disqualifiedId", candidateId);
        result.put("candidateId", candidateId); // legacy alias
        result.put("recruitmentCandidateId", disqualified != null ? disqualified.getRecruitmentCandidateId() : null);
        result.put("assessmentId", assessment.getId());
        result.put("positionId", disqualified != null ? disqualified.getPositionId() : null);
        result.put("jobPostingId", disqualified != null ? (disqualified.getJobPostingId() != null ? disqualified.getJobPostingId() : disqualified.getJobId()) : null);
        result.put("scores", saved.stream().map(s -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("requirementId", s.getRequirementId());
            m.put("title", requirements.get(s.getRequirementId()).getTitle());
            m.put("score", s.getScore());
            m.put("max", requirements.get(s.getRequirementId()).getWeight());
            m.put("weight", requirements.get(s.getRequirementId()).getWeight());
            m.put("mandatory", requirements.get(s.getRequirementId()).isMandatory());
            m.put("comment", s.getComment());
            m.put("assessedBy", s.getAssessedBy());
            m.put("assessedAt", s.getAssessedAt());
            return m;
        }).toList());
        result.put("totalScore", totalScore);
        result.put("maxScore", maxScore);
        result.put("percentage", maxScore == 0 ? 0 : (int) Math.round(totalScore / maxScore * 100));
        result.put("passed", maxScore > 0 && totalScore / maxScore >= 0.5);
        return result;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getScores(int candidateId) {
        com.hrm.Entity.job.Disqualified disqualified = disqualifiedRepository.findById(candidateId)
                .orElseThrow(() -> new AppException(ErrorCode.CV_NOT_EXISTED));
        List<CvAssessmentScore> scores = scoreRepository.findByCandidateIdOrderByRequirementIdAsc(candidateId);
        double total = scores.stream().mapToDouble(CvAssessmentScore::getScore).sum();
        double maxScore = 0;
        Integer assessmentId = null;
        List<Map<String, Object>> scoreItems = new ArrayList<>();
        for (CvAssessmentScore s : scores) {
            Requirements req = requireRepository.findById(s.getRequirementId()).orElse(null);
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("requirementId", s.getRequirementId());
            m.put("title", req != null ? req.getTitle() : null);
            m.put("score", s.getScore());
            m.put("max", req != null ? req.getWeight() : null);
            m.put("weight", req != null ? req.getWeight() : null);
            m.put("mandatory", req != null && req.isMandatory());
            m.put("comment", s.getComment());
            m.put("assessedBy", s.getAssessedBy());
            m.put("assessedAt", s.getAssessedAt());
            scoreItems.add(m);
            if (req != null) {
                maxScore += req.getWeight();
                assessmentId = req.getAssessmentId();
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("disqualifiedId", candidateId);
        result.put("candidateId", candidateId); // legacy alias
        result.put("recruitmentCandidateId", disqualified.getRecruitmentCandidateId());
        result.put("assessmentId", assessmentId);
        result.put("positionId", disqualified.getPositionId());
        result.put("jobPostingId", disqualified.getJobPostingId() != null ? disqualified.getJobPostingId() : disqualified.getJobId());
        result.put("scores", scoreItems);
        result.put("totalScore", total);
        result.put("maxScore", maxScore);
        result.put("percentage", maxScore == 0 ? 0 : (int) Math.round(total / maxScore * 100));
        result.put("passed", maxScore > 0 && total / maxScore >= 0.5);
        return result;
    }

    private String currentActor() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getName() != null ? auth.getName() : "system";
    }
}
