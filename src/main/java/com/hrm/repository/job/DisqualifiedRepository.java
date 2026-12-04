package com.hrm.repository.job;

import com.hrm.Entity.job.Disqualified;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface DisqualifiedRepository extends JpaRepository<Disqualified, Integer> {
    boolean existsByEmailAndPhone(String email, String phone);

    @Query("SELECT d FROM Disqualified d WHERE " +
            "(:email IS NULL OR :email = '' OR LOWER(d.email) = LOWER(:email)) AND " +
            "(:phone IS NULL OR :phone = '' OR d.phone = :phone) AND " +
            "(:positionId IS NULL OR :positionId = '' OR d.positionId = :positionId) AND " +
            "(:assessmentId IS NULL OR d.assessmentId = :assessmentId)")
    java.util.List<Disqualified> findDuplicates(@Param("email") String email,
                                               @Param("phone") String phone,
                                               @Param("positionId") String positionId,
                                               @Param("assessmentId") Integer assessmentId);

    @Query("SELECT d FROM Disqualified d WHERE " +
            "(:email IS NULL OR :email = '' OR d.email LIKE %:email%) AND " +
            "(:phone IS NULL OR :phone = '' OR d.phone LIKE %:phone%) AND " +
            "(:status IS NULL OR d.status = :status)")
    Page<Disqualified> findByFilters(@Param("email") String email,
                                     @Param("phone") String phone,
                                     @Param("status") Integer status,
                                     Pageable pageable);

    @Query("SELECT d FROM Disqualified d WHERE " +
            "(:email IS NULL OR :email = '' OR LOWER(d.email) LIKE LOWER(CONCAT('%', :email, '%'))) AND " +
            "(:phone IS NULL OR :phone = '' OR d.phone LIKE CONCAT('%', :phone, '%')) AND " +
            "(:status IS NULL OR d.status = :status) AND " +
            "(:stage IS NULL OR d.stage = :stage) AND " +
            "(:positionId IS NULL OR :positionId = '' OR d.positionId = :positionId) AND " +
            "(:jobPostingId IS NULL OR d.jobPostingId = :jobPostingId) AND " +
            "(:assessmentId IS NULL OR d.assessmentId = :assessmentId) AND " +
            "(:recruitmentCandidateId IS NULL OR :recruitmentCandidateId = '' OR d.recruitmentCandidateId = :recruitmentCandidateId) AND " +
            "(:keyword IS NULL OR :keyword = '' OR LOWER(d.email) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
            " OR LOWER(COALESCE(d.phone, '')) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
            " OR LOWER(COALESCE(d.linkFile, '')) LIKE LOWER(CONCAT('%', :keyword, '%')))")
    Page<Disqualified> findScreeningCandidates(@Param("email") String email,
                                               @Param("phone") String phone,
                                               @Param("status") Integer status,
                                               @Param("stage") Integer stage,
                                               @Param("positionId") String positionId,
                                               @Param("jobPostingId") Integer jobPostingId,
                                               @Param("assessmentId") Integer assessmentId,
                                               @Param("recruitmentCandidateId") String recruitmentCandidateId,
                                               @Param("keyword") String keyword,
                                               Pageable pageable);

    java.util.List<Disqualified> findByRecruitmentCandidateId(String recruitmentCandidateId);

    java.util.List<Disqualified> findByRecruitmentCandidateIdIsNull();

    java.util.Optional<Disqualified> findFirstByEmailIgnoreCaseAndLinkFile(String email, String linkFile);

    // số CV theo trạng thái (dùng cho dashboard)
    long countByStatus(int status);

    // pipeline: ứng viên theo tin tuyển dụng
    java.util.List<Disqualified> findByJobIdOrderByStageAsc(Integer jobId);

    // ứng viên chưa gắn tin tuyển dụng
    java.util.List<Disqualified> findByJobIdIsNull();
}
